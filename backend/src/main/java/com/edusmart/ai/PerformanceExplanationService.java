package com.edusmart.ai;

import com.edusmart.ai.AiDtos.PerformanceExplanationDto;
import com.edusmart.ai.AiPayloads.*;
import com.edusmart.assessment.QuizAttempt;
import com.edusmart.assessment.QuizAttemptRepository;
import com.edusmart.course.Course;
import com.edusmart.enrollment.Enrollment;
import com.edusmart.enrollment.EnrollmentService;
import com.edusmart.lesson.LessonRepository;
import com.edusmart.progress.LessonProgressRepository;
import com.edusmart.recommendation.StudentSkill;
import com.edusmart.recommendation.StudentSkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** Student "AI learning assistant": explains real, aggregated performance data. */
@Service
@RequiredArgsConstructor
public class PerformanceExplanationService {
    private final EnrollmentService enrollmentService;
    private final StudentSkillRepository skills;
    private final QuizAttemptRepository attempts;
    private final LessonRepository lessons;
    private final LessonProgressRepository progress;
    private final AiServiceClient client;
    private final TransactionTemplate tx;

    public PerformanceExplanationDto explain(Long studentId, Long courseId) {
        record Data(Course course, ExplainPerformancePayload payload, boolean hasEvidence) {}
        Data data = tx.execute(s -> {
            Enrollment e = enrollmentService.requireActiveEnrollment(studentId, courseId);
            Course course = e.getCourse();
            List<QuizAttempt> graded = attempts.findGradedByStudentAndCourse(studentId, courseId);
            List<StudentSkill> courseSkills = skills.findByStudentAndCourse(studentId, courseId);
            BigDecimal avg = graded.isEmpty() ? null : graded.stream().map(QuizAttempt::getScorePercent)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(graded.size()), 1, RoundingMode.HALF_UP);
            var objectives = courseSkills.stream().sorted(Comparator.comparing(StudentSkill::getMastery))
                    .map(k -> new ObjectivePerformance(k.getObjective().getCode(), k.getObjective().getTitle(),
                            k.getMastery(), k.getLevel().name(), k.getLastScore())).toList();
            var recent = graded.stream().skip(Math.max(0, graded.size() - 5))
                    .map(a -> new QuizScore(a.getQuiz().getTitle(), a.getScorePercent(), a.getPassed())).toList();
            int done = (int) progress.countCompleted(studentId, courseId);
            int total = (int) lessons.countByCourseId(courseId);
            course.getTitle();
            return new Data(course, new ExplainPerformancePayload(course.getTitle(), avg, done, total, objectives, recent),
                    !graded.isEmpty());
        });
        if (!data.hasEvidence()) {
            // Never ask the model to comment on data that does not exist.
            return new PerformanceExplanationDto(courseId, data.course().getTitle(),
                    "No assessment yet in this course. Take a quiz so EduSmart can analyse your strengths and gaps.",
                    List.of(), List.of(), List.of("Start with the next lesson of your learning path, then try the first quiz."),
                    "rules", Instant.now());
        }
        PerformanceExplanation r = client.explainPerformance(data.payload());
        return new PerformanceExplanationDto(courseId, data.course().getTitle(), r.summary(), r.strengths(),
                r.focusAreas(), r.studyTips(), r.provider() + (r.model() == null ? "" : " / " + r.model()), Instant.now());
    }
}
