package com.edusmart.enrollment;

import com.edusmart.course.Course;
import com.edusmart.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Student ↔ course association with its own attributes (status, cached progress, dates). */
@Entity
@Table(name = "enrollments")
@Getter
@Setter
@NoArgsConstructor
public class Enrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    /** Cached value of completed lessons / total lessons (recomputed by ProgressService). */
    @Column(nullable = false)
    private BigDecimal progressPercent = BigDecimal.ZERO;

    @Column(nullable = false)
    private Instant enrolledAt = Instant.now();

    private Instant completedAt;

    @Column(nullable = false)
    private Instant lastActivityAt = Instant.now();

    private Instant lastReminderAt;

    public void touch() {
        this.lastActivityAt = Instant.now();
    }

    public boolean grantsAccess() {
        return status == EnrollmentStatus.ACTIVE || status == EnrollmentStatus.COMPLETED;
    }
}
