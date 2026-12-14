package com.edusmart.module;

import com.edusmart.course.CourseDtos.ReorderRequest;
import com.edusmart.lesson.ContentDtos.EditorModuleDto;
import com.edusmart.lesson.ContentDtos.ModuleRequest;
import com.edusmart.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class ModuleController {
    private final ModuleService service;

    @PostMapping("/courses/{courseId}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public EditorModuleDto create(@PathVariable Long courseId, @Valid @RequestBody ModuleRequest req,
                                  @AuthenticationPrincipal AuthUser user) {
        return service.create(courseId, req, user);
    }

    @PutMapping("/modules/{id}")
    public EditorModuleDto update(@PathVariable Long id, @Valid @RequestBody ModuleRequest req,
                                  @AuthenticationPrincipal AuthUser user) {
        return service.update(id, req, user);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        service.delete(id, user);
    }

    @PutMapping("/courses/{courseId}/modules/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorder(@PathVariable Long courseId, @Valid @RequestBody ReorderRequest req,
                        @AuthenticationPrincipal AuthUser user) {
        service.reorder(courseId, req.orderedIds(), user);
    }
}
