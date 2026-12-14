package com.edusmart.lesson;

import com.edusmart.assessment.QuestionRepository;
import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.ConflictException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.course.Course;
import com.edusmart.lesson.ContentDtos.ObjectiveDto;
import com.edusmart.lesson.ContentDtos.ObjectiveRequest;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ObjectiveService {
    private final LearningObjectiveRepository objectives;
    private final QuestionRepository questions;
    private final OwnershipGuard guard;

    @Transactional(readOnly = true)
    public List<ObjectiveDto> list(Long courseId, AuthUser user) {
        guard.requireOwnedCourse(courseId, user);
        return objectives.findByCourseIdOrderByCodeAsc(courseId).stream().map(this::toDto).toList();
    }

    @Transactional
    public ObjectiveDto create(Long courseId, ObjectiveRequest req, AuthUser user) {
        Course course = guard.requireOwnedCourse(courseId, user);
        if (objectives.existsByCourseIdAndCodeIgnoreCase(courseId, req.code().trim())) {
            throw new ConflictException("An objective with code " + req.code() + " already exists in this course");
        }
        LearningObjective o = new LearningObjective();
        o.setCourse(course);
        apply(o, req);
        objectives.save(o);
        setPrerequisites(o, req.prerequisiteIds());
        return toDto(o);
    }

    @Transactional
    public ObjectiveDto update(Long objectiveId, ObjectiveRequest req, AuthUser user) {
        LearningObjective o = requireOwned(objectiveId, user);
        objectives.findByCourseIdAndCodeIgnoreCase(o.getCourse().getId(), req.code().trim())
                .filter(other -> !other.getId().equals(objectiveId))
                .ifPresent(other -> { throw new ConflictException("Code already used by another objective"); });
        apply(o, req);
        setPrerequisites(o, req.prerequisiteIds());
        return toDto(o);
    }

    /** Questions keep existing with no objective (ON DELETE SET NULL); lesson links are removed. */
    @Transactional
    public void delete(Long objectiveId, AuthUser user) {
        LearningObjective o = requireOwned(objectiveId, user);
        o.getLessons().forEach(l -> l.getObjectives().remove(o));
        objectives.delete(o);
    }

    private void apply(LearningObjective o, ObjectiveRequest req) {
        o.setCode(req.code().trim().toUpperCase());
        o.setTitle(req.title().trim());
        o.setDescription(req.description());
    }

    private void setPrerequisites(LearningObjective o, List<Long> ids) {
        Set<Long> wanted = new HashSet<>(ids == null ? List.of() : ids);
        if (wanted.contains(o.getId())) {
            throw new BadRequestException("An objective cannot be its own prerequisite");
        }
        List<LearningObjective> found = wanted.isEmpty() ? List.of()
                : objectives.findByIdInAndCourseId(wanted, o.getCourse().getId());
        if (found.size() != wanted.size()) {
            throw new BadRequestException("Prerequisites must be objectives of the same course");
        }
        for (LearningObjective p : found) {
            if (dependsOn(p, o, new HashSet<>())) {
                throw new BadRequestException("Prerequisite " + p.getCode() + " would create a cycle");
            }
        }
        o.getPrerequisites().clear();
        o.getPrerequisites().addAll(found);
    }

    /** True if {@code from} (transitively) requires {@code target}. */
    private boolean dependsOn(LearningObjective from, LearningObjective target, Set<Long> seen) {
        if (from.getId().equals(target.getId())) return true;
        if (!seen.add(from.getId())) return false;
        for (LearningObjective p : from.getPrerequisites()) {
            if (dependsOn(p, target, seen)) return true;
        }
        return false;
    }

    private LearningObjective requireOwned(Long id, AuthUser user) {
        LearningObjective o = objectives.findById(id).orElseThrow(() -> new NotFoundException("Objective not found"));
        guard.requireOwner(o.getCourse(), user);
        return o;
    }

    ObjectiveDto toDto(LearningObjective o) {
        return new ObjectiveDto(o.getId(), o.getCode(), o.getTitle(), o.getDescription(),
                o.getPrerequisites().stream().map(LearningObjective::getId).sorted().toList(),
                o.getLessons().stream().map(Lesson::getId).sorted().toList(),
                questions.countByLearningObjectiveId(o.getId()));
    }
}
