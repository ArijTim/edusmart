package com.edusmart.enrollment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);

    @EntityGraph(attributePaths = {"course", "course.teacher", "course.category"})
    List<Enrollment> findByStudentIdAndStatusNotOrderByLastActivityAtDesc(Long studentId, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"student"})
    List<Enrollment> findByCourseIdAndStatusNot(Long courseId, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"student"})
    List<Enrollment> findByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"student", "course"})
    @Query("""
            select e from Enrollment e
            where (:courseId is null or e.course.id = :courseId)
              and (:status is null or e.status = :status)
            """)
    Page<Enrollment> search(@Param("courseId") Long courseId, @Param("status") EnrollmentStatus status, Pageable p);

    /** Active enrollments inactive since {@code before} that have not been reminded since their last activity. */
    @EntityGraph(attributePaths = {"course"})
    @Query("""
            select e from Enrollment e
            where e.status = com.edusmart.enrollment.EnrollmentStatus.ACTIVE
              and e.lastActivityAt < :before
              and (e.lastReminderAt is null or e.lastReminderAt < e.lastActivityAt)
            """)
    List<Enrollment> findDueForReminder(@Param("before") Instant before);

    long countByStatus(EnrollmentStatus status);
}
