package com.edusmart.assessment;

import com.edusmart.assessment.AssessmentDtos.*;
import com.edusmart.assessment.GradingService.Grade;
import com.edusmart.common.Exceptions.*;
import com.edusmart.common.PageRequests;
import com.edusmart.common.PageResponse;
import com.edusmart.course.Course;
import com.edusmart.enrollment.Enrollment;
import com.edusmart.enrollment.EnrollmentService;
import com.edusmart.lesson.ContentDtos.ObjectiveRef;
import com.edusmart.lesson.LearningObjective;
import com.edusmart.notification.NotificationService;
import com.edusmart.notification.NotificationType;
import com.edusmart.recommendation.SkillService;
import com.edusmart.recommendation.SkillService.Evidence;
import com.edusmart.recommendation.RecommendationService;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** Student side of the assessment engine: start, submit, grade, results. */
@Service
@RequiredArgsConstructor
public class AttemptService {
    /** Network grace after the deadline before a submission is flagged late. */
    static final Duration GRACE = Duration.ofSeconds(30);

    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final EnrollmentService enrollmentService;
    private final GradingService grading;
    private final QuizMapper mapper;
    private final SkillService skills;
    private final RecommendationService recommendations;
    private final NotificationService notifications;
    private final OwnershipGuard guard;

    // ------------------------------------------------------------------ quiz listing for students

    @Transactional(readOnly = true)
    public List<StudentQuizDto> courseQuizzes(Long courseId, AuthUser user) {
        enrollmentService.requireActiveEnrollment(user.id(), courseId);
        return quizzes.findByCourseIdAndStatusOrderByCreatedAtAsc(courseId, QuizStatus.PUBLISHED).stream()
                .map(q -> toStudentQuiz(q, user.id())).toList();
    }

    @Transactional(readOnly = true)
    public StudentQuizDto quizForStudent(Long quizId, AuthUser user) {
        Quiz q = requirePublished(quizId);
        enrollmentService.requireActiveEnrollment(user.id(), q.getCourse().getId());
        return toStudentQuiz(q, user.id());
    }

    // ------------------------------------------------------------------ start

    /** noRollbackFor: an expired attempt finalised here must stay finalised even if no attempt is left. */
    @Transactional(noRollbackFor = ConflictException.class)
    public AttemptStartDto start(Long quizId, AuthUser user) {
        Quiz quiz = requirePublished(quizId);
        Enrollment enrollment = enrollmentService.requireActiveEnrollment(user.id(), quiz.getCourse().getId());
        Optional<QuizAttempt> open = attempts.findFirstByQuizIdAndStudentIdAndStatus(quizId, user.id(),
                AttemptStatus.IN_PROGRESS);
        if (open.isPresent()) {
            QuizAttempt a = open.get();
            if (a.getExpiresAt() == null || Instant.now().isBefore(a.getExpiresAt().plus(GRACE))) {
                return toStart(a);                       // resume
            }
            finalizeSubmission(a, List.of());            // abandoned after its deadline: graded with no answers
        }
        int used = attempts.countByQuizIdAndStudentId(quizId, user.id());
        if (used >= quiz.getMaxAttempts()) {
            throw new ConflictException("You have used all " + quiz.getMaxAttempts() + " attempts for this quiz");
        }
        QuizAttempt a = new QuizAttempt();
        a.setQuiz(quiz);
        a.setStudent(enrollment.getStudent());
        a.setAttemptNumber(used + 1);
        a.setStartedAt(Instant.now());
        if (quiz.getDurationMinutes() != null) {
            a.setExpiresAt(a.getStartedAt().plus(Duration.ofMinutes(quiz.getDurationMinutes())));
        }
        attempts.saveAndFlush(a);   // the partial unique index rejects a concurrent second IN_PROGRESS attempt
        enrollment.touch();
        return toStart(a);
    }

    // ------------------------------------------------------------------ submit

    @Transactional
    public AttemptResultDto submit(Long attemptId, SubmitAttemptRequest req, AuthUser user) {
        QuizAttempt a = attempts.findForUpdate(attemptId, user.id())
                .orElseThrow(() -> new NotFoundException("Attempt not found"));
        if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new ConflictException("This attempt has already been submitted");
        }
        finalizeSubmission(a, req.answers());
        return toResult(a, false);
    }

    /** Validates answers, grades them, stores them and propagates the evidence (skills, path, notifications). */
    void finalizeSubmission(QuizAttempt a, List<AnswerSubmission> submissions) {
        Quiz quiz = a.getQuiz();
        Map<Long, Question> byId = quiz.getQuestions().stream().collect(Collectors.toMap(Question::getId, q -> q));
        Map<Long, AnswerSubmission> answers = new HashMap<>();
        for (AnswerSubmission s : submissions) {
            if (!byId.containsKey(s.questionId())) {
                throw new BadRequestException("Question " + s.questionId() + " does not belong to this quiz");
            }
            if (answers.put(s.questionId(), s) != null) {
                throw new BadRequestException("Question " + s.questionId() + " is answered twice");
            }
        }
        Instant now = Instant.now();
        a.setSubmittedAt(now);
        a.setLate(a.getExpiresAt() != null && now.isAfter(a.getExpiresAt().plus(GRACE)));

        for (Question q : quiz.getQuestions()) {
            AnswerSubmission s = answers.get(q.getId());
            Map<Long, AnswerOption> optionsById = q.getOptions().stream()
                    .collect(Collectors.toMap(AnswerOption::getId, o -> o));
            Set<Long> selected = new LinkedHashSet<>(s == null || s.selectedOptionIds() == null ? List.of()
                    : s.selectedOptionIds());
            if (!optionsById.keySet().containsAll(selected) || (q.getType() == QuestionType.SHORT_ANSWER && !selected.isEmpty())) {
                throw new BadRequestException("Invalid option for question " + q.getId());
            }
            String text = s == null || s.textAnswer() == null ? null : s.textAnswer().trim();
            Grade grade = grading.grade(q, selected, text);
            StudentAnswer sa = new StudentAnswer();
            sa.setAttempt(a);
            sa.setQuestion(q);
            sa.setTextAnswer(q.getType() == QuestionType.SHORT_ANSWER ? text : null);
            sa.setAwardedPoints(grade.awardedPoints());
            sa.setGradingStatus(grade.status());
            sa.setCorrect(grade.correct());
            selected.forEach(id -> sa.getSelectedOptions().add(optionsById.get(id)));
            if (grade.status() == GradingStatus.AUTO_GRADED) {
                sa.setGradedAt(now);
            }
            a.getAnswers().add(sa);
        }
        recomputeTotals(a);
        attempts.save(a);

        // Evidence from auto-graded answers feeds the skill model now; pending ones when the teacher grades them.
        Set<Long> assessed = skills.applyEvidence(a.getStudent().getId(),
                evidence(a.getAnswers().stream().filter(x -> x.getGradingStatus() == GradingStatus.AUTO_GRADED).toList()));
        recommendations.regenerate(a.getStudent().getId(), quiz.getCourse().getId(), assessed);
        notifyOutcome(a);
    }

    /** Totals; status GRADED only when no answer awaits review. */
    void recomputeTotals(QuizAttempt a) {
        BigDecimal earned = a.getAnswers().stream().map(StudentAnswer::getAwardedPoints).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal max = a.getQuiz().getQuestions().stream().map(Question::getPoints).reduce(BigDecimal.ZERO, BigDecimal::add);
        a.setEarnedPoints(earned);
        a.setMaxPoints(max);
        a.setScorePercent(GradingService.percent(earned, max));
        boolean pending = a.getAnswers().stream().anyMatch(x -> x.getGradingStatus() == GradingStatus.PENDING_REVIEW);
        if (pending) {
            a.setStatus(AttemptStatus.PENDING_REVIEW);
            a.setPassed(null);
        } else {
            a.setStatus(AttemptStatus.GRADED);
            a.setPassed(a.getScorePercent().compareTo(BigDecimal.valueOf(a.getQuiz().getPassingScore())) >= 0);
        }
    }

    void notifyOutcome(QuizAttempt a) {
        Quiz quiz = a.getQuiz();
        Long studentId = a.getStudent().getId();
        if (a.getStatus() == AttemptStatus.GRADED) {
            notifications.notify(studentId, NotificationType.QUIZ_RESULT, "Quiz result: " + quiz.getTitle(),
                    "You scored " + a.getScorePercent().stripTrailingZeros().toPlainString() + "% — "
                            + (Boolean.TRUE.equals(a.getPassed()) ? "passed." : "not passed yet."),
                    "/attempts/" + a.getId());
        } else {
            notifications.notify(studentId, NotificationType.QUIZ_RESULT, "Quiz submitted: " + quiz.getTitle(),
                    "Some answers are awaiting your teacher's review. Your final score will follow.",
                    "/attempts/" + a.getId());
            notifications.notify(quiz.getCourse().getTeacher().getId(), NotificationType.TEACHER_ACTIVITY,
                    "Answers to review", a.getStudent().getFullName() + " submitted " + quiz.getTitle()
                            + " with short answers to grade.", "/teacher/grading");
        }
    }

    /** Groups answers by objective: earned / possible points. */
    static Map<Long, Evidence> evidence(List<StudentAnswer> answers) {
        Map<Long, Evidence> map = new HashMap<>();
        for (StudentAnswer sa : answers) {
            LearningObjective o = sa.getQuestion().getLearningObjective();
            if (o == null) continue;
            map.merge(o.getId(), new Evidence(sa.getAwardedPoints(), sa.getQuestion().getPoints()), Evidence::plus);
        }
        return map;
    }

    // ------------------------------------------------------------------ results

    @Transactional(readOnly = true)
    public AttemptResultDto result(Long attemptId, AuthUser user) {
        QuizAttempt a = attempts.findByIdAndStudentId(attemptId, user.id())
                .orElseThrow(() -> new NotFoundException("Attempt not found"));
        if (a.getStatus() == AttemptStatus.IN_PROGRESS) {
            throw new ConflictException("This attempt is still in progress");
        }
        return toResult(a, false);
    }

    @Transactional(readOnly = true)
    public AttemptResultDto resultForTeacher(Long attemptId, AuthUser user) {
        QuizAttempt a = attempts.findById(attemptId).orElseThrow(() -> new NotFoundException("Attempt not found"));
        guard.requireOwner(a.getQuiz().getCourse(), user);
        return toResult(a, true);
    }

    @Transactional(readOnly = true)
    public PageResponse<AttemptListItemDto> mine(AuthUser user, int page, int size) {
        return PageResponse.of(attempts.findByStudentIdAndStatusNotOrderBySubmittedAtDesc(user.id(),
                AttemptStatus.IN_PROGRESS, PageRequests.of(page, size, Sort.unsorted())), this::toListItem);
    }

    @Transactional(readOnly = true)
    public List<AttemptListItemDto> quizAttempts(Long quizId, AuthUser user) {
        Quiz q = quizzes.findById(quizId).orElseThrow(() -> new NotFoundException("Quiz not found"));
        guard.requireOwner(q.getCourse(), user);
        return attempts.findByQuizIdAndStatusNotOrderBySubmittedAtDesc(quizId, AttemptStatus.IN_PROGRESS).stream()
                .map(this::toListItem).toList();
    }

    // ------------------------------------------------------------------ mapping

    AttemptResultDto toResult(QuizAttempt a, boolean teacherView) {
        Quiz quiz = a.getQuiz();
        boolean reveal = teacherView || (a.getStatus() != AttemptStatus.IN_PROGRESS && quiz.isShowAnswersAfterSubmit());
        Map<Long, StudentAnswer> byQuestion = a.getAnswers().stream()
                .collect(Collectors.toMap(x -> x.getQuestion().getId(), x -> x));
        List<QuestionResultDto> questions = new ArrayList<>();
        Map<Long, BigDecimal[]> perObjective = new LinkedHashMap<>();
        Map<Long, LearningObjective> objectives = new HashMap<>();
        for (Question q : quiz.getQuestions()) {
            StudentAnswer sa = byQuestion.get(q.getId());
            List<ResultOptionDto> options = q.getType() == QuestionType.SHORT_ANSWER ? List.of()
                    : q.getOptions().stream().map(o -> new ResultOptionDto(o.getId(), o.getText(),
                    reveal ? o.isCorrect() : null)).toList();
            List<String> accepted = reveal && q.getType() == QuestionType.SHORT_ANSWER
                    ? q.getOptions().stream().map(AnswerOption::getText).toList() : null;
            LearningObjective o = q.getLearningObjective();
            questions.add(new QuestionResultDto(q.getId(), q.getType(), q.getStatement(), q.getPoints(),
                    sa == null ? BigDecimal.ZERO : sa.getAwardedPoints(),
                    sa == null ? null : sa.getGradingStatus(), sa == null ? null : sa.getCorrect(),
                    sa == null ? List.of() : sa.getSelectedOptions().stream().map(AnswerOption::getId).sorted().toList(),
                    sa == null ? null : sa.getTextAnswer(), sa == null ? null : sa.getFeedback(),
                    options, reveal ? q.getExplanation() : null, accepted, o == null ? null : ObjectiveRef.from(o)));
            if (o != null && sa != null && sa.getGradingStatus() != GradingStatus.PENDING_REVIEW) {
                objectives.put(o.getId(), o);
                perObjective.merge(o.getId(), new BigDecimal[]{sa.getAwardedPoints(), q.getPoints()},
                        (x, y) -> new BigDecimal[]{x[0].add(y[0]), x[1].add(y[1])});
            }
        }
        List<ObjectiveScoreDto> objectiveScores = perObjective.entrySet().stream().map(e -> {
            LearningObjective o = objectives.get(e.getKey());
            return new ObjectiveScoreDto(o.getId(), o.getCode(), o.getTitle(), e.getValue()[0], e.getValue()[1],
                    GradingService.percent(e.getValue()[0], e.getValue()[1]));
        }).sorted(Comparator.comparing(ObjectiveScoreDto::percent)).toList();
        int left = Math.max(0, quiz.getMaxAttempts() - attempts.countByQuizIdAndStudentId(quiz.getId(), a.getStudent().getId()));
        Course c = quiz.getCourse();
        return new AttemptResultDto(a.getId(), quiz.getId(), quiz.getTitle(), c.getId(), c.getTitle(),
                a.getStudent().getFullName(), a.getAttemptNumber(), a.getStatus(), a.getStartedAt(), a.getSubmittedAt(),
                a.isLate(), a.getEarnedPoints(), a.getMaxPoints(), a.getScorePercent(), a.getPassed(),
                quiz.getPassingScore(), reveal, left, questions, objectiveScores);
    }

    private AttemptStartDto toStart(QuizAttempt a) {
        Quiz quiz = a.getQuiz();
        List<Question> ordered = new ArrayList<>(quiz.getQuestions());
        Random random = new Random(a.getId());   // stable order when the attempt is resumed
        if (quiz.isShuffleQuestions()) {
            Collections.shuffle(ordered, random);
        }
        List<DeliveredQuestionDto> delivered = ordered.stream().map(q -> {
            List<AnswerOption> opts = new ArrayList<>(q.getOptions());
            if (quiz.isShuffleQuestions() && q.getType() != QuestionType.TRUE_FALSE) {
                Collections.shuffle(opts, random);
            }
            return mapper.toDelivered(q, opts);
        }).toList();
        return new AttemptStartDto(a.getId(), a.getAttemptNumber(), a.getStartedAt(), a.getExpiresAt(),
                new QuizDeliveryDto(quiz.getId(), quiz.getTitle(), quiz.getDescription(), quiz.getDurationMinutes(),
                        quiz.getPassingScore(), delivered));
    }

    private StudentQuizDto toStudentQuiz(Quiz q, Long studentId) {
        List<QuizAttempt> list = attempts.findByQuizIdAndStudentIdOrderByAttemptNumberAsc(q.getId(), studentId);
        Long inProgress = list.stream().filter(a -> a.getStatus() == AttemptStatus.IN_PROGRESS)
                .map(QuizAttempt::getId).findFirst().orElse(null);
        BigDecimal best = list.stream().filter(a -> a.getStatus() == AttemptStatus.GRADED)
                .map(QuizAttempt::getScorePercent).max(Comparator.naturalOrder()).orElse(null);
        Boolean passed = list.stream().anyMatch(a -> Boolean.TRUE.equals(a.getPassed())) ? Boolean.TRUE
                : best == null ? null : Boolean.FALSE;
        return new StudentQuizDto(q.getId(), q.getCourse().getId(), q.getCourse().getTitle(), q.getTitle(),
                q.getDescription(), q.getKind(), q.getDifficulty(), q.getDurationMinutes(), q.getPassingScore(),
                q.getMaxAttempts(), q.getQuestions().size(), list.size(), inProgress, best, passed,
                list.stream().map(a -> new StudentAttemptSummaryDto(a.getId(), a.getAttemptNumber(), a.getStatus(),
                        a.getScorePercent(), a.getPassed(), a.getStartedAt(), a.getSubmittedAt())).toList());
    }

    private AttemptListItemDto toListItem(QuizAttempt a) {
        return new AttemptListItemDto(a.getId(), a.getQuiz().getId(), a.getQuiz().getTitle(),
                a.getQuiz().getCourse().getId(), a.getQuiz().getCourse().getTitle(), a.getStudent().getId(),
                a.getStudent().getFullName(), a.getAttemptNumber(), a.getStatus(), a.getScorePercent(), a.getPassed(),
                a.isLate(), a.getSubmittedAt());
    }

    private Quiz requirePublished(Long quizId) {
        return quizzes.findByIdAndStatus(quizId, QuizStatus.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Quiz not found"));
    }
}
