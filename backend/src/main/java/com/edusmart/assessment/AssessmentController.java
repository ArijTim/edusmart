package com.edusmart.assessment;

import com.edusmart.assessment.AssessmentDtos.*;
import com.edusmart.common.PageResponse;
import com.edusmart.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AssessmentController {
    private final QuizService quizService;
    private final AttemptService attemptService;
    private final GradingReviewService reviewService;

    // ================================================================== teacher (/api/teacher/**)

    @GetMapping("/teacher/courses/{courseId}/quizzes")
    public List<QuizSummaryDto> courseQuizzes(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return quizService.listForCourse(courseId, user);
    }

    @PostMapping("/teacher/courses/{courseId}/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizEditorDto create(@PathVariable Long courseId, @Valid @RequestBody QuizRequest req,
                                @AuthenticationPrincipal AuthUser user) {
        return quizService.create(courseId, req, user);
    }

    @GetMapping("/teacher/quizzes/{id}")
    public QuizEditorDto get(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return quizService.get(id, user);
    }

    @PutMapping("/teacher/quizzes/{id}")
    public QuizEditorDto update(@PathVariable Long id, @Valid @RequestBody QuizRequest req,
                                @AuthenticationPrincipal AuthUser user) {
        return quizService.update(id, req, user);
    }

    @DeleteMapping("/teacher/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        quizService.delete(id, user);
    }

    @PostMapping("/teacher/quizzes/{id}/publish")
    public QuizEditorDto publish(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return quizService.publish(id, user);
    }

    @PostMapping("/teacher/quizzes/{id}/archive")
    public QuizEditorDto archive(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return quizService.archive(id, user);
    }

    @PostMapping("/teacher/quizzes/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public EditorQuestionDto addQuestion(@PathVariable Long id, @Valid @RequestBody QuestionRequest req,
                                         @AuthenticationPrincipal AuthUser user) {
        return quizService.addQuestion(id, req, user);
    }

    @PutMapping("/teacher/questions/{id}")
    public EditorQuestionDto updateQuestion(@PathVariable Long id, @Valid @RequestBody QuestionRequest req,
                                            @AuthenticationPrincipal AuthUser user) {
        return quizService.updateQuestion(id, req, user);
    }

    @DeleteMapping("/teacher/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuestion(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        quizService.deleteQuestion(id, user);
    }

    @GetMapping("/teacher/quizzes/{id}/attempts")
    public List<AttemptListItemDto> quizAttempts(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return attemptService.quizAttempts(id, user);
    }

    @GetMapping("/teacher/attempts/{id}")
    public AttemptResultDto teacherAttempt(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return attemptService.resultForTeacher(id, user);
    }

    @GetMapping("/teacher/grading/pending")
    public List<PendingAnswerDto> pending(@AuthenticationPrincipal AuthUser user) {
        return reviewService.pending(user);
    }

    @PostMapping("/teacher/grading/answers/{answerId}")
    public AttemptResultDto grade(@PathVariable Long answerId, @Valid @RequestBody ManualGradeRequest req,
                                  @AuthenticationPrincipal AuthUser user) {
        return reviewService.grade(answerId, req, user);
    }

    // ================================================================== students

    @GetMapping("/courses/{courseId}/quizzes")
    @PreAuthorize("hasRole('STUDENT')")
    public List<StudentQuizDto> studentCourseQuizzes(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return attemptService.courseQuizzes(courseId, user);
    }

    @GetMapping("/quizzes/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentQuizDto studentQuiz(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return attemptService.quizForStudent(id, user);
    }

    @PostMapping("/quizzes/{id}/attempts")
    @PreAuthorize("hasRole('STUDENT')")
    public AttemptStartDto start(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return attemptService.start(id, user);
    }

    @PostMapping("/attempts/{id}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public AttemptResultDto submit(@PathVariable Long id, @Valid @RequestBody SubmitAttemptRequest req,
                                   @AuthenticationPrincipal AuthUser user) {
        return attemptService.submit(id, req, user);
    }

    @GetMapping("/attempts/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public AttemptResultDto result(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return attemptService.result(id, user);
    }

    @GetMapping("/me/attempts")
    @PreAuthorize("hasRole('STUDENT')")
    public PageResponse<AttemptListItemDto> myAttempts(@AuthenticationPrincipal AuthUser user,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return attemptService.mine(user, page, size);
    }
}
