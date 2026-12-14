package com.edusmart.ai;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface AiQuizGenerationRepository extends JpaRepository<AiQuizGeneration, Long> {
    long countByTeacherIdAndCreatedAtAfter(Long teacherId, Instant after);

    @EntityGraph(attributePaths = {"course", "quiz"})
    List<AiQuizGeneration> findTop20ByTeacherIdOrderByCreatedAtDesc(Long teacherId);
}
