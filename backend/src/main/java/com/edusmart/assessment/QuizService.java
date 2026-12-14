package com.edusmart.assessment;

import com.edusmart.assessment.AssessmentDtos.*;
import com.edusmart.common.Exceptions.*;
import com.edusmart.course.Course;
import com.edusmart.enrollment.Enrollment;
import com.edusmart.enrollment.EnrollmentRepository;
import com.edusmart.enrollment.EnrollmentStatus;
import com.edusmart.lesson.LearningObjective;
import com.edusmart.lesson.LearningObjectiveRepository;
import com.edusmart.lesson.Lesson;
import com.edusmart.lesson.LessonRepository;
import com.edusmart.module.CourseModule;
import com.edusmart.module.CourseModuleRepository;
import com.edusmart.notification.NotificationService;
import com.edusmart.notification.NotificationType;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import com.edusmart.user.SettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Teacher-side quiz authoring and publication. */
@Service
@RequiredArgsConstructor
public class QuizService {
    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final QuizAttemptRepository attempts;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final LearningObjectiveRepository objectives;
    private final EnrollmentRepository enrollments;
    private final QuestionValidator validator;
    private final QuizMapper mapper;
    private final OwnershipGuard guard;
    private final NotificationService notifications;
    private final SettingsService settings;

    /** A question ready to be stored (from the teacher form or from validated AI output). */
    public record QuestionDraft(QuestionType type, String statement, String explanation, Difficulty difficulty,
                                java.math.BigDecimal points, Long objectiveId, List<OptionInput> options) {
        public static QuestionDraft from(QuestionRequest r) {
            return new QuestionDraft(r.type(), r.statement(), r.explanation(), r.difficulty(), r.points(),
                    r.objectiveId(), r.options());
        }
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryDto> listForCourse(Long courseId, AuthUser user) {
        guard.requireOwnedCourse(courseId, user);
        return quizzes.findByCourseIdOrderByCreatedAtAsc(courseId).stream()
                .map(q -> mapper.toSummary(q, attempts.existsByQuizId(q.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public QuizEditorDto get(Long quizId, AuthUser user) {
        Quiz q = requireOwned(quizId, user);
        return toEditor(q);
    }

    @Transactional
    public QuizEditorDto create(Long courseId, QuizRequest req, AuthUser user) {
        Course course = guard.requireOwnedCourse(courseId, user);
        Quiz q = new Quiz();
        q.setCourse(course);
        q.setStatus(QuizStatus.DRAFT);
        q.setSource(QuizSource.MANUAL);
        apply(q, req);
        return toEditor(quizzes.save(q));
    }

    /** Settings are frozen once students have attempted the quiz (history must stay consistent). */
    @Transactional
    public QuizEditorDto update(Long quizId, QuizRequest req, AuthUser user) {
        Quiz q = requireOwned(quizId, user);
        requireNoAttempts(q);
        apply(q, req);
        return toEditor(q);
    }

    @Transactional
    public void delete(Long quizId, AuthUser user) {
        Quiz q = requireOwned(quizId, user);
        if (attempts.existsByQuizId(quizId)) {
            throw new ConflictException("This quiz has attempts; archive it instead of deleting it");
        }
        quizzes.delete(q);
    }

    @Transactional
    public QuizEditorDto publish(Long quizId, AuthUser user) {
        Quiz q = requireOwned(quizId, user);
        if (q.getStatus() == QuizStatus.PUBLISHED) {
            return toEditor(q);
        }
        if (q.getQuestions().isEmpty()) {
            throw new BadRequestException("Add at least one question before publishing");
        }
        for (Question question : q.getQuestions()) {
            List<String> errors = validator.validate(question.getType(), question.getStatement(), toInputs(question));
            if (!errors.isEmpty()) {
                throw new BadRequestException("Question " + (q.getQuestions().indexOf(question) + 1) + ": " + errors.get(0));
            }
        }
        q.setStatus(QuizStatus.PUBLISHED);
        q.setPublishedAt(Instant.now());
        for (Enrollment e : enrollments.findByCourseIdAndStatus(q.getCourse().getId(), EnrollmentStatus.ACTIVE)) {
            notifications.notify(e.getStudent().getId(), NotificationType.NEW_ASSESSMENT, "New quiz available",
                    q.getTitle() + " is now available in " + q.getCourse().getTitle() + ".", "/quizzes/" + q.getId());
        }
        return toEditor(q);
    }

    @Transactional
    public QuizEditorDto archive(Long quizId, AuthUser user) {
        Quiz q = requireOwned(quizId, user);
        q.setStatus(QuizStatus.ARCHIVED);
        return toEditor(q);
    }

    @Transactional
    public EditorQuestionDto addQuestion(Long quizId, QuestionRequest req, AuthUser user) {
        Quiz q = requireOwned(quizId, user);
        requireNoAttempts(q);
        Question question = new Question();
        question.setQuiz(q);
        question.setPosition(questions.maxPosition(quizId) + 1);
        applyQuestion(question, QuestionDraft.from(req), q.getCourse());
        q.getQuestions().add(question);
        return mapper.toEditor(questions.save(question));
    }

    @Transactional
    public EditorQuestionDto updateQuestion(Long questionId, QuestionRequest req, AuthUser user) {
        Question question = requireOwnedQuestion(questionId, user);
        requireNoAttempts(question.getQuiz());
        applyQuestion(question, QuestionDraft.from(req), question.getQuiz().getCourse());
        return mapper.toEditor(question);
    }

    @Transactional
    public void deleteQuestion(Long questionId, AuthUser user) {
        Question question = requireOwnedQuestion(questionId, user);
        requireNoAttempts(question.getQuiz());
        question.getQuiz().getQuestions().remove(question);
    }

    // ------------------------------------------------------------------ used by the AI workflow

    /** Creates a quiz from validated drafts. ALWAYS a DRAFT: publication remains a human decision. */
    @Transactional
    public Quiz createAiDraft(Course course, CourseModule module, Lesson lesson, String title, Difficulty difficulty,
                              List<QuestionDraft> drafts) {
        Quiz q = new Quiz();
        q.setCourse(course);
        q.setModule(module);
        q.setLesson(lesson);
        q.setTitle(title);
        q.setDescription("AI-generated draft — review every question before publishing.");
        q.setDifficulty(difficulty);
        q.setStatus(QuizStatus.DRAFT);
        q.setSource(QuizSource.AI);
        q.setMaxAttempts(settings.defaultMaxAttempts());
        quizzes.save(q);
        int position = 0;
        for (QuestionDraft d : drafts) {
            Question question = new Question();
            question.setQuiz(q);
            question.setPosition(position++);
            applyQuestion(question, d, course);
            q.getQuestions().add(question);
        }
        return q;
    }

    @Transactional
    public EditorQuestionDto replaceQuestionContent(Question question, QuestionDraft draft) {
        requireNoAttempts(question.getQuiz());
        applyQuestion(question, draft, question.getQuiz().getCourse());
        return mapper.toEditor(question);
    }

    public Question requireOwnedQuestion(Long questionId, AuthUser user) {
        Question question = questions.findById(questionId).orElseThrow(() -> new NotFoundException("Question not found"));
        guard.requireOwner(question.getQuiz().getCourse(), user);
        return question;
    }

    public QuizEditorDto toEditor(Quiz q) {
        return new QuizEditorDto(mapper.toSummary(q, attempts.existsByQuizId(q.getId())),
                q.getQuestions().stream().map(mapper::toEditor).toList());
    }

    // ------------------------------------------------------------------ helpers

    private Quiz requireOwned(Long quizId, AuthUser user) {
        Quiz q = quizzes.findById(quizId).orElseThrow(() -> new NotFoundException("Quiz not found"));
        guard.requireOwner(q.getCourse(), user);
        return q;
    }

    private void requireNoAttempts(Quiz q) {
        if (q.getId() != null && attempts.existsByQuizId(q.getId())) {
            throw new ConflictException("Students have already attempted this quiz; archive it and create a new version");
        }
    }

    private void apply(Quiz q, QuizRequest req) {
        Long courseId = q.getCourse().getId();
        CourseModule module = null;
        if (req.moduleId() != null) {
            module = modules.findById(req.moduleId()).filter(m -> m.getCourse().getId().equals(courseId))
                    .orElseThrow(() -> new BadRequestException("The module does not belong to this course"));
        }
        Lesson lesson = null;
        if (req.lessonId() != null) {
            lesson = lessons.findById(req.lessonId()).filter(l -> l.getModule().getCourse().getId().equals(courseId))
                    .orElseThrow(() -> new BadRequestException("The lesson does not belong to this course"));
        }
        q.setModule(module);
        q.setLesson(lesson);
        q.setTitle(req.title().trim());
        q.setDescription(req.description());
        q.setKind(req.kind());
        q.setDifficulty(req.difficulty());
        q.setDurationMinutes(req.durationMinutes());
        q.setPassingScore(req.passingScore());
        q.setMaxAttempts(req.maxAttempts() == null ? settings.defaultMaxAttempts() : req.maxAttempts());
        q.setShuffleQuestions(req.shuffleQuestions());
        q.setShowAnswersAfterSubmit(req.showAnswersAfterSubmit());
    }

    private void applyQuestion(Question question, QuestionDraft d, Course course) {
        List<OptionInput> inputs = normalizeOptions(d.type(), d.options());
        List<String> errors = validator.validate(d.type(), d.statement(), inputs);
        if (!errors.isEmpty()) {
            throw new BadRequestException(String.join("; ", errors));
        }
        LearningObjective objective = null;
        if (d.objectiveId() != null) {
            objective = objectives.findById(d.objectiveId())
                    .filter(o -> o.getCourse().getId().equals(course.getId()))
                    .orElseThrow(() -> new BadRequestException("The learning objective does not belong to this course"));
        }
        question.setType(d.type());
        question.setStatement(d.statement().trim());
        question.setExplanation(d.explanation() == null || d.explanation().isBlank() ? null : d.explanation().trim());
        question.setDifficulty(d.difficulty() == null ? Difficulty.MEDIUM : d.difficulty());
        question.setPoints(d.points() == null ? java.math.BigDecimal.ONE : d.points());
        question.setLearningObjective(objective);
        question.getOptions().clear();
        int pos = 0;
        for (OptionInput in : inputs) {
            AnswerOption o = new AnswerOption();
            o.setQuestion(question);
            o.setText(in.text().trim());
            o.setCorrect(in.correct());
            o.setPosition(pos++);
            question.getOptions().add(o);
        }
    }

    /** Short-answer "options" are accepted answers: always correct. */
    private static List<OptionInput> normalizeOptions(QuestionType type, List<OptionInput> options) {
        List<OptionInput> list = options == null ? List.of() : options;
        if (type == QuestionType.SHORT_ANSWER) {
            List<OptionInput> accepted = new ArrayList<>();
            list.forEach(o -> accepted.add(new OptionInput(o.text(), true)));
            return accepted;
        }
        return list;
    }

    private static List<OptionInput> toInputs(Question q) {
        return q.getOptions().stream().map(o -> new OptionInput(o.getText(), o.isCorrect())).toList();
    }
}
