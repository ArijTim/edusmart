package com.edusmart.recommendation;

import com.edusmart.assessment.*;
import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.course.Course;
import com.edusmart.enrollment.EnrollmentService;
import com.edusmart.lesson.*;
import com.edusmart.notification.NotificationService;
import com.edusmart.notification.NotificationType;
import com.edusmart.progress.LessonProgress;
import com.edusmart.progress.LessonProgressRepository;
import com.edusmart.recommendation.RecommendationEngine.*;
import com.edusmart.user.User;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** Builds the engine snapshot from real data, persists learning paths and exposes them. */
@Service
@RequiredArgsConstructor
public class RecommendationService {
    private static final Set<RecommendationType> LESSON_TYPES = EnumSet.of(RecommendationType.REVIEW_LESSON,
            RecommendationType.STUDY_PREREQUISITE, RecommendationType.CONTINUE_LESSON);

    private final RecommendationEngine engine = new RecommendationEngine();
    private final RecommendationRepository recommendations;
    private final LearningPathRepository paths;
    private final StudentSkillRepository skills;
    private final LearningObjectiveRepository objectives;
    private final LessonRepository lessons;
    private final LessonProgressRepository progress;
    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final EnrollmentService enrollmentService;
    private final NotificationService notifications;
    private final EntityManager em;

    public record RecommendationDto(Long id, RecommendationType type, String title, String reason, Long courseId,
                                    String courseTitle, Long objectiveId, String objectiveCode, String objectiveTitle,
                                    Long lessonId, Long quizId, BigDecimal score, Priority priority,
                                    RecommendationStatus status, int rank, Instant createdAt) {}

    public record LearningPathDto(Long courseId, String courseTitle, String summary, Instant generatedAt,
                                  List<RecommendationDto> items) {}

    // ------------------------------------------------------------------ regeneration

    /** Supersedes pending items and stores a fresh ranked path. Joins the caller's transaction. */
    @Transactional
    public LearningPathDto regenerate(Long studentId, Long courseId, Set<Long> recentObjectiveIds) {
        Course course = em.find(Course.class, courseId);
        List<Recommendation> previous = recommendations.findByStudentIdAndCourseIdAndStatus(studentId, courseId,
                RecommendationStatus.PENDING);
        Set<String> previousHigh = previous.stream().filter(r -> r.getPriority() == Priority.HIGH)
                .map(RecommendationService::activityKey).collect(Collectors.toSet());
        previous.forEach(r -> r.setStatus(RecommendationStatus.SUPERSEDED));

        List<Candidate> candidates = engine.recommend(snapshot(studentId, courseId, recentObjectiveIds));

        LearningPath path = paths.findByStudentIdAndCourseId(studentId, courseId).orElseGet(() -> {
            LearningPath p = new LearningPath();
            p.setStudent(em.getReference(User.class, studentId));
            p.setCourse(course);
            return p;
        });
        path.setGeneratedAt(Instant.now());
        path.setSummary(summary(studentId, courseId, candidates));
        paths.save(path);

        int rank = 1;
        List<Recommendation> created = new ArrayList<>();
        for (Candidate c : candidates) {
            Recommendation r = new Recommendation();
            r.setStudent(em.getReference(User.class, studentId));
            r.setCourse(course);
            r.setLearningPath(path);
            r.setType(c.type());
            r.setTitle(c.title());
            r.setReason(c.reason().length() > 1000 ? c.reason().substring(0, 999) + "…" : c.reason());
            r.setScore(c.score());
            r.setPriority(c.priority());
            r.setRank(rank++);
            r.setObjective(c.objectiveId() == null ? null : em.getReference(LearningObjective.class, c.objectiveId()));
            r.setLesson(c.lessonId() == null ? null : em.getReference(Lesson.class, c.lessonId()));
            r.setQuiz(c.quizId() == null ? null : em.getReference(Quiz.class, c.quizId()));
            created.add(recommendations.save(r));
        }
        created.stream().filter(r -> r.getPriority() == Priority.HIGH && !previousHigh.contains(activityKey(r)))
                .findFirst().ifPresent(r -> notifications.notify(studentId, NotificationType.RECOMMENDATION,
                        "New priority activity", r.getTitle() + " — " + r.getReason(), "/learn/path?course=" + courseId));
        return toPathDto(path, created);
    }

    /** Lesson completed: matching pending lesson recommendations are done; the path is refreshed. */
    @Transactional
    public void onLessonCompleted(Long studentId, Long lessonId) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow();
        recommendations.completeForLesson(studentId, lessonId, LESSON_TYPES);
        em.flush();
        regenerate(studentId, lesson.getModule().getCourse().getId(), Set.of());
    }

    Snapshot snapshot(Long studentId, Long courseId, Set<Long> recent) {
        List<LearningObjective> objs = objectives.findByCourseIdOrderByCodeAsc(courseId);
        List<ObjectiveInfo> objectiveInfos = objs.stream().map(o -> new ObjectiveInfo(o.getId(), o.getCode(), o.getTitle(),
                o.getPrerequisites().stream().map(LearningObjective::getId).toList(),
                o.getLessons().stream().map(Lesson::getId).toList())).toList();

        Map<Long, SkillInfo> skillMap = new HashMap<>();
        skills.findByStudentAndCourse(studentId, courseId).forEach(s -> skillMap.put(s.getObjective().getId(),
                new SkillInfo(s.getMastery(), s.getLevel(), s.getLastScore(), s.getLastAssessedAt())));

        Set<Long> completed = progress.findByStudentAndCourse(studentId, courseId).stream()
                .filter(LessonProgress::isCompleted).map(p -> p.getLesson().getId()).collect(Collectors.toSet());
        List<Lesson> ordered = lessons.findByCourseOrdered(courseId);
        List<LessonInfo> lessonInfos = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            Lesson l = ordered.get(i);
            lessonInfos.add(new LessonInfo(l.getId(), l.getTitle(), i, completed.contains(l.getId())));
        }

        List<QuizInfo> quizInfos = quizzes.findByCourseIdAndStatusOrderByCreatedAtAsc(courseId, QuizStatus.PUBLISHED)
                .stream().map(q -> {
                    List<QuizAttempt> list = attempts.findByQuizIdAndStudentIdOrderByAttemptNumberAsc(q.getId(), studentId);
                    BigDecimal latest = list.stream().filter(a -> a.getStatus() == AttemptStatus.GRADED)
                            .reduce((a, b) -> b).map(QuizAttempt::getScorePercent).orElse(null);
                    boolean passed = list.stream().anyMatch(a -> Boolean.TRUE.equals(a.getPassed()));
                    boolean inProgress = list.stream().anyMatch(a -> a.getStatus() == AttemptStatus.IN_PROGRESS);
                    return new QuizInfo(q.getId(), q.getTitle(), q.getDifficulty() == Difficulty.HARD, q.getMaxAttempts(),
                            list.size(), latest, passed, q.getPassingScore(), inProgress);
                }).toList();

        Map<Long, Instant> reviewedAt = new HashMap<>();
        recommendations.findByStudentIdAndCourseIdAndStatus(studentId, courseId, RecommendationStatus.COMPLETED).stream()
                .filter(r -> r.getLesson() != null && r.getType() != RecommendationType.CONTINUE_LESSON)
                .forEach(r -> reviewedAt.merge(r.getLesson().getId(), r.getUpdatedAt(),
                        (a, b) -> a.isAfter(b) ? a : b));
        return new Snapshot(objectiveInfos, skillMap, lessonInfos, quizInfos, recent == null ? Set.of() : recent, reviewedAt);
    }

    private String summary(Long studentId, Long courseId, List<Candidate> candidates) {
        long gaps = skills.findByStudentAndCourse(studentId, courseId).stream()
                .filter(s -> s.getLevel() != SkillLevel.PROFICIENT).count();
        String next = candidates.isEmpty() ? "nothing pending — well done" : "next: " + candidates.get(0).title();
        return gaps + " knowledge gap" + (gaps == 1 ? "" : "s") + " · " + next;
    }

    // ------------------------------------------------------------------ queries & status updates

    @Transactional(readOnly = true)
    public List<LearningPathDto> myPaths(Long studentId) {
        return paths.findByStudentIdOrderByGeneratedAtDesc(studentId).stream()
                .map(p -> toPathDto(p, recommendations.findByStudentIdAndCourseIdAndStatusOrderByRankAsc(studentId,
                        p.getCourse().getId(), RecommendationStatus.PENDING)))
                .toList();
    }

    @Transactional
    public LearningPathDto pathForCourse(Long studentId, Long courseId, boolean refresh) {
        enrollmentService.requireActiveEnrollment(studentId, courseId);
        Optional<LearningPath> path = paths.findByStudentIdAndCourseId(studentId, courseId);
        if (refresh || path.isEmpty()) {
            return regenerate(studentId, courseId, Set.of());
        }
        return toPathDto(path.get(), recommendations.findByStudentIdAndCourseIdAndStatusOrderByRankAsc(studentId,
                courseId, RecommendationStatus.PENDING));
    }

    @Transactional(readOnly = true)
    public List<RecommendationDto> pending(Long studentId, int limit) {
        return recommendations.findByStudentIdAndStatusOrderByScoreDesc(studentId, RecommendationStatus.PENDING).stream()
                .limit(Math.max(1, Math.min(limit, 50))).map(RecommendationService::toDto).toList();
    }

    @Transactional
    public RecommendationDto updateStatus(Long id, Long studentId, RecommendationStatus status) {
        if (status != RecommendationStatus.COMPLETED && status != RecommendationStatus.DISMISSED) {
            throw new BadRequestException("Status must be COMPLETED or DISMISSED");
        }
        Recommendation r = recommendations.findByIdAndStudentId(id, studentId)
                .orElseThrow(() -> new NotFoundException("Recommendation not found"));
        if (r.getStatus() != RecommendationStatus.PENDING) {
            throw new BadRequestException("Only pending recommendations can be updated");
        }
        r.setStatus(status);
        return toDto(r);
    }

    private static String activityKey(Recommendation r) {
        return r.getType() + ":" + (r.getLesson() != null ? r.getLesson().getId() : "") + ":"
                + (r.getQuiz() != null ? r.getQuiz().getId() : "");
    }

    private LearningPathDto toPathDto(LearningPath p, List<Recommendation> items) {
        return new LearningPathDto(p.getCourse().getId(), p.getCourse().getTitle(), p.getSummary(), p.getGeneratedAt(),
                items.stream().map(RecommendationService::toDto).toList());
    }

    static RecommendationDto toDto(Recommendation r) {
        LearningObjective o = r.getObjective();
        return new RecommendationDto(r.getId(), r.getType(), r.getTitle(), r.getReason(), r.getCourse().getId(),
                r.getCourse().getTitle(), o == null ? null : o.getId(), o == null ? null : o.getCode(),
                o == null ? null : o.getTitle(), r.getLesson() == null ? null : r.getLesson().getId(),
                r.getQuiz() == null ? null : r.getQuiz().getId(), r.getScore(), r.getPriority(), r.getStatus(),
                r.getRank(), r.getCreatedAt());
    }
}
