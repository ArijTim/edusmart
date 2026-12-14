package com.edusmart.course;

import com.edusmart.common.PageResponse;
import com.edusmart.course.CourseDtos.*;
import com.edusmart.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;
    private final CategoryService categoryService;

    // ----- Public catalog -----

    @GetMapping("/courses")
    public PageResponse<CourseCardDto> catalog(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) Long categoryId,
                                               @RequestParam(required = false) CourseDifficulty difficulty,
                                               @RequestParam(defaultValue = "newest") String sort,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "12") int size) {
        return courseService.catalog(q, categoryId, difficulty, sort, page, size);
    }

    @GetMapping("/courses/{id}")
    public CourseDetailDto detail(@PathVariable Long id, @AuthenticationPrincipal AuthUser viewer) {
        return courseService.detail(id, viewer);
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categoryService.all();
    }

    // ----- Teacher (URL space restricted to TEACHER/ADMIN; ownership checked in the service) -----

    @GetMapping("/teacher/courses")
    public PageResponse<CourseCardDto> mine(@AuthenticationPrincipal AuthUser user,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "50") int size) {
        return courseService.mine(user, page, size);
    }

    @PostMapping("/teacher/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDetailDto create(@Valid @RequestBody CourseRequest req, @AuthenticationPrincipal AuthUser user) {
        return courseService.create(req, user);
    }

    @PutMapping("/teacher/courses/{id}")
    public CourseDetailDto update(@PathVariable Long id, @Valid @RequestBody CourseRequest req,
                                  @AuthenticationPrincipal AuthUser user) {
        return courseService.update(id, req, user);
    }

    @DeleteMapping("/teacher/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        courseService.delete(id, user);
    }

    @PostMapping("/teacher/courses/{id}/publish")
    public CourseDetailDto publish(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.publish(id, user);
    }

    @PostMapping("/teacher/courses/{id}/archive")
    public CourseDetailDto archive(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.archive(id, user);
    }

    @PostMapping(value = "/teacher/courses/{id}/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CourseDetailDto thumbnail(@PathVariable Long id, @RequestPart("file") MultipartFile file,
                                     @AuthenticationPrincipal AuthUser user) {
        return courseService.uploadThumbnail(id, file, user);
    }

    // ----- Administration -----

    @GetMapping("/admin/courses")
    public PageResponse<CourseCardDto> adminList(@RequestParam(required = false) CourseStatus status,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return courseService.adminList(status, page, size);
    }

    @PostMapping("/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto createCategory(@Valid @RequestBody CategoryRequest req) {
        return categoryService.create(req);
    }

    @PutMapping("/admin/categories/{id}")
    public CategoryDto updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return categoryService.update(id, req);
    }

    @DeleteMapping("/admin/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
    }
}
