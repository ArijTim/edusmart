package com.edusmart.lesson;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    @Query("select coalesce(max(l.position), -1) from Lesson l where l.module.id = :moduleId")
    int maxPosition(@Param("moduleId") Long moduleId);

    /** All lessons of a course in course order (module position, then lesson position). */
    @Query("""
            select l from Lesson l join fetch l.module m
            where m.course.id = :courseId
            order by m.position, m.id, l.position, l.id
            """)
    List<Lesson> findByCourseOrdered(@Param("courseId") Long courseId);

    @Query("select count(l) from Lesson l where l.module.course.id = :courseId")
    long countByCourseId(@Param("courseId") Long courseId);

    List<Lesson> findByModuleIdOrderByPositionAscIdAsc(Long moduleId);
}
