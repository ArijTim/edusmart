package com.edusmart.progress;

import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.course.Course;
import com.edusmart.enrollment.Enrollment;
import com.edusmart.enrollment.EnrollmentService;
import com.edusmart.enrollment.EnrollmentStatus;
import com.edusmart.lesson.Lesson;
import com.edusmart.lesson.LessonRepository;
import com.edusmart.recommendation.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProgressService {
    /** A single heartbeat can add at most this many seconds (the client sends one every 30 s). */
    static final int MAX_SECONDS_PER_CALL = 120;

    private final LessonRepository lessons;
    private final LessonProgressRepository progress;
    private final EnrollmentService enrollmentService;
    private final RecommendationService recommendations;

    public record CourseProgressDto(Long courseId, EnrollmentStatus status, BigDecimal progressPercent,
                                    long completedLessons, long totalLessons, List<Long> completedLessonIds,
                                    Instant completedAt) {}

    /** Idempotent: completing an already completed lesson changes nothing. */
    @Transactional
    public CourseProgressDto completeLesson(Long lessonId, Long studentId) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson not found"));
        Course course = lesson.getModule().getCourse();
        Enrollment enrollment = enrollmentService.requireActiveEnrollment(studentId, course.getId());
        LessonProgress p = progress.findByStudentIdAndLessonId(studentId, lessonId)
                .orElseGet(() -> LessonProgress.start(enrollment.getStudent(), lesson));
        if (!p.isCompleted()) {
            p.setCompleted(true);
            p.setCompletedAt(Instant.now());
        }
        p.setLastViewedAt(Instant.now());
        progress.save(p);
        enrollment.touch();
        recomputeProgress(enrollment);
        recommendations.onLessonCompleted(studentId, lessonId);
        return courseProgress(course.getId(), studentId);
    }

    @Transactional
    public void addTime(Long lessonId, Long studentId, int seconds) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson not found"));
        Enrollment enrollment = enrollmentService.requireActiveEnrollment(studentId, lesson.getModule().getCourse().getId());
        LessonProgress p = progress.findByStudentIdAndLessonId(studentId, lessonId)
                .orElseGet(() -> progress.save(LessonProgress.start(enrollment.getStudent(), lesson)));
        int bounded = Math.max(0, Math.min(seconds, MAX_SECONDS_PER_CALL));
        p.setTimeSpentSeconds(p.getTimeSpentSeconds() + bounded);
        p.setLastViewedAt(Instant.now());
        enrollment.touch();
    }

    @Transactional(readOnly = true)
    public CourseProgressDto courseProgress(Long courseId, Long studentId) {
        Enrollment e = enrollmentService.requireActiveEnrollment(studentId, courseId);
        List<Long> done = progress.findByStudentAndCourse(studentId, courseId).stream()
                .filter(LessonProgress::isCompleted).map(p -> p.getLesson().getId()).sorted().toList();
        long total = lessons.countByCourseId(courseId);
        return new CourseProgressDto(courseId, e.getStatus(), e.getProgressPercent(), done.size(), total, done,
                e.getCompletedAt());
    }

    /** progress % = completed lessons that still exist / current number of lessons. */
    void recomputeProgress(Enrollment e) {
        Long courseId = e.getCourse().getId();
        Set<Long> courseLessonIds = lessons.findByCourseOrdered(courseId).stream().map(Lesson::getId)
                .collect(Collectors.toSet());
        long done = progress.findByStudentAndCourse(e.getStudent().getId(), courseId).stream()
                .filter(LessonProgress::isCompleted).filter(p -> courseLessonIds.contains(p.getLesson().getId()))
                .count();
        BigDecimal percent = courseLessonIds.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(done * 100.0 / courseLessonIds.size()).setScale(2, RoundingMode.HALF_UP);
        e.setProgressPercent(percent);
        if (percent.compareTo(BigDecimal.valueOf(100)) >= 0 && e.getStatus() == EnrollmentStatus.ACTIVE) {
            e.setStatus(EnrollmentStatus.COMPLETED);
            e.setCompletedAt(Instant.now());
        }
    }
}
