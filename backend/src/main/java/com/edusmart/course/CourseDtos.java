package com.edusmart.course;

import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public final class CourseDtos {
    private CourseDtos() {}

    public record CategoryDto(Long id, String name, String slug, String description) {
        public static CategoryDto from(CourseCategory c) {
            return c == null ? null : new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription());
        }
    }

    public record CategoryRequest(@NotBlank @Size(max = 80) String name, @Size(max = 500) String description) {}

    public record CourseCardDto(Long id, String title, String summary, CourseDifficulty difficulty,
                                CourseStatus status, CategoryDto category, Long teacherId, String teacherName,
                                String thumbnailUrl, long moduleCount, long lessonCount, long totalMinutes,
                                long enrollmentCount, Instant publishedAt, Instant updatedAt) {}

    public record CourseRefDto(Long id, String title) {}

    public record OutlineLessonDto(Long id, String title, int estimatedMinutes, int position) {}

    public record OutlineModuleDto(Long id, String title, String description, int position,
                                   List<OutlineLessonDto> lessons) {}

    public record ObjectiveRefDto(Long id, String code, String title) {}

    public record ViewerEnrollmentDto(Long enrollmentId, String status, double progressPercent) {}

    public record CourseDetailDto(CourseCardDto card, String description, String language,
                                  List<CourseRefDto> prerequisites, List<OutlineModuleDto> modules,
                                  List<ObjectiveRefDto> objectives, ViewerEnrollmentDto viewerEnrollment,
                                  boolean viewerIsOwner) {}

    public record CourseRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 500) String summary,
            @Size(max = 20000) String description,
            Long categoryId,
            @NotNull CourseDifficulty difficulty,
            @Size(max = 10) String language,
            @Size(max = 10) List<Long> prerequisiteIds) {}

    public record ReorderRequest(@NotEmpty List<@NotNull Long> orderedIds) {}
}
