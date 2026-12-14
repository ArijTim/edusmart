package com.edusmart.progress;

import com.edusmart.progress.ProgressService.CourseProgressDto;
import com.edusmart.security.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class ProgressController {
    private final ProgressService service;

    public record TimeRequest(@Min(0) @Max(3600) int seconds) {}

    @PostMapping("/lessons/{lessonId}/complete")
    public CourseProgressDto complete(@PathVariable Long lessonId, @AuthenticationPrincipal AuthUser user) {
        return service.completeLesson(lessonId, user.id());
    }

    @PostMapping("/lessons/{lessonId}/time")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void time(@PathVariable Long lessonId, @Valid @RequestBody TimeRequest req,
                     @AuthenticationPrincipal AuthUser user) {
        service.addTime(lessonId, user.id(), req.seconds());
    }

    @GetMapping("/me/courses/{courseId}/progress")
    public CourseProgressDto progress(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return service.courseProgress(courseId, user.id());
    }
}
