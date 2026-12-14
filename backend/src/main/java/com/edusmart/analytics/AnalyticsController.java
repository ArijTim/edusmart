package com.edusmart.analytics;

import com.edusmart.analytics.AnalyticsDtos.*;
import com.edusmart.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService service;

    @GetMapping("/me/analytics")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentDashboardDto student(@AuthenticationPrincipal AuthUser user) {
        return service.student(user.id());
    }

    @GetMapping("/teacher/analytics")
    public TeacherDashboardDto teacher(@AuthenticationPrincipal AuthUser user,
                                       @RequestParam(required = false) Long courseId) {
        return service.teacher(user, courseId);
    }

    @GetMapping("/admin/analytics")
    public AdminDashboardDto admin() {
        return service.admin();
    }
}
