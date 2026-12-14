package com.edusmart.assessment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, Long> {

    /** Manual-grading queue: pending answers of the courses owned by the teacher (all courses for admins). */
    @EntityGraph(attributePaths = {"attempt", "attempt.student", "attempt.quiz", "question"})
    @Query("""
            select sa from StudentAnswer sa
            where sa.gradingStatus = com.edusmart.assessment.GradingStatus.PENDING_REVIEW
              and (:teacherId is null or sa.attempt.quiz.course.teacher.id = :teacherId)
            order by sa.attempt.submittedAt asc
            """)
    List<StudentAnswer> findPending(@Param("teacherId") Long teacherId);

    long countByAttemptIdAndGradingStatus(Long attemptId, GradingStatus status);
}
