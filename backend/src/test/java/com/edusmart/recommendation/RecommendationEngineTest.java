package com.edusmart.recommendation;

import com.edusmart.recommendation.RecommendationEngine.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationEngineTest {
    private final RecommendationEngine engine = new RecommendationEngine();
    private static final Instant ASSESSED = Instant.parse("2026-12-01T10:00:00Z");

    // Objective 1 (OOP-1, lesson 10) is a prerequisite of objective 2 (OOP-2, lesson 20).
    private static final List<ObjectiveInfo> OBJECTIVES = List.of(
            new ObjectiveInfo(1L, "OOP-1", "Classes", List.of(), List.of(10L)),
            new ObjectiveInfo(2L, "OOP-2", "Inheritance", List.of(1L), List.of(20L)));
    private static final List<LessonInfo> LESSONS = List.of(
            new LessonInfo(10L, "Classes and objects", 1, true),
            new LessonInfo(20L, "Inheritance", 2, false),
            new LessonInfo(30L, "Polymorphism", 3, false));

    static SkillInfo skill(String mastery) {
        BigDecimal m = new BigDecimal(mastery);
        return new SkillInfo(m, SkillModel.levelOf(m), m.multiply(BigDecimal.valueOf(100)), ASSESSED);
    }

    static Snapshot snapshot(Map<Long, SkillInfo> skills, List<QuizInfo> quizzes, Set<Long> recent,
                             Map<Long, Instant> reviewed) {
        return new Snapshot(OBJECTIVES, skills, LESSONS, quizzes, recent, reviewed);
    }

    @Test
    void scoringFormulaAndPriorities() {
        // base 20 + 60 × 0.75 + 10 = 75
        assertThat(RecommendationEngine.score(RecommendationType.REVIEW_LESSON, new BigDecimal("0.75"), true))
                .isEqualByComparingTo("75");
        assertThat(RecommendationEngine.score(RecommendationType.STUDY_PREREQUISITE, BigDecimal.ONE, true))
                .isEqualByComparingTo("100");   // capped
        assertThat(RecommendationEngine.priorityOf(new BigDecimal("60"))).isEqualTo(Priority.HIGH);
        assertThat(RecommendationEngine.priorityOf(new BigDecimal("59.99"))).isEqualTo(Priority.MEDIUM);
        assertThat(RecommendationEngine.priorityOf(new BigDecimal("35"))).isEqualTo(Priority.MEDIUM);
        assertThat(RecommendationEngine.priorityOf(new BigDecimal("34.99"))).isEqualTo(Priority.LOW);
    }

    @Test
    void newStudentOnlyGetsTheNextLesson() {
        List<Candidate> out = engine.recommend(snapshot(Map.of(), List.of(), Set.of(), Map.of()));
        assertThat(out).singleElement().satisfies(c -> {
            assertThat(c.type()).isEqualTo(RecommendationType.CONTINUE_LESSON);
            assertThat(c.lessonId()).isEqualTo(20L);
            assertThat(c.priority()).isEqualTo(Priority.LOW);
        });
    }

    @Test
    void weakPrerequisiteComesFirstWithAnExplanation() {
        Map<Long, SkillInfo> skills = Map.of(1L, skill("0.2"), 2L, skill("0.3"));
        List<Candidate> out = engine.recommend(snapshot(skills, List.of(), Set.of(2L), Map.of()));
        Candidate first = out.get(0);
        assertThat(first.type()).isEqualTo(RecommendationType.STUDY_PREREQUISITE);
        assertThat(first.lessonId()).isEqualTo(10L);
        // 30 + 60 × 0.8 + 10 = 88 (beats REVIEW_LESSON of the prerequisite: 20 + 48 = 68, merged)
        assertThat(first.score()).isEqualByComparingTo("88");
        assertThat(first.reason()).contains("OOP-1 Classes is a prerequisite of OOP-2 Inheritance", "20%");
        assertThat(first.reason()).contains("Also:");
        assertThat(out).extracting(Candidate::lessonId).doesNotHaveDuplicates();
    }

    @Test
    void developingObjectiveGetsAReview() {
        List<Candidate> out = engine.recommend(snapshot(Map.of(2L, skill("0.6")), List.of(), Set.of(), Map.of()));
        Candidate review = out.stream().filter(c -> c.type() == RecommendationType.REVIEW_LESSON).findFirst().orElseThrow();
        assertThat(review.lessonId()).isEqualTo(20L);
        assertThat(review.score()).isEqualByComparingTo("44");   // 20 + 60 × 0.4
        assertThat(review.priority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void lessonReviewedAfterTheAssessmentIsNotProposedAgain() {
        Map<Long, Instant> reviewed = Map.of(20L, ASSESSED.plusSeconds(60));
        List<Candidate> out = engine.recommend(snapshot(Map.of(2L, skill("0.3")), List.of(), Set.of(), reviewed));
        assertThat(out).noneMatch(c -> c.type() == RecommendationType.REVIEW_LESSON);
    }

    @Test
    void failedQuizWithAttemptsLeftIsRetried() {
        QuizInfo failed = new QuizInfo(5L, "Checkpoint", false, 3, 1, new BigDecimal("40"), false, 70, false);
        QuizInfo exhausted = new QuizInfo(6L, "Final", false, 1, 1, new BigDecimal("10"), false, 70, false);
        List<Candidate> out = engine.recommend(snapshot(Map.of(), List.of(failed, exhausted), Set.of(), Map.of()));
        assertThat(out).filteredOn(c -> c.type() == RecommendationType.RETRY_QUIZ).singleElement().satisfies(c -> {
            assertThat(c.quizId()).isEqualTo(5L);
            assertThat(c.score()).isEqualByComparingTo("51");   // 15 + 60 × 0.6
            assertThat(c.reason()).contains("40%", "70%", "2 attempt(s) left");
        });
    }

    @Test
    void proficientStudentIsOfferedTheAdvancedQuiz() {
        QuizInfo hard = new QuizInfo(7L, "Mastery Challenge", true, 1, 0, null, false, 80, false);
        Map<Long, SkillInfo> skills = Map.of(1L, skill("0.9"), 2L, skill("0.85"));
        List<Candidate> out = engine.recommend(snapshot(skills, List.of(hard), Set.of(), Map.of()));
        assertThat(out.get(0).type()).isEqualTo(RecommendationType.ADVANCED_QUIZ);
        assertThat(out.get(0).score()).isEqualByComparingTo("25");
        assertThat(out).noneMatch(c -> c.type() == RecommendationType.REVIEW_LESSON);
    }

    @Test
    void advancedQuizIsHiddenWhileAGapRemains() {
        QuizInfo hard = new QuizInfo(7L, "Mastery Challenge", true, 1, 0, null, false, 80, false);
        Map<Long, SkillInfo> skills = Map.of(1L, skill("0.9"), 2L, skill("0.6"));
        assertThat(engine.recommend(snapshot(skills, List.of(hard), Set.of(), Map.of())))
                .noneMatch(c -> c.type() == RecommendationType.ADVANCED_QUIZ);
    }

    @Test
    void resultIsCappedAndSortedByScore() {
        List<QuizInfo> quizzes = new ArrayList<>();
        for (long i = 1; i <= 12; i++) {
            quizzes.add(new QuizInfo(100 + i, "Quiz " + i, false, 3, 1, BigDecimal.valueOf(i * 5), false, 70, false));
        }
        List<Candidate> out = engine.recommend(snapshot(Map.of(), quizzes, Set.of(), Map.of()));
        assertThat(out).hasSize(RecommendationEngine.MAX_ITEMS);
        assertThat(out).extracting(Candidate::score).isSortedAccordingTo(Comparator.reverseOrder());
    }
}
