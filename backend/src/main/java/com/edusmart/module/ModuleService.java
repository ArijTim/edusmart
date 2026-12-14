package com.edusmart.module;

import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.course.Course;
import com.edusmart.lesson.ContentDtos.EditorModuleDto;
import com.edusmart.lesson.ContentDtos.ModuleRequest;
import com.edusmart.lesson.ContentMapper;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ModuleService {
    private final CourseModuleRepository modules;
    private final OwnershipGuard guard;
    private final ContentMapper mapper;

    @Transactional
    public EditorModuleDto create(Long courseId, ModuleRequest req, AuthUser user) {
        Course course = guard.requireOwnedCourse(courseId, user);
        CourseModule m = new CourseModule();
        m.setCourse(course);
        m.setTitle(req.title().trim());
        m.setDescription(req.description());
        m.setPosition(modules.maxPosition(courseId) + 1);   // append at the end
        return mapper.toEditor(modules.save(m));
    }

    @Transactional
    public EditorModuleDto update(Long moduleId, ModuleRequest req, AuthUser user) {
        CourseModule m = requireOwned(moduleId, user);
        m.setTitle(req.title().trim());
        m.setDescription(req.description());
        return mapper.toEditor(m);
    }

    @Transactional
    public void delete(Long moduleId, AuthUser user) {
        CourseModule m = requireOwned(moduleId, user);
        m.getCourse().getModules().remove(m);   // orphanRemoval deletes the module and its lessons
    }

    /** Reorders all modules of a course; the list must contain exactly the course's module ids. */
    @Transactional
    public void reorder(Long courseId, List<Long> orderedIds, AuthUser user) {
        guard.requireOwnedCourse(courseId, user);
        List<CourseModule> list = modules.findByCourseIdOrderByPositionAscIdAsc(courseId);
        Map<Long, CourseModule> byId = new HashMap<>();
        list.forEach(m -> byId.put(m.getId(), m));
        if (!new HashSet<>(orderedIds).equals(byId.keySet()) || orderedIds.size() != byId.size()) {
            throw new BadRequestException("The ordered list must contain every module of the course exactly once");
        }
        for (int i = 0; i < orderedIds.size(); i++) {
            byId.get(orderedIds.get(i)).setPosition(i);
        }
    }

    CourseModule requireOwned(Long moduleId, AuthUser user) {
        CourseModule m = modules.findById(moduleId).orElseThrow(() -> new NotFoundException("Module not found"));
        guard.requireOwner(m.getCourse(), user);
        return m;
    }
}
