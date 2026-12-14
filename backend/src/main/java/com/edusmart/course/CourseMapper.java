package com.edusmart.course;

import com.edusmart.course.CourseDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

/** Entity → DTO conversion for courses. Statistics are loaded in 3 grouped queries per page (no N+1). */
@Component
@RequiredArgsConstructor
public class CourseMapper {
    private final CourseRepository courses;

    public static String thumbnailUrl(Course c) {
        return c.getThumbnailPath() == null ? null : "/api/files/thumbnails/" + c.getThumbnailPath();
    }

    public List<CourseCardDto> toCards(List<Course> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = list.stream().map(Course::getId).toList();
        Map<Long, long[]> lessonStats = new HashMap<>();
        for (Object[] row : courses.lessonStats(ids)) {
            lessonStats.put((Long) row[0], new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }
        Map<Long, Long> modules = toMap(courses.moduleCounts(ids));
        Map<Long, Long> enrollments = toMap(courses.enrollmentCounts(ids));
        return list.stream().map(c -> {
            long[] ls = lessonStats.getOrDefault(c.getId(), new long[]{0, 0});
            return new CourseCardDto(c.getId(), c.getTitle(), c.getSummary(), c.getDifficulty(), c.getStatus(),
                    CategoryDto.from(c.getCategory()), c.getTeacher().getId(), c.getTeacher().getFullName(),
                    thumbnailUrl(c), modules.getOrDefault(c.getId(), 0L), ls[0], ls[1],
                    enrollments.getOrDefault(c.getId(), 0L), c.getPublishedAt(), c.getUpdatedAt());
        }).toList();
    }

    public CourseCardDto toCard(Course c) {
        return toCards(List.of(c)).get(0);
    }

    private static Map<Long, Long> toMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }
}
