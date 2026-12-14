package com.edusmart.lesson;

import com.edusmart.course.CourseDtos.ReorderRequest;
import com.edusmart.lesson.ContentDtos.*;
import com.edusmart.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LessonController {
    private final LessonService lessons;
    private final ObjectiveService objectives;
    private final CourseContentService content;

    // ----- Teacher editor -----

    @GetMapping("/teacher/courses/{courseId}/content")
    public CourseContentDto editorView(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return content.editorView(courseId, user);
    }

    @PostMapping("/teacher/modules/{moduleId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public EditorLessonDto create(@PathVariable Long moduleId, @Valid @RequestBody LessonRequest req,
                                  @AuthenticationPrincipal AuthUser user) {
        return lessons.create(moduleId, req, user);
    }

    @PutMapping("/teacher/lessons/{id}")
    public EditorLessonDto update(@PathVariable Long id, @Valid @RequestBody LessonRequest req,
                                  @AuthenticationPrincipal AuthUser user) {
        return lessons.update(id, req, user);
    }

    @DeleteMapping("/teacher/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        lessons.delete(id, user);
    }

    @PutMapping("/teacher/modules/{moduleId}/lessons/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorder(@PathVariable Long moduleId, @Valid @RequestBody ReorderRequest req,
                        @AuthenticationPrincipal AuthUser user) {
        lessons.reorder(moduleId, req.orderedIds(), user);
    }

    @PostMapping(value = "/teacher/lessons/{id}/resources", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceDto addLink(@PathVariable Long id, @Valid @RequestBody LinkResourceRequest req,
                               @AuthenticationPrincipal AuthUser user) {
        return lessons.addLink(id, req, user);
    }

    @PostMapping(value = "/teacher/lessons/{id}/resources", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceDto addPdf(@PathVariable Long id, @RequestParam("title") String title,
                              @RequestPart("file") MultipartFile file, @AuthenticationPrincipal AuthUser user) {
        return lessons.addPdf(id, title, file, user);
    }

    @DeleteMapping("/teacher/resources/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteResource(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        lessons.deleteResource(id, user);
    }

    @GetMapping("/teacher/courses/{courseId}/objectives")
    public List<ObjectiveDto> objectives(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return objectives.list(courseId, user);
    }

    @PostMapping("/teacher/courses/{courseId}/objectives")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectiveDto createObjective(@PathVariable Long courseId, @Valid @RequestBody ObjectiveRequest req,
                                        @AuthenticationPrincipal AuthUser user) {
        return objectives.create(courseId, req, user);
    }

    @PutMapping("/teacher/objectives/{id}")
    public ObjectiveDto updateObjective(@PathVariable Long id, @Valid @RequestBody ObjectiveRequest req,
                                        @AuthenticationPrincipal AuthUser user) {
        return objectives.update(id, req, user);
    }

    @DeleteMapping("/teacher/objectives/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteObjective(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        objectives.delete(id, user);
    }

    // ----- Learners -----

    @GetMapping("/lessons/{id}")
    public LessonViewDto view(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return lessons.view(id, user);
    }

    @GetMapping("/resources/{id}/download")
    public ResponseEntity<org.springframework.core.io.Resource> download(@PathVariable Long id,
                                                                         @AuthenticationPrincipal AuthUser user) {
        LessonService.Download d = lessons.download(id, user);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(d.filename()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(d.file());
    }
}
