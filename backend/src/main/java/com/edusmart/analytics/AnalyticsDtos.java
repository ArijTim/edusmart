package com.edusmart.analytics;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record TrendPoint(Long attemptId, Instant submittedAt, String quizTitle, BigDecimal scorePercent, Boolean passed) {}

    public record WeakObjective(Long objectiveId, String code, String title, Long courseId, String courseTitle,
                                BigDecimal mastery, String level, int evidenceCount) {}

    public record CourseProgressItem(Long courseId, String title, BigDecimal progressPercent, String status,
                                     BigDecimal bestQuizAverage) {}

    public record LevelCount(String level, long count) {}

    /** All values come from the database; null means "no data yet" (never a placeholder). */
    public record StudentDashboardDto(long enrolledCourses, long activeCourses, long completedCourses,
                                      BigDecimal averageProgress, BigDecimal quizAverage, BigDecimal passRate,
                                      long gradedAttempts, long learningSeconds, long lessonsCompleted,
                                      List<TrendPoint> trend, List<TrendPoint> recentResults,
                                      List<WeakObjective> knowledgeGaps, List<LevelCount> skillLevels,
                                      List<CourseProgressItem> courses) {}

    public record ScoreBand(String band, long students) {}

    public record ObjectiveDifficulty(Long objectiveId, String code, String title, String courseTitle,
                                      BigDecimal successRate, long students, long answers) {}

    public record CourseOverview(Long courseId, String title, String status, long students, BigDecimal completionRate,
                                 BigDecimal averageProgress, BigDecimal averageScore, long attempts) {}

    public record TeacherDashboardDto(long courses, long publishedCourses, long students, long enrollments,
                                      BigDecimal completionRate, BigDecimal averageScore, long pendingReviews,
                                      long gradedAttempts, List<ScoreBand> scoreDistribution,
                                      List<ObjectiveDifficulty> difficultObjectives, List<CourseOverview> coursesOverview) {}

    public record MonthCount(String month, long count) {}

    public record DayCount(LocalDate day, long count) {}

    public record TopCourse(Long courseId, String title, String teacherName, long enrollments) {}

    public record AdminDashboardDto(long students, long teachers, long admins, long publishedCourses, long draftCourses,
                                    long archivedCourses, long enrollments, long activeEnrollments,
                                    long completedEnrollments, long gradedAttempts, long aiGenerations,
                                    long notificationsUnread, List<MonthCount> enrollmentsPerMonth,
                                    List<DayCount> attemptsPerDay, List<TopCourse> topCourses) {}
}
