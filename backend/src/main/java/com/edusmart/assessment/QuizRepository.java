package com.edusmart.assessment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByCourseIdOrderByCreatedAtAsc(Long courseId);

    List<Quiz> findByCourseIdAndStatusOrderByCreatedAtAsc(Long courseId, QuizStatus status);

    List<Quiz> findByCourseIdAndStatusAndDifficulty(Long courseId, QuizStatus status, Difficulty difficulty);

    Optional<Quiz> findByIdAndStatus(Long id, QuizStatus status);
}
