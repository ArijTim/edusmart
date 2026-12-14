package com.edusmart.enrollment;

import com.edusmart.common.PageResponse;
import com.edusmart.enrollment.EnrollmentDtos.*;
import com.edusmart.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EnrollmentController {
    private final EnrollmentService service;

    @PostMapping("/courses/{courseId}/enroll")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDto enroll(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return service.enroll(courseId, user.id());
    }

    @DeleteMapping("/courses/{courseId}/enroll")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void drop(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        service.drop(courseId, user.id());
    }

    @GetMapping("/me/enrollments")
    @PreAuthorize("hasRole('STUDENT')")
    public List<EnrollmentDto> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user.id());
    }

    @GetMapping("/teacher/courses/{courseId}/students")
    public List<EnrollmentAdminDto> students(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return service.courseStudents(courseId, user);
    }

    @GetMapping("/admin/enrollments")
    public PageResponse<EnrollmentAdminDto> search(@RequestParam(required = false) Long courseId,
                                                   @RequestParam(required = false) EnrollmentStatus status,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return service.search(courseId, status, page, size);
    }
}
