package com.edusmart.security;

import com.edusmart.common.Exceptions.ForbiddenException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.course.Course;
import com.edusmart.course.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resource-level authorization for teacher resources: roles say "a teacher may edit courses",
 * this guard says "…only their own". Administrators are treated as owners of every course.
 */
@Component
@RequiredArgsConstructor
public class OwnershipGuard {
    private final CourseRepository courses;

    public Course requireOwnedCourse(Long courseId, AuthUser user) {
        Course course = courses.findById(courseId).orElseThrow(() -> new NotFoundException("Course not found"));
        requireOwner(course, user);
        return course;
    }

    public void requireOwner(Course course, AuthUser user) {
        if (!user.isAdmin() && !course.isOwnedBy(user.id())) {
            throw new ForbiddenException("You are not the owner of this course");
        }
    }

    public boolean canManage(Course course, AuthUser user) {
        return user != null && (user.isAdmin() || course.isOwnedBy(user.id()));
    }
}
