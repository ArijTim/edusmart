package com.edusmart.recommendation;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {
    Optional<StudentSkill> findByStudentIdAndObjectiveId(Long studentId, Long objectiveId);

    @EntityGraph(attributePaths = {"objective", "objective.course"})
    List<StudentSkill> findByStudentId(Long studentId);

    @EntityGraph(attributePaths = {"objective"})
    @Query("select s from StudentSkill s where s.student.id = :studentId and s.objective.course.id = :courseId")
    List<StudentSkill> findByStudentAndCourse(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
}
