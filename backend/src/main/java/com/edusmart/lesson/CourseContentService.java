package com.edusmart.lesson;

import com.edusmart.course.Course;
import com.edusmart.lesson.ContentDtos.CourseContentDto;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The complete course structure for the teacher's editor. */
@Service
@RequiredArgsConstructor
public class CourseContentService {
    private final OwnershipGuard guard;
    private final ContentMapper mapper;
    private final ObjectiveService objectiveService;
    private final LearningObjectiveRepository objectives;

    @Transactional(readOnly = true)
    public CourseContentDto editorView(Long courseId, AuthUser user) {
        Course c = guard.requireOwnedCourse(courseId, user);
        return new CourseContentDto(c.getId(), c.getTitle(), c.getStatus().name(),
                c.getModules().stream().map(mapper::toEditor).toList(),
                objectives.findByCourseIdOrderByCodeAsc(courseId).stream().map(objectiveService::toDto).toList());
    }
}
