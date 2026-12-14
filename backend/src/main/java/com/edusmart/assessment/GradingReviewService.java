package com.edusmart.assessment;

import com.edusmart.assessment.AssessmentDtos.*;
import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.ConflictException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.recommendation.RecommendationService;
import com.edusmart.recommendation.SkillService;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import com.edusmart.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Manual grading of short answers that did not match an accepted answer. */
@Service
@RequiredArgsConstructor
public class GradingReviewService {
    private final StudentAnswerRepository answers;
    private final AttemptService attemptService;
    private final SkillService skills;
    private final RecommendationService recommendations;
    private final OwnershipGuard guard;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<PendingAnswerDto> pending(AuthUser user) {
        return answers.findPending(user.isAdmin() ? null : user.id()).stream().map(sa -> {
            QuizAttempt a = sa.getAttempt();
            Question q = sa.getQuestion();
            return new PendingAnswerDto(sa.getId(), a.getId(), a.getQuiz().getId(), a.getQuiz().getTitle(),
                    a.getQuiz().getCourse().getId(), a.getStudent().getFullName(), q.getStatement(), q.getPoints(),
                    sa.getTextAnswer(), q.getOptions().stream().map(AnswerOption::getText).toList(), a.getSubmittedAt());
        }).toList();
    }

    @Transactional
    public AttemptResultDto grade(Long answerId, ManualGradeRequest req, AuthUser user) {
        StudentAnswer sa = answers.findById(answerId).orElseThrow(() -> new NotFoundException("Answer not found"));
        QuizAttempt a = sa.getAttempt();
        guard.requireOwner(a.getQuiz().getCourse(), user);
        if (sa.getGradingStatus() != GradingStatus.PENDING_REVIEW) {
            throw new ConflictException("This answer has already been graded");
        }
        if (req.awardedPoints().compareTo(sa.getQuestion().getPoints()) > 0) {
            throw new BadRequestException("At most " + sa.getQuestion().getPoints() + " points can be awarded");
        }
        sa.setAwardedPoints(req.awardedPoints());
        sa.setCorrect(req.awardedPoints().compareTo(sa.getQuestion().getPoints()) == 0);
        sa.setFeedback(req.feedback());
        sa.setGradingStatus(GradingStatus.MANUALLY_GRADED);
        sa.setGradedBy(users.getReferenceById(user.id()));
        sa.setGradedAt(Instant.now());

        // The manually graded answer is new evidence (counted once, now).
        var assessed = skills.applyEvidence(a.getStudent().getId(), AttemptService.evidence(List.of(sa)));
        attemptService.recomputeTotals(a);
        if (a.getStatus() == AttemptStatus.GRADED) {
            attemptService.notifyOutcome(a);
        }
        recommendations.regenerate(a.getStudent().getId(), a.getQuiz().getCourse().getId(), assessed);
        return attemptService.toResult(a, true);
    }
}
