package com.edusmart.recommendation;

import com.edusmart.recommendation.RecommendationService.LearningPathDto;
import com.edusmart.recommendation.RecommendationService.RecommendationDto;
import com.edusmart.security.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class RecommendationController {
    private final RecommendationService service;

    public record StatusRequest(@NotNull RecommendationStatus status) {}

    @GetMapping("/learning-paths")
    public List<LearningPathDto> paths(@AuthenticationPrincipal AuthUser user) {
        return service.myPaths(user.id());
    }

    @GetMapping("/courses/{courseId}/learning-path")
    public LearningPathDto path(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return service.pathForCourse(user.id(), courseId, false);
    }

    @PostMapping("/courses/{courseId}/learning-path/refresh")
    public LearningPathDto refresh(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return service.pathForCourse(user.id(), courseId, true);
    }

    @GetMapping("/recommendations")
    public List<RecommendationDto> pending(@AuthenticationPrincipal AuthUser user,
                                           @RequestParam(defaultValue = "10") int limit) {
        return service.pending(user.id(), limit);
    }

    @PatchMapping("/recommendations/{id}")
    public RecommendationDto update(@PathVariable Long id, @Valid @RequestBody StatusRequest req,
                                    @AuthenticationPrincipal AuthUser user) {
        return service.updateStatus(id, user.id(), req.status());
    }
}
