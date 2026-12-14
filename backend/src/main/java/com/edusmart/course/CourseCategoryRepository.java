package com.edusmart.course;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseCategoryRepository extends JpaRepository<CourseCategory, Long> {
    boolean existsBySlug(String slug);
    boolean existsByNameIgnoreCase(String name);
}
