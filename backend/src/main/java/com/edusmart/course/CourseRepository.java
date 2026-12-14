package com.edusmart.course;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {

    String CATALOG_FILTER = """
            from Course c
            where c.status = com.edusmart.course.CourseStatus.PUBLISHED
              and (:categoryId is null or c.category.id = :categoryId)
              and (:difficulty is null or c.difficulty = :difficulty)
              and (:q is null or lower(c.title) like :q or lower(c.summary) like :q)
            """;

    /** Catalog search. The entity graph loads teacher and category in the same query (avoids N+1). */
    @EntityGraph(attributePaths = {"teacher", "category"})
    @Query(value = "select c " + CATALOG_FILTER, countQuery = "select count(c) " + CATALOG_FILTER)
    Page<Course> searchCatalog(@Param("q") String q, @Param("categoryId") Long categoryId,
                               @Param("difficulty") CourseDifficulty difficulty, Pageable pageable);

    /** Catalog search ordered by number of enrollments. */
    @EntityGraph(attributePaths = {"teacher", "category"})
    @Query(value = "select c " + CATALOG_FILTER
            + " order by (select count(e) from Enrollment e where e.course = c) desc, c.publishedAt desc",
            countQuery = "select count(c) " + CATALOG_FILTER)
    Page<Course> searchCatalogByPopularity(@Param("q") String q, @Param("categoryId") Long categoryId,
                                           @Param("difficulty") CourseDifficulty difficulty, Pageable pageable);

    @EntityGraph(attributePaths = {"teacher", "category"})
    Page<Course> findByTeacherId(Long teacherId, Pageable pageable);

    @EntityGraph(attributePaths = {"teacher", "category"})
    @Query("select c from Course c where (:status is null or c.status = :status)")
    Page<Course> findAllByStatus(@Param("status") CourseStatus status, Pageable pageable);

    List<Course> findByTeacherId(Long teacherId);

    List<Course> findByIdInAndStatus(Collection<Long> ids, CourseStatus status);

    long countByStatus(CourseStatus status);

    /** [courseId, lessonCount, totalMinutes] for the given courses. */
    @Query("""
            select m.course.id, count(l), coalesce(sum(l.estimatedMinutes), 0)
            from Lesson l join l.module m
            where m.course.id in :ids group by m.course.id
            """)
    List<Object[]> lessonStats(@Param("ids") Collection<Long> ids);

    @Query("select m.course.id, count(m) from CourseModule m where m.course.id in :ids group by m.course.id")
    List<Object[]> moduleCounts(@Param("ids") Collection<Long> ids);

    @Query("""
            select e.course.id, count(e) from Enrollment e
            where e.course.id in :ids and e.status <> com.edusmart.enrollment.EnrollmentStatus.DROPPED
            group by e.course.id
            """)
    List<Object[]> enrollmentCounts(@Param("ids") Collection<Long> ids);
}
