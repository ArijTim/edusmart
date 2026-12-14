package com.edusmart.assessment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    long countByLearningObjectiveId(Long objectiveId);

    @Query("select coalesce(max(q.position), -1) from Question q where q.quiz.id = :quizId")
    int maxPosition(@Param("quizId") Long quizId);

    /** Published quizzes of a course that assess the objective (used by the recommendation engine). */
    @Query("""
            select distinct q.quiz.id from Question q
            where q.learningObjective.id = :objectiveId and q.quiz.status = com.edusmart.assessment.QuizStatus.PUBLISHED
            """)
    List<Long> publishedQuizIdsForObjective(@Param("objectiveId") Long objectiveId);
}
