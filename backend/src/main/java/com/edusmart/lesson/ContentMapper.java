package com.edusmart.lesson;

import com.edusmart.lesson.ContentDtos.*;
import com.edusmart.module.CourseModule;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
public class ContentMapper {
    public EditorLessonDto toEditor(Lesson l) {
        return new EditorLessonDto(l.getId(), l.getModule().getId(), l.getTitle(), l.getContent(), l.getVideoUrl(),
                l.getEstimatedMinutes(), l.getPosition(),
                l.getObjectives().stream().sorted(Comparator.comparing(LearningObjective::getCode))
                        .map(ObjectiveRef::from).toList(),
                l.getResources().stream().map(ResourceDto::from).toList());
    }

    public EditorModuleDto toEditor(CourseModule m) {
        return new EditorModuleDto(m.getId(), m.getTitle(), m.getDescription(), m.getPosition(),
                m.getLessons().stream().map(this::toEditor).toList());
    }
}
