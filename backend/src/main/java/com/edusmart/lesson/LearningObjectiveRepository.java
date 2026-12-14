package com.edusmart.lesson;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LearningObjectiveRepository extends JpaRepository<LearningObjective, Long> {
    List<LearningObjective> findByCourseIdOrderByCodeAsc(Long courseId);

    Optional<LearningObjective> findByCourseIdAndCodeIgnoreCase(Long courseId, String code);

    boolean existsByCourseIdAndCodeIgnoreCase(Long courseId, String code);

    List<LearningObjective> findByIdInAndCourseId(Collection<Long> ids, Long courseId);
}
