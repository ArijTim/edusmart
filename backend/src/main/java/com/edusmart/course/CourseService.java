package com.edusmart.course;

import com.edusmart.common.Exceptions.*;
import com.edusmart.common.PageRequests;
import com.edusmart.common.PageResponse;
import com.edusmart.course.CourseDtos.*;
import com.edusmart.enrollment.EnrollmentRepository;
import com.edusmart.lesson.LearningObjectiveRepository;
import com.edusmart.lesson.LessonRepository;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import com.edusmart.storage.FileStorageService;
import com.edusmart.user.User;
import com.edusmart.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CourseService {
    /** Whitelisted sort keys: clients cannot sort on arbitrary columns. */
    private static final Map<String, Sort> CATALOG_SORTS = Map.of(
            "newest", Sort.by("publishedAt").descending(),
            "title", Sort.by("title").ascending());

    private final CourseRepository courses;
    private final CourseCategoryRepository categories;
    private final UserRepository users;
    private final LessonRepository lessons;
    private final LearningObjectiveRepository objectives;
    private final EnrollmentRepository enrollments;
    private final CourseMapper mapper;
    private final OwnershipGuard guard;
    private final FileStorageService storage;

    // ------------------------------------------------------------------ public catalog

    @Transactional(readOnly = true)
    public PageResponse<CourseCardDto> catalog(String q, Long categoryId, CourseDifficulty difficulty,
                                               String sort, int page, int size) {
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase() + "%";
        Page<Course> result;
        if ("popular".equals(sort)) {
            result = courses.searchCatalogByPopularity(pattern, categoryId, difficulty,
                    PageRequests.of(page, size, Sort.unsorted()));
        } else {
            Pageable pageable = PageRequests.of(page, size, sort, CATALOG_SORTS, CATALOG_SORTS.get("newest"));
            result = courses.searchCatalog(pattern, categoryId, difficulty, pageable);
        }
        return toPage(result);
    }

    /**
     * Public course page. Draft/archived courses are visible only to their owner and admins;
     * archived courses stay visible to students already enrolled.
     */
    @Transactional(readOnly = true)
    public CourseDetailDto detail(Long courseId, AuthUser viewer) {
        Course c = courses.findById(courseId).orElseThrow(() -> new NotFoundException("Course not found"));
        boolean owner = guard.canManage(c, viewer);
        ViewerEnrollmentDto viewerEnrollment = null;
        if (viewer != null && viewer.isStudent()) {
            viewerEnrollment = enrollments.findByStudentIdAndCourseId(viewer.id(), courseId)
                    .map(e -> new ViewerEnrollmentDto(e.getId(), e.getStatus().name(), e.getProgressPercent().doubleValue()))
                    .orElse(null);
        }
        boolean visible = c.getStatus() == CourseStatus.PUBLISHED || owner
                || (c.getStatus() == CourseStatus.ARCHIVED && viewerEnrollment != null);
        if (!visible) {
            throw new NotFoundException("Course not found");
        }
        List<OutlineModuleDto> outline = c.getModules().stream().map(m -> new OutlineModuleDto(m.getId(), m.getTitle(),
                m.getDescription(), m.getPosition(), m.getLessons().stream()
                .map(l -> new OutlineLessonDto(l.getId(), l.getTitle(), l.getEstimatedMinutes(), l.getPosition()))
                .toList())).toList();
        List<ObjectiveRefDto> objs = objectives.findByCourseIdOrderByCodeAsc(courseId).stream()
                .map(o -> new ObjectiveRefDto(o.getId(), o.getCode(), o.getTitle())).toList();
        List<CourseRefDto> prereqs = c.getPrerequisites().stream()
                .map(p -> new CourseRefDto(p.getId(), p.getTitle())).toList();
        return new CourseDetailDto(mapper.toCard(c), c.getDescription(), c.getLanguage(), prereqs, outline, objs,
                viewerEnrollment, owner);
    }

    // ------------------------------------------------------------------ teacher

    @Transactional(readOnly = true)
    public PageResponse<CourseCardDto> mine(AuthUser teacher, int page, int size) {
        return toPage(courses.findByTeacherId(teacher.id(),
                PageRequests.of(page, size, Sort.by("updatedAt").descending())));
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseCardDto> adminList(CourseStatus status, int page, int size) {
        return toPage(courses.findAllByStatus(status, PageRequests.of(page, size, Sort.by("createdAt").descending())));
    }

    @Transactional
    public CourseDetailDto create(CourseRequest req, AuthUser teacher) {
        Course c = new Course();
        User owner = users.findById(teacher.id()).orElseThrow();
        c.setTeacher(owner);
        apply(c, req);
        courses.save(c);
        return detail(c.getId(), teacher);
    }

    @Transactional
    public CourseDetailDto update(Long courseId, CourseRequest req, AuthUser user) {
        Course c = guard.requireOwnedCourse(courseId, user);
        apply(c, req);
        return detail(courseId, user);
    }

    /** Only drafts can be deleted: a published course may hold student data. */
    @Transactional
    public void delete(Long courseId, AuthUser user) {
        Course c = guard.requireOwnedCourse(courseId, user);
        if (c.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("Only draft courses can be deleted; archive a published course instead");
        }
        String thumbnail = c.getThumbnailPath();
        courses.delete(c);
        storage.delete(FileStorageService.Kind.THUMBNAIL, thumbnail);
    }

    @Transactional
    public CourseDetailDto publish(Long courseId, AuthUser user) {
        Course c = guard.requireOwnedCourse(courseId, user);
        if (lessons.countByCourseId(courseId) == 0) {
            throw new BadRequestException("A course needs at least one lesson before publication");
        }
        c.setStatus(CourseStatus.PUBLISHED);
        if (c.getPublishedAt() == null) {
            c.setPublishedAt(Instant.now());
        }
        return detail(courseId, user);
    }

    @Transactional
    public CourseDetailDto archive(Long courseId, AuthUser user) {
        Course c = guard.requireOwnedCourse(courseId, user);
        if (c.getStatus() != CourseStatus.PUBLISHED) {
            throw new ConflictException("Only published courses can be archived");
        }
        c.setStatus(CourseStatus.ARCHIVED);
        return detail(courseId, user);
    }

    @Transactional
    public CourseDetailDto uploadThumbnail(Long courseId, MultipartFile file, AuthUser user) {
        Course c = guard.requireOwnedCourse(courseId, user);
        FileStorageService.StoredFile stored = storage.store(file, FileStorageService.Kind.THUMBNAIL);
        String previous = c.getThumbnailPath();
        c.setThumbnailPath(stored.name());
        storage.delete(FileStorageService.Kind.THUMBNAIL, previous);
        return detail(courseId, user);
    }

    private void apply(Course c, CourseRequest req) {
        c.setTitle(req.title().trim());
        c.setSummary(req.summary().trim());
        c.setDescription(req.description());
        c.setDifficulty(req.difficulty());
        c.setLanguage(req.language() == null || req.language().isBlank() ? "en" : req.language().trim());
        c.setCategory(req.categoryId() == null ? null : categories.findById(req.categoryId())
                .orElseThrow(() -> new BadRequestException("Unknown category")));
        Set<Long> prereqIds = new LinkedHashSet<>(req.prerequisiteIds() == null ? List.of() : req.prerequisiteIds());
        if (c.getId() != null && prereqIds.contains(c.getId())) {
            throw new BadRequestException("A course cannot be its own prerequisite");
        }
        List<Course> prereqs = prereqIds.isEmpty() ? List.of()
                : courses.findByIdInAndStatus(prereqIds, CourseStatus.PUBLISHED);
        if (prereqs.size() != prereqIds.size()) {
            throw new BadRequestException("Prerequisites must be existing published courses");
        }
        c.getPrerequisites().clear();
        c.getPrerequisites().addAll(prereqs);
    }

    private PageResponse<CourseCardDto> toPage(Page<Course> page) {
        List<CourseCardDto> cards = mapper.toCards(page.getContent());
        return new PageResponse<>(cards, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
