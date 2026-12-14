package com.edusmart.lesson;

import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

/** DTOs for modules, lessons, resources and learning objectives. */
public final class ContentDtos {
    private ContentDtos() {}

    public record ModuleRequest(@NotBlank @Size(max = 200) String title, @Size(max = 1000) String description) {}

    public record LessonRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 100000) String content,
            @Size(max = 500) @Pattern(regexp = "^$|^https?://.+", message = "must be an http(s) URL") String videoUrl,
            @Min(1) @Max(600) Integer estimatedMinutes,
            @Size(max = 50) List<Long> objectiveIds) {}

    public record LinkResourceRequest(
            @NotNull ResourceType type,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 500) @Pattern(regexp = "^https?://.+", message = "must be an http(s) URL") String url) {}

    public record ObjectiveRequest(
            @NotBlank @Size(max = 20) @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "letters, digits, . _ - only") String code,
            @NotBlank @Size(max = 255) String title,
            @Size(max = 1000) String description,
            @Size(max = 20) List<Long> prerequisiteIds) {}

    public record ResourceDto(Long id, ResourceType type, String title, String url, Long fileSize, Instant createdAt) {
        public static ResourceDto from(LearningResource r) {
            String url = r.getType() == ResourceType.PDF ? "/api/resources/" + r.getId() + "/download" : r.getUrl();
            return new ResourceDto(r.getId(), r.getType(), r.getTitle(), url, r.getFileSize(), r.getCreatedAt());
        }
    }

    public record ObjectiveDto(Long id, String code, String title, String description, List<Long> prerequisiteIds,
                               List<Long> lessonIds, long questionCount) {}

    public record ObjectiveRef(Long id, String code, String title) {
        public static ObjectiveRef from(LearningObjective o) {
            return new ObjectiveRef(o.getId(), o.getCode(), o.getTitle());
        }
    }

    /** Full lesson as seen by its teacher in the editor. */
    public record EditorLessonDto(Long id, Long moduleId, String title, String content, String videoUrl,
                                  int estimatedMinutes, int position, List<ObjectiveRef> objectives,
                                  List<ResourceDto> resources) {}

    public record EditorModuleDto(Long id, String title, String description, int position,
                                  List<EditorLessonDto> lessons) {}

    public record CourseContentDto(Long courseId, String courseTitle, String status,
                                   List<EditorModuleDto> modules, List<ObjectiveDto> objectives) {}

    /** Lesson as delivered to an enrolled student. */
    public record LessonViewDto(Long id, String title, String content, String videoUrl, int estimatedMinutes,
                                Long courseId, String courseTitle, Long moduleId, String moduleTitle,
                                List<ObjectiveRef> objectives, List<ResourceDto> resources,
                                boolean completed, int timeSpentSeconds,
                                Long previousLessonId, Long nextLessonId) {}
}
