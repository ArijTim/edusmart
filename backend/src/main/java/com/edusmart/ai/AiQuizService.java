package com.edusmart.ai;

import com.edusmart.ai.AiDtos.*;
import com.edusmart.ai.AiPayloads.*;
import com.edusmart.assessment.*;
import com.edusmart.assessment.AssessmentDtos.EditorQuestionDto;
import com.edusmart.assessment.AssessmentDtos.OptionInput;
import com.edusmart.assessment.QuizService.QuestionDraft;
import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.TooManyRequestsException;
import com.edusmart.config.AppProperties;
import com.edusmart.course.Course;
import com.edusmart.lesson.LearningObjective;
import com.edusmart.lesson.LearningObjectiveRepository;
import com.edusmart.lesson.Lesson;
import com.edusmart.lesson.LessonRepository;
import com.edusmart.module.CourseModule;
import com.edusmart.module.CourseModuleRepository;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI quiz generation workflow. Deliberately NOT @Transactional: the HTTP call to the AI service can take
 * tens of seconds and must not hold a database connection. Persistence happens in short transactions
 * ({@link AiQuizPersistence}). The resulting quiz is ALWAYS a DRAFT — publication stays a teacher action.
 */
@Service
@RequiredArgsConstructor
public class AiQuizService {
    private static final Logger log = LoggerFactory.getLogger(AiQuizService.class);

    private final AiServiceClient client;
    private final AiQuizPersistence persistence;
    private final AiQuizGenerationRepository generations;
    private final OwnershipGuard guard;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final LearningObjectiveRepository objectives;
    private final QuestionValidator validator;
    private final QuizService quizService;
    private final AppProperties props;
    private final TransactionTemplate tx;

    /** Everything the prompt needs, loaded in a short read-only transaction. */
    record Context(Long courseId, String courseTitle, String lessonTitle, String material, List<LearningObjective> objectives,
                   Long moduleId, Long lessonId, String language) {}

    public GenerationResultDto generate(GenerateQuizRequest req, AuthUser user) {
        Context ctx = tx.execute(s -> loadContext(req.courseId(), req.moduleId(), req.lessonId(), user));
        enforceRateLimit(user);
        String types = req.questionTypes().stream().distinct().map(Enum::name).collect(Collectors.joining(","));
        Long generationId = persistence.start(user.id(), ctx.courseId(), ctx.moduleId(), ctx.lessonId(),
                req.topic().trim(), req.difficulty(), req.questionCount(), types);
        Instant t0 = Instant.now();
        try {
            GeneratedQuizPayload payload = client.generateQuiz(new GenerateQuizPayload(ctx.courseTitle(), ctx.lessonTitle(),
                    req.topic().trim(), req.difficulty().name(), req.questionCount(),
                    req.questionTypes().stream().distinct().map(Enum::name).toList(), objectivePayloads(ctx),
                    ctx.material(), List.of(), ctx.language()));
            Set<QuestionType> allowed = EnumSet.copyOf(req.questionTypes());
            Converted converted = convert(payload.questions(), allowed, req.difficulty(), ctx, new HashSet<>());
            if (converted.drafts().isEmpty()) {
                throw new AiServiceException("The AI produced no valid question, please retry");
            }
            String title = req.title() == null || req.title().isBlank() ? "AI quiz — " + req.topic().trim() : req.title().trim();
            AiQuizGeneration g = persistence.complete(generationId, title, converted.drafts(), payload.provider(),
                    payload.model(), Duration.between(t0, Instant.now()).toMillis());
            log.info("AI generation {} succeeded: {} question(s) kept, {} rejected", generationId,
                    converted.drafts().size(), converted.rejected());
            GenerationDto dto = tx.execute(s -> GenerationDto.from(generations.findById(g.getId()).orElseThrow()));
            return new GenerationResultDto(dto, g.getQuiz().getId(), converted.drafts().size(), converted.rejected());
        } catch (RuntimeException e) {
            persistence.fail(generationId, e.getMessage(), Duration.between(t0, Instant.now()).toMillis());
            if (e instanceof AiServiceException) throw e;
            throw new AiServiceException("The AI generation failed: " + e.getMessage(), e);
        }
    }

    /** Replaces one question with a new AI-generated one (same id and position), avoiding duplicates. */
    public EditorQuestionDto regenerateQuestion(Long questionId, RegenerateQuestionRequest req, AuthUser user) {
        record Prep(Context ctx, QuestionType type, Difficulty difficulty, String topic, List<String> avoid) {}
        Prep prep = tx.execute(s -> {
            Question q = quizService.requireOwnedQuestion(questionId, user);
            Quiz quiz = q.getQuiz();
            Context ctx = loadContext(quiz.getCourse().getId(), quiz.getModule() == null ? null : quiz.getModule().getId(),
                    quiz.getLesson() == null ? null : quiz.getLesson().getId(), user);
            List<String> avoid = quiz.getQuestions().stream().map(Question::getStatement).toList();
            String topic = q.getLearningObjective() != null ? q.getLearningObjective().getTitle() : quiz.getTitle();
            return new Prep(ctx, req != null && req.type() != null ? req.type() : q.getType(), q.getDifficulty(), topic, avoid);
        });
        enforceRateLimit(user);
        Long generationId = persistence.start(user.id(), prep.ctx().courseId(), prep.ctx().moduleId(), prep.ctx().lessonId(),
                prep.topic(), prep.difficulty(), 1, prep.type().name());
        Instant t0 = Instant.now();
        try {
            GeneratedQuizPayload payload = client.generateQuiz(new GenerateQuizPayload(prep.ctx().courseTitle(),
                    prep.ctx().lessonTitle(), prep.topic(), prep.difficulty().name(), 1, List.of(prep.type().name()),
                    objectivePayloads(prep.ctx()), prep.ctx().material(), prep.avoid(), prep.ctx().language()));
            Set<String> seen = prep.avoid().stream().map(GradingService::normalize).collect(Collectors.toCollection(HashSet::new));
            Converted converted = convert(payload.questions(), EnumSet.of(prep.type()), prep.difficulty(), prep.ctx(), seen);
            if (converted.drafts().isEmpty()) {
                throw new AiServiceException("The AI did not produce a valid new question, please retry");
            }
            EditorQuestionDto dto = tx.execute(s -> {
                Question q = quizService.requireOwnedQuestion(questionId, user);
                QuestionDraft d = converted.drafts().get(0);
                // keep the teacher's points for this question
                return quizService.replaceQuestionContent(q, new QuestionDraft(d.type(), d.statement(), d.explanation(),
                        d.difficulty(), q.getPoints(), d.objectiveId() != null ? d.objectiveId()
                        : q.getLearningObjective() == null ? null : q.getLearningObjective().getId(), d.options()));
            });
            persistence.succeedRegeneration(generationId, tx.execute(s -> quizService.requireOwnedQuestion(questionId, user)
                    .getQuiz().getId()), payload.provider(), payload.model(), Duration.between(t0, Instant.now()).toMillis());
            return dto;
        } catch (RuntimeException e) {
            persistence.fail(generationId, e.getMessage(), Duration.between(t0, Instant.now()).toMillis());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<GenerationDto> history(AuthUser user) {
        return generations.findTop20ByTeacherIdOrderByCreatedAtDesc(user.id()).stream().map(GenerationDto::from).toList();
    }

    // ------------------------------------------------------------------ helpers

    record Converted(List<QuestionDraft> drafts, int rejected) {}

    /**
     * Spring's own validation of the AI output: allowed types only, structural rules, objective codes of THIS
     * course only, no duplicate statements. Invalid questions are dropped (and counted), never stored.
     */
    Converted convert(List<GeneratedQuestion> generated, Set<QuestionType> allowed, Difficulty defaultDifficulty,
                      Context ctx, Set<String> seenStatements) {
        Map<String, Long> objectiveIds = new HashMap<>();
        ctx.objectives().forEach(o -> objectiveIds.put(o.getCode().toUpperCase(), o.getId()));
        List<QuestionDraft> drafts = new ArrayList<>();
        int rejected = 0;
        for (GeneratedQuestion g : generated == null ? List.<GeneratedQuestion>of() : generated) {
            QuestionType type;
            try {
                type = QuestionType.valueOf(String.valueOf(g.type()).trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                rejected++;
                continue;
            }
            List<OptionInput> options = type == QuestionType.SHORT_ANSWER
                    ? Optional.ofNullable(g.acceptedAnswers()).orElse(List.of()).stream().map(a -> new OptionInput(a, true)).toList()
                    : Optional.ofNullable(g.options()).orElse(List.of()).stream().map(o -> new OptionInput(o.text(), o.correct())).toList();
            String key = GradingService.normalize(g.statement());
            if (!allowed.contains(type) || key.isEmpty() || !seenStatements.add(key)
                    || !validator.validate(type, g.statement(), options).isEmpty()) {
                rejected++;
                continue;
            }
            Difficulty difficulty = parseDifficulty(g.difficulty(), defaultDifficulty);
            Long objectiveId = g.objectiveCode() == null ? null : objectiveIds.get(g.objectiveCode().trim().toUpperCase());
            drafts.add(new QuestionDraft(type, g.statement().trim(), g.explanation(), difficulty, BigDecimal.ONE,
                    objectiveId, options));
        }
        return new Converted(drafts, rejected);
    }

    private Context loadContext(Long courseId, Long moduleId, Long lessonId, AuthUser user) {
        Course course = guard.requireOwnedCourse(courseId, user);
        CourseModule module = moduleId == null ? null : modules.findById(moduleId)
                .filter(m -> m.getCourse().getId().equals(courseId))
                .orElseThrow(() -> new BadRequestException("The module does not belong to this course"));
        Lesson lesson = lessonId == null ? null : lessons.findById(lessonId)
                .filter(l -> l.getModule().getCourse().getId().equals(courseId))
                .orElseThrow(() -> new BadRequestException("The lesson does not belong to this course"));
        if (module == null && lesson != null) {
            module = lesson.getModule();
        }
        StringBuilder material = new StringBuilder();
        List<LearningObjective> relevant;
        if (lesson != null) {
            material.append("# ").append(lesson.getTitle()).append("\n\n").append(Objects.toString(lesson.getContent(), ""));
            relevant = new ArrayList<>(lesson.getObjectives());
        } else if (module != null) {
            for (Lesson l : module.getLessons()) {
                material.append("# ").append(l.getTitle()).append("\n\n").append(Objects.toString(l.getContent(), "")).append("\n\n");
            }
            relevant = module.getLessons().stream().flatMap(l -> l.getObjectives().stream()).distinct().collect(Collectors.toList());
        } else {
            material.append(Objects.toString(course.getDescription(), course.getSummary()));
            relevant = new ArrayList<>();
        }
        if (relevant.isEmpty()) {
            relevant = objectives.findByCourseIdOrderByCodeAsc(courseId);
        }
        relevant.forEach(o -> { o.getCode(); o.getTitle(); });   // initialise while the session is open
        return new Context(courseId, course.getTitle(), lesson != null ? lesson.getTitle() : module != null ? module.getTitle() : null,
                truncate(material.toString(), props.ai().maxContextChars()), relevant,
                module == null ? null : module.getId(), lesson == null ? null : lesson.getId(), course.getLanguage());
    }

    private void enforceRateLimit(AuthUser user) {
        long recent = generations.countByTeacherIdAndCreatedAtAfter(user.id(), Instant.now().minus(Duration.ofHours(1)));
        if (recent >= props.ai().generationsPerHour()) {
            throw new TooManyRequestsException("AI generation limit reached (" + props.ai().generationsPerHour()
                    + " per hour). Please try again later.");
        }
    }

    private static List<ObjectivePayload> objectivePayloads(Context ctx) {
        return ctx.objectives().stream().map(o -> new ObjectivePayload(o.getCode(), o.getTitle())).toList();
    }

    /** Cuts at a paragraph boundary to stay within the LLM context budget. */
    static String truncate(String text, int max) {
        if (text.length() <= max) return text;
        int cut = text.lastIndexOf("\n\n", max);
        return text.substring(0, cut > max / 2 ? cut : max);
    }

    private static Difficulty parseDifficulty(String value, Difficulty fallback) {
        try {
            return value == null ? fallback : Difficulty.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
