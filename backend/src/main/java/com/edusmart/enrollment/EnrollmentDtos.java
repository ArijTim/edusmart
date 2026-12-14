package com.edusmart.enrollment;

import com.edusmart.course.CourseDifficulty;

import java.math.BigDecimal;
import java.time.Instant;

public final class EnrollmentDtos {
    private EnrollmentDtos() {}

    public record NextLessonDto(Long id, String title) {}

    public record EnrollmentDto(Long id, Long courseId, String courseTitle, String courseSummary,
                                CourseDifficulty difficulty, String thumbnailUrl, String teacherName,
                                EnrollmentStatus status, BigDecimal progressPercent, Instant enrolledAt,
                                Instant completedAt, Instant lastActivityAt, NextLessonDto nextLesson) {}

    /** Enrollment as seen by a teacher (their course) or an administrator. */
    public record EnrollmentAdminDto(Long id, Long studentId, String studentName, String studentEmail,
                                     Long courseId, String courseTitle, EnrollmentStatus status,
                                     BigDecimal progressPercent, Instant enrolledAt, Instant lastActivityAt) {
        public static EnrollmentAdminDto from(Enrollment e) {
            return new EnrollmentAdminDto(e.getId(), e.getStudent().getId(), e.getStudent().getFullName(),
                    e.getStudent().getEmail(), e.getCourse().getId(), e.getCourse().getTitle(), e.getStatus(),
                    e.getProgressPercent(), e.getEnrolledAt(), e.getLastActivityAt());
        }
    }
}
