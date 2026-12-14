package com.edusmart.module;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
    List<CourseModule> findByCourseIdOrderByPositionAscIdAsc(Long courseId);

    @Query("select coalesce(max(m.position), -1) from CourseModule m where m.course.id = :courseId")
    int maxPosition(@Param("courseId") Long courseId);
}
