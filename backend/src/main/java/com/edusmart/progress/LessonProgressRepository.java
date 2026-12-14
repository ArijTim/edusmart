package com.edusmart.progress;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {
    Optional<LessonProgress> findByStudentIdAndLessonId(Long studentId, Long lessonId);

    @Query("select p from LessonProgress p where p.student.id = :studentId and p.lesson.module.course.id = :courseId")
    List<LessonProgress> findByStudentAndCourse(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Query("""
            select count(p) from LessonProgress p
            where p.student.id = :studentId and p.lesson.module.course.id = :courseId and p.completed = true
            """)
    long countCompleted(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Query("select coalesce(sum(p.timeSpentSeconds), 0) from LessonProgress p where p.student.id = :studentId")
    long sumTimeSpent(@Param("studentId") Long studentId);

    @Query("select count(p) from LessonProgress p where p.student.id = :studentId and p.completed = true")
    long countCompletedByStudent(@Param("studentId") Long studentId);
}
