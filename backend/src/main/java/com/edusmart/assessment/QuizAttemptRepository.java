package com.edusmart.assessment;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    /** Ownership is part of the query: another student's attempt simply "does not exist". */
    Optional<QuizAttempt> findByIdAndStudentId(Long id, Long studentId);

    /** SELECT … FOR UPDATE: serialises concurrent submissions of the same attempt. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from QuizAttempt a where a.id = :id and a.student.id = :studentId")
    Optional<QuizAttempt> findForUpdate(@Param("id") Long id, @Param("studentId") Long studentId);

    int countByQuizIdAndStudentId(Long quizId, Long studentId);

    Optional<QuizAttempt> findFirstByQuizIdAndStudentIdAndStatus(Long quizId, Long studentId, AttemptStatus status);

    List<QuizAttempt> findByQuizIdAndStudentIdOrderByAttemptNumberAsc(Long quizId, Long studentId);

    @EntityGraph(attributePaths = {"quiz", "quiz.course"})
    Page<QuizAttempt> findByStudentIdAndStatusNotOrderBySubmittedAtDesc(Long studentId, AttemptStatus status, Pageable p);

    @EntityGraph(attributePaths = {"student"})
    List<QuizAttempt> findByQuizIdAndStatusNotOrderBySubmittedAtDesc(Long quizId, AttemptStatus status);

    boolean existsByQuizId(Long quizId);

    @EntityGraph(attributePaths = {"quiz", "quiz.course"})
    @Query("""
            select a from QuizAttempt a
            where a.student.id = :studentId and a.status = com.edusmart.assessment.AttemptStatus.GRADED
            order by a.submittedAt asc
            """)
    List<QuizAttempt> findGradedByStudent(@Param("studentId") Long studentId);

    @Query("""
            select a from QuizAttempt a
            where a.student.id = :studentId and a.quiz.course.id = :courseId
              and a.status = com.edusmart.assessment.AttemptStatus.GRADED
            order by a.submittedAt asc
            """)
    List<QuizAttempt> findGradedByStudentAndCourse(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
}
