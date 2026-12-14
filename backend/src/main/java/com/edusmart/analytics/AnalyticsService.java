package com.edusmart.analytics;

import com.edusmart.analytics.AnalyticsDtos.*;
import com.edusmart.security.AuthUser;
import com.edusmart.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.util.List;

/**
 * Dashboards computed on demand with SQL aggregations over real rows.
 * Teacher analytics are always restricted to the teacher's own courses.
 */
@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final NamedParameterJdbcTemplate jdbc;
    private final OwnershipGuard guard;

    // ================================================================== student

    @Transactional(readOnly = true)
    public StudentDashboardDto student(Long studentId) {
        var p = new MapSqlParameterSource("sid", studentId);
        var e = jdbc.queryForMap("""
                select count(*) filter (where status <> 'DROPPED')   as enrolled,
                       count(*) filter (where status = 'ACTIVE')     as active,
                       count(*) filter (where status = 'COMPLETED')  as completed,
                       round(avg(progress_percent) filter (where status <> 'DROPPED'), 1) as avg_progress
                from enrollments where student_id = :sid
                """, p);
        // Quiz average = mean of the best graded attempt of each quiz.
        var q = jdbc.queryForMap("""
                with best as (
                  select quiz_id, max(score_percent) as best, bool_or(passed) as passed
                  from quiz_attempts where student_id = :sid and status = 'GRADED' group by quiz_id)
                select round(avg(best), 1) as avg_score,
                       round(100.0 * count(*) filter (where passed) / nullif(count(*), 0), 1) as pass_rate,
                       (select count(*) from quiz_attempts where student_id = :sid and status = 'GRADED') as graded
                from best
                """, p);
        long lessonSeconds = jdbc.queryForObject(
                "select coalesce(sum(time_spent_seconds), 0) from lesson_progress where student_id = :sid", p, Long.class);
        long quizSeconds = jdbc.queryForObject("""
                select coalesce(sum(extract(epoch from (submitted_at - started_at))), 0)::bigint
                from quiz_attempts where student_id = :sid and submitted_at is not null
                """, p, Long.class);
        long lessonsCompleted = jdbc.queryForObject(
                "select count(*) from lesson_progress where student_id = :sid and completed", p, Long.class);

        List<TrendPoint> trend = jdbc.query("""
                select a.id, a.submitted_at, qz.title, a.score_percent, a.passed
                from quiz_attempts a join quizzes qz on qz.id = a.quiz_id
                where a.student_id = :sid and a.status = 'GRADED'
                order by a.submitted_at asc
                """, p, (rs, i) -> new TrendPoint(rs.getLong(1), ts(rs.getTimestamp(2)), rs.getString(3),
                rs.getBigDecimal(4), (Boolean) rs.getObject(5)));
        List<TrendPoint> recent = new java.util.ArrayList<>(trend);
        java.util.Collections.reverse(recent);
        recent = recent.stream().limit(5).toList();

        List<WeakObjective> gaps = jdbc.query("""
                select lo.id, lo.code, lo.title, c.id, c.title, s.mastery, s.level, s.evidence_count
                from student_skills s
                join learning_objectives lo on lo.id = s.objective_id
                join courses c on c.id = lo.course_id
                where s.student_id = :sid and s.level <> 'PROFICIENT'
                order by s.mastery asc limit 8
                """, p, (rs, i) -> new WeakObjective(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4),
                rs.getString(5), rs.getBigDecimal(6), rs.getString(7), rs.getInt(8)));

        List<LevelCount> levels = jdbc.query(
                "select level, count(*) from student_skills where student_id = :sid group by level order by level", p,
                (rs, i) -> new LevelCount(rs.getString(1), rs.getLong(2)));

        List<CourseProgressItem> courses = jdbc.query("""
                select c.id, c.title, e.progress_percent, e.status,
                       (select round(avg(b.best), 1) from (
                          select max(a.score_percent) as best from quiz_attempts a join quizzes qz on qz.id = a.quiz_id
                          where a.student_id = :sid and qz.course_id = c.id and a.status = 'GRADED'
                          group by a.quiz_id) b) as quiz_avg
                from enrollments e join courses c on c.id = e.course_id
                where e.student_id = :sid and e.status <> 'DROPPED'
                order by e.last_activity_at desc
                """, p, (rs, i) -> new CourseProgressItem(rs.getLong(1), rs.getString(2), rs.getBigDecimal(3),
                rs.getString(4), rs.getBigDecimal(5)));

        return new StudentDashboardDto(num(e.get("enrolled")), num(e.get("active")), num(e.get("completed")),
                (BigDecimal) e.get("avg_progress"), (BigDecimal) q.get("avg_score"), (BigDecimal) q.get("pass_rate"),
                num(q.get("graded")), lessonSeconds + quizSeconds, lessonsCompleted, trend, recent, gaps, levels, courses);
    }

    // ================================================================== teacher

    @Transactional(readOnly = true)
    public TeacherDashboardDto teacher(AuthUser user, Long courseId) {
        if (courseId != null) {
            guard.requireOwnedCourse(courseId, user);
        }
        var p = new MapSqlParameterSource()
                .addValue("tid", user.isAdmin() ? null : user.id(), java.sql.Types.BIGINT)
                .addValue("cid", courseId, java.sql.Types.BIGINT);
        String scope = "(cast(:tid as bigint) is null or c.teacher_id = :tid) and (cast(:cid as bigint) is null or c.id = :cid)";

        var head = jdbc.queryForMap("""
                select count(*) as courses, count(*) filter (where c.status = 'PUBLISHED') as published
                from courses c where %s
                """.formatted(scope), p);
        var enr = jdbc.queryForMap("""
                select count(distinct e.student_id) as students, count(*) as enrollments,
                       round(100.0 * count(*) filter (where e.status = 'COMPLETED') / nullif(count(*), 0), 1) as completion
                from enrollments e join courses c on c.id = e.course_id
                where e.status <> 'DROPPED' and %s
                """.formatted(scope), p);
        var att = jdbc.queryForMap("""
                select round(avg(a.score_percent), 1) as avg_score, count(*) as graded
                from quiz_attempts a join quizzes qz on qz.id = a.quiz_id join courses c on c.id = qz.course_id
                where a.status = 'GRADED' and %s
                """.formatted(scope), p);
        long pending = jdbc.queryForObject("""
                select count(*) from student_answers sa
                join quiz_attempts a on a.id = sa.attempt_id join quizzes qz on qz.id = a.quiz_id
                join courses c on c.id = qz.course_id
                where sa.grading_status = 'PENDING_REVIEW' and %s
                """.formatted(scope), p, Long.class);

        // Distribution of each student's best score per quiz.
        List<ScoreBand> bands = jdbc.query("""
                with best as (
                  select a.student_id, a.quiz_id, max(a.score_percent) as best
                  from quiz_attempts a join quizzes qz on qz.id = a.quiz_id join courses c on c.id = qz.course_id
                  where a.status = 'GRADED' and %s group by a.student_id, a.quiz_id)
                select b.band, count(best.best)
                from (values ('0-49', 0, 50), ('50-69', 50, 70), ('70-84', 70, 85), ('85-100', 85, 101)) as b(band, lo, hi)
                left join best on best.best >= b.lo and best.best < b.hi
                group by b.band, b.lo order by b.lo
                """.formatted(scope), p, (rs, i) -> new ScoreBand(rs.getString(1), rs.getLong(2)));

        List<ObjectiveDifficulty> difficult = jdbc.query("""
                select lo.id, lo.code, lo.title, c.title,
                       round(100.0 * sum(sa.awarded_points) / nullif(sum(q.points), 0), 1) as success_rate,
                       count(distinct a.student_id), count(*)
                from student_answers sa
                join questions q            on q.id = sa.question_id
                join learning_objectives lo on lo.id = q.learning_objective_id
                join quiz_attempts a        on a.id = sa.attempt_id
                join courses c              on c.id = lo.course_id
                where sa.grading_status <> 'PENDING_REVIEW' and %s
                group by lo.id, lo.code, lo.title, c.title
                order by success_rate asc nulls last limit 5
                """.formatted(scope), p, (rs, i) -> new ObjectiveDifficulty(rs.getLong(1), rs.getString(2),
                rs.getString(3), rs.getString(4), rs.getBigDecimal(5), rs.getLong(6), rs.getLong(7)));

        List<CourseOverview> overview = jdbc.query("""
                select c.id, c.title, c.status,
                       (select count(*) from enrollments e where e.course_id = c.id and e.status <> 'DROPPED') as students,
                       (select round(100.0 * count(*) filter (where e.status = 'COMPLETED') / nullif(count(*), 0), 1)
                          from enrollments e where e.course_id = c.id and e.status <> 'DROPPED') as completion,
                       (select round(avg(e.progress_percent), 1) from enrollments e
                          where e.course_id = c.id and e.status <> 'DROPPED') as avg_progress,
                       (select round(avg(a.score_percent), 1) from quiz_attempts a join quizzes qz on qz.id = a.quiz_id
                          where qz.course_id = c.id and a.status = 'GRADED') as avg_score,
                       (select count(*) from quiz_attempts a join quizzes qz on qz.id = a.quiz_id
                          where qz.course_id = c.id and a.status <> 'IN_PROGRESS') as attempts
                from courses c where %s
                order by c.updated_at desc
                """.formatted(scope), p, (rs, i) -> new CourseOverview(rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getLong(4), rs.getBigDecimal(5), rs.getBigDecimal(6), rs.getBigDecimal(7), rs.getLong(8)));

        return new TeacherDashboardDto(num(head.get("courses")), num(head.get("published")), num(enr.get("students")),
                num(enr.get("enrollments")), (BigDecimal) enr.get("completion"), (BigDecimal) att.get("avg_score"),
                pending, num(att.get("graded")), bands, difficult, overview);
    }

    // ================================================================== admin

    @Transactional(readOnly = true)
    public AdminDashboardDto admin() {
        var p = new MapSqlParameterSource();
        var u = jdbc.queryForMap("""
                select count(*) filter (where r.name = 'STUDENT') as students,
                       count(*) filter (where r.name = 'TEACHER') as teachers,
                       count(*) filter (where r.name = 'ADMIN')   as admins
                from users u join roles r on r.id = u.role_id
                """, p);
        var c = jdbc.queryForMap("""
                select count(*) filter (where status = 'PUBLISHED') as published,
                       count(*) filter (where status = 'DRAFT') as draft,
                       count(*) filter (where status = 'ARCHIVED') as archived
                from courses
                """, p);
        var e = jdbc.queryForMap("""
                select count(*) as total, count(*) filter (where status = 'ACTIVE') as active,
                       count(*) filter (where status = 'COMPLETED') as completed
                from enrollments
                """, p);
        long graded = jdbc.queryForObject("select count(*) from quiz_attempts where status = 'GRADED'", p, Long.class);
        long ai = jdbc.queryForObject("select count(*) from ai_quiz_generations", p, Long.class);
        long unread = jdbc.queryForObject("select count(*) from notifications where read_at is null", p, Long.class);
        List<MonthCount> perMonth = jdbc.query("""
                select to_char(m.month, 'YYYY-MM'), count(e.id)
                from generate_series(date_trunc('month', now()) - interval '5 months', date_trunc('month', now()),
                                     interval '1 month') as m(month)
                left join enrollments e on date_trunc('month', e.enrolled_at) = m.month
                group by m.month order by m.month
                """, p, (rs, i) -> new MonthCount(rs.getString(1), rs.getLong(2)));
        List<DayCount> perDay = jdbc.query("""
                select d.day::date, count(a.id)
                from generate_series(current_date - 13, current_date, interval '1 day') as d(day)
                left join quiz_attempts a on a.submitted_at::date = d.day::date
                group by d.day order by d.day
                """, p, (rs, i) -> new DayCount(rs.getDate(1).toLocalDate(), rs.getLong(2)));
        List<TopCourse> top = jdbc.query("""
                select c.id, c.title, u.first_name || ' ' || u.last_name, count(e.id) as n
                from courses c join users u on u.id = c.teacher_id
                left join enrollments e on e.course_id = c.id and e.status <> 'DROPPED'
                where c.status = 'PUBLISHED'
                group by c.id, c.title, u.first_name, u.last_name
                order by n desc, c.title limit 5
                """, p, (rs, i) -> new TopCourse(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4)));
        return new AdminDashboardDto(num(u.get("students")), num(u.get("teachers")), num(u.get("admins")),
                num(c.get("published")), num(c.get("draft")), num(c.get("archived")), num(e.get("total")),
                num(e.get("active")), num(e.get("completed")), graded, ai, unread, perMonth, perDay, top);
    }

    private static long num(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }

    private static java.time.Instant ts(Timestamp t) {
        return t == null ? null : t.toInstant();
    }

    static BigDecimal round(BigDecimal v) {
        return v == null ? null : v.setScale(1, RoundingMode.HALF_UP);
    }
}
