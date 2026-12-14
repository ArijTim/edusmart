package com.edusmart.lesson;

import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.course.Course;
import com.edusmart.enrollment.Enrollment;
import com.edusmart.enrollment.EnrollmentService;
import com.edusmart.lesson.ContentDtos.*;
import com.edusmart.module.CourseModule;
import com.edusmart.module.CourseModuleRepository;
import com.edusmart.progress.LessonProgress;
import com.edusmart.progress.LessonProgressRepository;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import com.edusmart.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class LessonService {
    private final LessonRepository lessons;
    private final CourseModuleRepository modules;
    private final LearningObjectiveRepository objectives;
    private final LearningResourceRepository resources;
    private final LessonProgressRepository progress;
    private final EnrollmentService enrollmentService;
    private final OwnershipGuard guard;
    private final ContentMapper mapper;
    private final FileStorageService storage;

    // ------------------------------------------------------------------ teacher

    @Transactional
    public EditorLessonDto create(Long moduleId, LessonRequest req, AuthUser user) {
        CourseModule module = modules.findById(moduleId).orElseThrow(() -> new NotFoundException("Module not found"));
        guard.requireOwner(module.getCourse(), user);
        Lesson l = new Lesson();
        l.setModule(module);
        l.setPosition(lessons.maxPosition(moduleId) + 1);
        apply(l, req, module.getCourse());
        return mapper.toEditor(lessons.save(l));
    }

    @Transactional
    public EditorLessonDto update(Long lessonId, LessonRequest req, AuthUser user) {
        Lesson l = requireOwned(lessonId, user);
        apply(l, req, l.getModule().getCourse());
        return mapper.toEditor(l);
    }

    @Transactional
    public void delete(Long lessonId, AuthUser user) {
        Lesson l = requireOwned(lessonId, user);
        l.getResources().stream().filter(r -> r.getType() == ResourceType.PDF)
                .forEach(r -> storage.delete(FileStorageService.Kind.PDF, r.getFilePath()));
        l.getModule().getLessons().remove(l);
    }

    @Transactional
    public void reorder(Long moduleId, List<Long> orderedIds, AuthUser user) {
        CourseModule module = modules.findById(moduleId).orElseThrow(() -> new NotFoundException("Module not found"));
        guard.requireOwner(module.getCourse(), user);
        Map<Long, Lesson> byId = new HashMap<>();
        lessons.findByModuleIdOrderByPositionAscIdAsc(moduleId).forEach(l -> byId.put(l.getId(), l));
        if (!new HashSet<>(orderedIds).equals(byId.keySet()) || orderedIds.size() != byId.size()) {
            throw new BadRequestException("The ordered list must contain every lesson of the module exactly once");
        }
        for (int i = 0; i < orderedIds.size(); i++) {
            byId.get(orderedIds.get(i)).setPosition(i);
        }
    }

    @Transactional
    public ResourceDto addLink(Long lessonId, LinkResourceRequest req, AuthUser user) {
        if (req.type() == ResourceType.PDF) {
            throw new BadRequestException("Upload PDF resources as files");
        }
        Lesson l = requireOwned(lessonId, user);
        LearningResource r = new LearningResource();
        r.setLesson(l);
        r.setType(req.type());
        r.setTitle(req.title().trim());
        r.setUrl(req.url().trim());
        return ResourceDto.from(resources.save(r));
    }

    @Transactional
    public ResourceDto addPdf(Long lessonId, String title, MultipartFile file, AuthUser user) {
        if (title == null || title.isBlank() || title.length() > 200) {
            throw new BadRequestException("A title of at most 200 characters is required");
        }
        Lesson l = requireOwned(lessonId, user);
        FileStorageService.StoredFile stored = storage.store(file, FileStorageService.Kind.PDF);
        LearningResource r = new LearningResource();
        r.setLesson(l);
        r.setType(ResourceType.PDF);
        r.setTitle(title.trim());
        r.setFilePath(stored.name());
        r.setFileSize(stored.size());
        return ResourceDto.from(resources.save(r));
    }

    @Transactional
    public void deleteResource(Long resourceId, AuthUser user) {
        LearningResource r = resources.findById(resourceId).orElseThrow(() -> new NotFoundException("Resource not found"));
        guard.requireOwner(r.getLesson().getModule().getCourse(), user);
        r.getLesson().getResources().remove(r);
        if (r.getType() == ResourceType.PDF) {
            storage.delete(FileStorageService.Kind.PDF, r.getFilePath());
        }
    }

    // ------------------------------------------------------------------ learners

    /** A lesson for anyone allowed to see the course content (owner, admin, enrolled student). */
    @Transactional
    public LessonViewDto view(Long lessonId, AuthUser user) {
        Lesson l = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson not found"));
        Course course = l.getModule().getCourse();
        Optional<Enrollment> enrollment = enrollmentService.requireContentAccess(user, course);
        boolean completed = false;
        int seconds = 0;
        if (enrollment.isPresent()) {
            LessonProgress p = progress.findByStudentIdAndLessonId(user.id(), lessonId)
                    .orElseGet(() -> progress.save(LessonProgress.start(enrollment.get().getStudent(), l)));
            p.setLastViewedAt(Instant.now());
            enrollment.get().touch();
            completed = p.isCompleted();
            seconds = p.getTimeSpentSeconds();
        }
        List<Lesson> ordered = lessons.findByCourseOrdered(course.getId());
        int idx = ordered.indexOf(l);
        Long prev = idx > 0 ? ordered.get(idx - 1).getId() : null;
        Long next = idx >= 0 && idx < ordered.size() - 1 ? ordered.get(idx + 1).getId() : null;
        return new LessonViewDto(l.getId(), l.getTitle(), l.getContent(), l.getVideoUrl(), l.getEstimatedMinutes(),
                course.getId(), course.getTitle(), l.getModule().getId(), l.getModule().getTitle(),
                l.getObjectives().stream().sorted(Comparator.comparing(LearningObjective::getCode))
                        .map(ObjectiveRef::from).toList(),
                l.getResources().stream().map(ResourceDto::from).toList(), completed, seconds, prev, next);
    }

    public record Download(Resource file, String filename) {}

    @Transactional(readOnly = true)
    public Download download(Long resourceId, AuthUser user) {
        LearningResource r = resources.findById(resourceId)
                .filter(x -> x.getType() == ResourceType.PDF)
                .orElseThrow(() -> new NotFoundException("Resource not found"));
        enrollmentService.requireContentAccess(user, r.getLesson().getModule().getCourse());
        String safeName = r.getTitle().replaceAll("[^A-Za-z0-9 ._-]", "_") + ".pdf";
        return new Download(storage.load(FileStorageService.Kind.PDF, r.getFilePath()), safeName);
    }

    // ------------------------------------------------------------------ helpers

    private Lesson requireOwned(Long lessonId, AuthUser user) {
        Lesson l = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson not found"));
        guard.requireOwner(l.getModule().getCourse(), user);
        return l;
    }

    private void apply(Lesson l, LessonRequest req, Course course) {
        l.setTitle(req.title().trim());
        l.setContent(req.content());
        l.setVideoUrl(req.videoUrl() == null || req.videoUrl().isBlank() ? null : req.videoUrl().trim());
        l.setEstimatedMinutes(req.estimatedMinutes() == null ? 10 : req.estimatedMinutes());
        Set<Long> ids = new HashSet<>(req.objectiveIds() == null ? List.of() : req.objectiveIds());
        List<LearningObjective> found = ids.isEmpty() ? List.of() : objectives.findByIdInAndCourseId(ids, course.getId());
        if (found.size() != ids.size()) {
            throw new BadRequestException("Learning objectives must belong to the same course");
        }
        l.getObjectives().clear();
        l.getObjectives().addAll(found);
    }
}
