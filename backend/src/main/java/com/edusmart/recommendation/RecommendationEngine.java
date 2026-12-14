package com.edusmart.recommendation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

/**
 * Explainable rule-based recommendation engine. Pure Java: it receives a snapshot of the student's real data
 * ({@link Snapshot}) and returns scored candidates, so every rule is unit-testable without a database.
 *
 * <pre>
 * score    = base(type) + 60 × gap + recency          (capped to [0, 100])
 * gap      = 1 − mastery (REVIEW: objective; PREREQUISITE: prerequisite; RETRY: 1 − score/100; others 0)
 * recency  = +10 when the objective was assessed by the event that triggered the regeneration
 * priority = HIGH ≥ 60 · MEDIUM ≥ 35 · LOW otherwise
 * </pre>
 */
public class RecommendationEngine {
    public static final int MAX_ITEMS = 8;
    static final BigDecimal GAP_WEIGHT = BigDecimal.valueOf(60);
    static final BigDecimal RECENCY_BONUS = BigDecimal.TEN;
    static final Map<RecommendationType, Integer> BASE = Map.of(
            RecommendationType.STUDY_PREREQUISITE, 30,
            RecommendationType.REVIEW_LESSON, 20,
            RecommendationType.ADVANCED_QUIZ, 25,
            RecommendationType.RETRY_QUIZ, 15,
            RecommendationType.CONTINUE_LESSON, 10);

    // ------------------------------------------------------------------ input snapshot

    public record ObjectiveInfo(Long id, String code, String title, List<Long> prerequisiteIds, List<Long> lessonIds) {}

    /** Real data only: an objective without a SkillInfo has never been assessed. */
    public record SkillInfo(BigDecimal mastery, SkillLevel level, BigDecimal lastScore, Instant lastAssessedAt) {}

    public record LessonInfo(Long id, String title, int order, boolean completed) {}

    public record QuizInfo(Long id, String title, boolean hard, int maxAttempts, int attemptsUsed,
                           BigDecimal latestGradedScore, boolean everPassed, int passingScore, boolean inProgress) {}

    public record Snapshot(List<ObjectiveInfo> objectives, Map<Long, SkillInfo> skills, List<LessonInfo> lessons,
                           List<QuizInfo> quizzes, Set<Long> recentObjectiveIds,
                           Map<Long, Instant> lessonReviewedAt) {}

    // ------------------------------------------------------------------ output

    public record Candidate(RecommendationType type, String title, String reason, BigDecimal score, Priority priority,
                            Long objectiveId, Long lessonId, Long quizId) {}

    /** One rule = one way of turning evidence into activities. New rules (e.g. ML-scored) plug in here. */
    public interface RecommendationRule {
        List<Candidate> apply(Snapshot s);
    }

    private final List<RecommendationRule> rules = List.of(
            new PrerequisiteRule(), new ReviewLessonRule(), new RetryQuizRule(), new AdvancedQuizRule(),
            new ContinueLessonRule());

    public List<Candidate> recommend(Snapshot s) {
        Map<String, Candidate> best = new LinkedHashMap<>();
        for (RecommendationRule rule : rules) {
            for (Candidate c : rule.apply(s)) {
                String key = c.lessonId() != null ? "L" + c.lessonId() : "Q" + c.quizId();
                best.merge(key, c, RecommendationEngine::keepBest);
            }
        }
        Map<Long, Integer> lessonOrder = new HashMap<>();
        s.lessons().forEach(l -> lessonOrder.put(l.id(), l.order()));
        return best.values().stream()
                .sorted(Comparator.comparing(Candidate::score).reversed()
                        .thenComparing(c -> c.lessonId() == null ? Integer.MAX_VALUE : lessonOrder.getOrDefault(c.lessonId(), 0)))
                .limit(MAX_ITEMS).toList();
    }

    /** Two rules point to the same activity: keep the higher score, merge the explanations. */
    private static Candidate keepBest(Candidate a, Candidate b) {
        Candidate winner = a.score().compareTo(b.score()) >= 0 ? a : b;
        Candidate other = winner == a ? b : a;
        return new Candidate(winner.type(), winner.title(), winner.reason() + " Also: " + other.reason(),
                winner.score(), winner.priority(), winner.objectiveId(), winner.lessonId(), winner.quizId());
    }

    // ------------------------------------------------------------------ scoring

    static BigDecimal score(RecommendationType type, BigDecimal gap, boolean recent) {
        BigDecimal s = BigDecimal.valueOf(BASE.get(type)).add(GAP_WEIGHT.multiply(gap));
        if (recent) s = s.add(RECENCY_BONUS);
        return s.max(BigDecimal.ZERO).min(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
    }

    static Priority priorityOf(BigDecimal score) {
        if (score.compareTo(BigDecimal.valueOf(60)) >= 0) return Priority.HIGH;
        if (score.compareTo(BigDecimal.valueOf(35)) >= 0) return Priority.MEDIUM;
        return Priority.LOW;
    }

    static Candidate candidate(RecommendationType type, String title, String reason, BigDecimal gap, boolean recent,
                               Long objectiveId, Long lessonId, Long quizId) {
        BigDecimal score = score(type, gap, recent);
        return new Candidate(type, title, reason, score, priorityOf(score), objectiveId, lessonId, quizId);
    }

    static String pct(BigDecimal ratio) {
        return ratio.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    static boolean isGap(SkillInfo k) {
        return k != null && k.level() != SkillLevel.PROFICIENT;
    }

    static Map<Long, LessonInfo> lessonsById(Snapshot s) {
        Map<Long, LessonInfo> m = new HashMap<>();
        s.lessons().forEach(l -> m.put(l.id(), l));
        return m;
    }

    /** A lesson already reviewed since the objective's last assessment is not proposed again for review. */
    static boolean reviewedSince(Snapshot s, Long lessonId, SkillInfo skill) {
        Instant reviewed = s.lessonReviewedAt().get(lessonId);
        return reviewed != null && skill != null && reviewed.isAfter(skill.lastAssessedAt());
    }

    // ------------------------------------------------------------------ R1 — weak prerequisite first

    static class PrerequisiteRule implements RecommendationRule {
        @Override
        public List<Candidate> apply(Snapshot s) {
            Map<Long, ObjectiveInfo> byId = new HashMap<>();
            s.objectives().forEach(o -> byId.put(o.id(), o));
            Map<Long, LessonInfo> lessons = lessonsById(s);
            List<Candidate> out = new ArrayList<>();
            for (ObjectiveInfo o : s.objectives()) {
                SkillInfo k = s.skills().get(o.id());
                if (!isGap(k)) continue;
                for (Long pid : o.prerequisiteIds()) {
                    ObjectiveInfo p = byId.get(pid);
                    if (p == null) continue;
                    SkillInfo pk = s.skills().get(pid);
                    boolean weakPrereq = pk != null && pk.level() == SkillLevel.WEAK;
                    boolean unassessed = pk == null && k.level() == SkillLevel.WEAK;
                    if (!weakPrereq && !unassessed) continue;
                    BigDecimal gap = BigDecimal.ONE.subtract(weakPrereq ? pk.mastery() : k.mastery());
                    String state = weakPrereq ? "your mastery of it is " + pct(pk.mastery()) : "it has not been assessed yet";
                    boolean recent = s.recentObjectiveIds().contains(o.id()) || s.recentObjectiveIds().contains(pid);
                    for (Long lid : p.lessonIds()) {
                        LessonInfo l = lessons.get(lid);
                        if (l == null || reviewedSince(s, lid, pk != null ? pk : k)) continue;
                        out.add(candidate(RecommendationType.STUDY_PREREQUISITE,
                                "Study prerequisite lesson \"" + l.title() + "\"",
                                p.code() + " " + p.title() + " is a prerequisite of " + o.code() + " " + o.title()
                                        + " (mastery " + pct(k.mastery()) + "), and " + state + ".",
                                gap, recent, pid, lid, null));
                    }
                }
            }
            return out;
        }
    }

    // ------------------------------------------------------------------ R2 — review lessons of a gap

    static class ReviewLessonRule implements RecommendationRule {
        @Override
        public List<Candidate> apply(Snapshot s) {
            Map<Long, LessonInfo> lessons = lessonsById(s);
            List<Candidate> out = new ArrayList<>();
            for (ObjectiveInfo o : s.objectives()) {
                SkillInfo k = s.skills().get(o.id());
                if (!isGap(k)) continue;
                boolean recent = s.recentObjectiveIds().contains(o.id());
                String last = k.lastScore() == null ? "" : " Your latest result on it was " + pct(k.lastScore()) + ".";
                for (Long lid : o.lessonIds()) {
                    LessonInfo l = lessons.get(lid);
                    if (l == null || reviewedSince(s, lid, k)) continue;
                    out.add(candidate(RecommendationType.REVIEW_LESSON, "Review lesson \"" + l.title() + "\"",
                            "Your mastery of " + o.code() + " " + o.title() + " is " + pct(k.mastery())
                                    + " (" + k.level().name().toLowerCase() + ")." + last,
                            BigDecimal.ONE.subtract(k.mastery()), recent, o.id(), lid, null));
                }
            }
            return out;
        }
    }

    // ------------------------------------------------------------------ R3 — retry a failed quiz

    static class RetryQuizRule implements RecommendationRule {
        @Override
        public List<Candidate> apply(Snapshot s) {
            List<Candidate> out = new ArrayList<>();
            for (QuizInfo q : s.quizzes()) {
                if (q.latestGradedScore() == null || q.everPassed()) continue;
                int left = q.maxAttempts() - q.attemptsUsed();
                if (left <= 0 && !q.inProgress()) continue;
                BigDecimal gap = BigDecimal.ONE.subtract(q.latestGradedScore().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
                out.add(candidate(RecommendationType.RETRY_QUIZ, "Retry quiz \"" + q.title() + "\"",
                        "You scored " + q.latestGradedScore().setScale(0, RoundingMode.HALF_UP) + "%, the passing score is "
                                + q.passingScore() + "%; " + Math.max(left, 0) + " attempt(s) left.",
                        gap.max(BigDecimal.ZERO), false, null, null, q.id()));
            }
            return out;
        }
    }

    // ------------------------------------------------------------------ R4 — ready for a challenge

    static class AdvancedQuizRule implements RecommendationRule {
        @Override
        public List<Candidate> apply(Snapshot s) {
            List<SkillInfo> assessed = s.objectives().stream().map(o -> s.skills().get(o.id())).filter(Objects::nonNull).toList();
            if (assessed.isEmpty() || assessed.stream().anyMatch(k -> k.level() != SkillLevel.PROFICIENT)) {
                return List.of();
            }
            return s.quizzes().stream()
                    .filter(q -> q.hard() && !q.everPassed() && q.attemptsUsed() < q.maxAttempts())
                    .map(q -> candidate(RecommendationType.ADVANCED_QUIZ, "Take advanced quiz \"" + q.title() + "\"",
                            "You are proficient on all " + assessed.size() + " assessed objective(s) of this course.",
                            BigDecimal.ZERO, false, null, null, q.id()))
                    .toList();
        }
    }

    // ------------------------------------------------------------------ R5 — keep going

    static class ContinueLessonRule implements RecommendationRule {
        @Override
        public List<Candidate> apply(Snapshot s) {
            return s.lessons().stream().sorted(Comparator.comparingInt(LessonInfo::order))
                    .filter(l -> !l.completed()).findFirst()
                    .map(l -> List.of(candidate(RecommendationType.CONTINUE_LESSON, "Continue with \"" + l.title() + "\"",
                            "This is the next lesson you have not completed in the course.",
                            BigDecimal.ZERO, false, null, l.id(), null)))
                    .orElse(List.of());
        }
    }
}
