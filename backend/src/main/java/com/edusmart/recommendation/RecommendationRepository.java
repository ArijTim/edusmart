package com.edusmart.recommendation;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {

    @EntityGraph(attributePaths = {"course", "objective", "lesson", "quiz"})
    List<Recommendation> findByStudentIdAndCourseIdAndStatusOrderByRankAsc(Long studentId, Long courseId,
                                                                          RecommendationStatus status);

    @EntityGraph(attributePaths = {"course", "objective", "lesson", "quiz"})
    List<Recommendation> findByStudentIdAndStatusOrderByScoreDesc(Long studentId, RecommendationStatus status);

    List<Recommendation> findByStudentIdAndCourseIdAndStatus(Long studentId, Long courseId, RecommendationStatus s);

    Optional<Recommendation> findByIdAndStudentId(Long id, Long studentId);

    @Modifying
    @Query("""
            update Recommendation r set r.status = com.edusmart.recommendation.RecommendationStatus.COMPLETED,
                   r.updatedAt = CURRENT_TIMESTAMP
            where r.student.id = :studentId and r.lesson.id = :lessonId and r.type in :types
              and r.status = com.edusmart.recommendation.RecommendationStatus.PENDING
            """)
    int completeForLesson(@Param("studentId") Long studentId, @Param("lessonId") Long lessonId,
                          @Param("types") Collection<RecommendationType> types);

    long countByStatus(RecommendationStatus status);
}
