package com.edusmart.ai;

import com.edusmart.ai.AiDtos.*;
import com.edusmart.assessment.AssessmentDtos.EditorQuestionDto;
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
public class AiController {
    private final AiQuizService quizService;
    private final PerformanceExplanationService explanationService;

    @PostMapping("/teacher/ai/quiz-generations")
    @ResponseStatus(HttpStatus.CREATED)
    public GenerationResultDto generate(@Valid @RequestBody GenerateQuizRequest req, @AuthenticationPrincipal AuthUser user) {
        return quizService.generate(req, user);
    }

    @GetMapping("/teacher/ai/quiz-generations")
    public List<GenerationDto> history(@AuthenticationPrincipal AuthUser user) {
        return quizService.history(user);
    }

    @PostMapping("/teacher/questions/{id}/regenerate")
    public EditorQuestionDto regenerate(@PathVariable Long id, @RequestBody(required = false) RegenerateQuestionRequest req,
                                        @AuthenticationPrincipal AuthUser user) {
        return quizService.regenerateQuestion(id, req, user);
    }

    @GetMapping("/me/ai/performance-explanation")
    @PreAuthorize("hasRole('STUDENT')")
    public PerformanceExplanationDto explain(@RequestParam Long courseId, @AuthenticationPrincipal AuthUser user) {
        return explanationService.explain(user.id(), courseId);
    }
}
