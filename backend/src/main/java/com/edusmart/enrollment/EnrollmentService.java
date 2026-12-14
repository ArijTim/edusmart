package com.edusmart.enrollment;

import com.edusmart.common.Exceptions.*;
import com.edusmart.common.PageRequests;
import com.edusmart.common.PageResponse;
import com.edusmart.course.Course;
import com.edusmart.course.CourseMapper;
import com.edusmart.course.CourseRepository;
import com.edusmart.course.CourseStatus;
import com.edusmart.enrollment.EnrollmentDtos.*;
import com.edusmart.lesson.Lesson;
import com.edusmart.lesson.LessonRepository;
import com.edusmart.notification.NotificationService;
import com.edusmart.notification.NotificationType;
import com.edusmart.progress.LessonProgress;
import com.edusmart.progress.LessonProgressRepository;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import com.edusmart.user.User;
import com.edusmart.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnrollmentService {
    private final EnrollmentRepository enrollments;
    private final CourseRepository courses;
    private final UserRepository users;
    private final LessonRepository lessons;
    private final LessonProgressRepository progress;
    private final NotificationService notifications;
    private final OwnershipGuard guard;

    @Transactional
    public EnrollmentDto enroll(Long courseId, Long studentId) {
        Course course = courses.findById(courseId)
                .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Course not found"));
        Enrollment e = enrollments.findByStudentIdAndCourseId(studentId, courseId).orElse(null);
        if (e != null && e.getStatus() != EnrollmentStatus.DROPPED) {
            throw new ConflictException("You have already enrolled in this course");
        }
        User student = users.findById(studentId).orElseThrow();
        if (e == null) {
            e = new Enrollment();
            e.setStudent(student);
            e.setCourse(course);
        } else {
            e.setStatus(EnrollmentStatus.ACTIVE);   // re-enrolling after dropping keeps the progress history
            e.setEnrolledAt(Instant.now());
        }
        e.touch();
        enrollments.save(e);
        notifications.notify(studentId, NotificationType.ENROLLMENT, "Enrollment confirmed",
                "You are enrolled in " + course.getTitle() + ". Happy learning!", "/learn/courses/" + courseId);
        notifications.notify(course.getTeacher().getId(), NotificationType.TEACHER_ACTIVITY, "New student",
                student.getFullName() + " enrolled in " + course.getTitle() + ".", "/teacher/courses/" + courseId + "/students");
        return toDto(e);
    }

    @Transactional
    public void drop(Long courseId, Long studentId) {
        Enrollment e = enrollments.findByStudentIdAndCourseId(studentId, courseId)
                .filter(x -> x.getStatus() == EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("Active enrollment not found"));
        e.setStatus(EnrollmentStatus.DROPPED);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDto> mine(Long studentId) {
        return enrollments.findByStudentIdAndStatusNotOrderByLastActivityAtDesc(studentId, EnrollmentStatus.DROPPED)
                .stream().map(this::toDto).toList();
    }

    /**
     * Content access rule: admins, the course owner, or a student with an ACTIVE/COMPLETED enrollment.
     * Returns the enrollment for students so callers can update activity.
     */
    @Transactional(readOnly = true)
    public Optional<Enrollment> requireContentAccess(AuthUser user, Course course) {
        if (guard.canManage(course, user)) {
            return Optional.empty();
        }
        if (user.isStudent()) {
            Enrollment e = enrollments.findByStudentIdAndCourseId(user.id(), course.getId())
                    .filter(Enrollment::grantsAccess)
                    .orElseThrow(() -> new ForbiddenException("Enroll in this course to access its content"));
            return Optional.of(e);
        }
        throw new ForbiddenException("You do not have access to this course");
    }

    @Transactional(readOnly = true)
    public Enrollment requireActiveEnrollment(Long studentId, Long courseId) {
        return enrollments.findByStudentIdAndCourseId(studentId, courseId)
                .filter(Enrollment::grantsAccess)
                .orElseThrow(() -> new ForbiddenException("Enroll in this course to access its content"));
    }

    @Transactional(readOnly = true)
    public List<EnrollmentAdminDto> courseStudents(Long courseId, AuthUser user) {
        guard.requireOwnedCourse(courseId, user);
        return enrollments.findByCourseIdAndStatusNot(courseId, EnrollmentStatus.DROPPED).stream()
                .map(EnrollmentAdminDto::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<EnrollmentAdminDto> search(Long courseId, EnrollmentStatus status, int page, int size) {
        return PageResponse.of(enrollments.search(courseId, status,
                PageRequests.of(page, size, Sort.by("enrolledAt").descending())), EnrollmentAdminDto::from);
    }

    EnrollmentDto toDto(Enrollment e) {
        Course c = e.getCourse();
        return new EnrollmentDto(e.getId(), c.getId(), c.getTitle(), c.getSummary(), c.getDifficulty(),
                CourseMapper.thumbnailUrl(c), c.getTeacher().getFullName(), e.getStatus(),
                e.getProgressPercent().setScale(0, java.math.RoundingMode.HALF_UP).max(BigDecimal.ZERO),
                e.getEnrolledAt(), e.getCompletedAt(), e.getLastActivityAt(), nextLesson(e));
    }

    /** First lesson in course order that the student has not completed. */
    private NextLessonDto nextLesson(Enrollment e) {
        Set<Long> done = progress.findByStudentAndCourse(e.getStudent().getId(), e.getCourse().getId()).stream()
                .filter(LessonProgress::isCompleted).map(p -> p.getLesson().getId()).collect(Collectors.toSet());
        return lessons.findByCourseOrdered(e.getCourse().getId()).stream()
                .filter(l -> !done.contains(l.getId()))
                .findFirst().map((Lesson l) -> new NextLessonDto(l.getId(), l.getTitle())).orElse(null);
    }
}
