package com.edusmart.ai;

import com.edusmart.assessment.Difficulty;
import com.edusmart.assessment.Quiz;
import com.edusmart.assessment.QuizService;
import com.edusmart.assessment.QuizService.QuestionDraft;
import com.edusmart.course.Course;
import com.edusmart.lesson.Lesson;
import com.edusmart.module.CourseModule;
import com.edusmart.user.User;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Short, independent transactions around the (slow) AI call. Kept in a separate bean so that
 * Spring's transactional proxy applies (self-invocation would bypass it).
 */
@Component
@RequiredArgsConstructor
public class AiQuizPersistence {
    private final AiQuizGenerationRepository generations;
    private final QuizService quizService;
    private final EntityManager em;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long start(Long teacherId, Long courseId, Long moduleId, Long lessonId, String topic, Difficulty difficulty,
                      int count, String types) {
        AiQuizGeneration g = new AiQuizGeneration();
        g.setTeacher(em.getReference(User.class, teacherId));
        g.setCourse(em.getReference(Course.class, courseId));
        g.setModule(moduleId == null ? null : em.getReference(CourseModule.class, moduleId));
        g.setLesson(lessonId == null ? null : em.getReference(Lesson.class, lessonId));
        g.setTopic(topic);
        g.setDifficulty(difficulty);
        g.setQuestionCount(count);
        g.setQuestionTypes(types);
        return generations.save(g).getId();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(Long generationId, String message, long durationMs) {
        AiQuizGeneration g = generations.findById(generationId).orElseThrow();
        g.setStatus(AiQuizGeneration.Status.FAILED);
        g.setErrorMessage(message == null ? "Unknown error" : message.substring(0, Math.min(message.length(), 1000)));
        g.setDurationMs(durationMs);
    }

    /** Creates the DRAFT quiz and marks the generation SUCCEEDED in one transaction. */
    @Transactional
    public AiQuizGeneration complete(Long generationId, String title, List<QuestionDraft> drafts, String provider,
                                     String model, long durationMs) {
        AiQuizGeneration g = generations.findById(generationId).orElseThrow();
        Quiz quiz = quizService.createAiDraft(g.getCourse(), g.getModule(), g.getLesson(), title, g.getDifficulty(), drafts);
        g.setQuiz(quiz);
        g.setStatus(AiQuizGeneration.Status.SUCCEEDED);
        g.setProvider(provider);
        g.setModel(model);
        g.setDurationMs(durationMs);
        return g;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void succeedRegeneration(Long generationId, Long quizId, String provider, String model, long durationMs) {
        AiQuizGeneration g = generations.findById(generationId).orElseThrow();
        g.setQuiz(em.getReference(Quiz.class, quizId));
        g.setStatus(AiQuizGeneration.Status.SUCCEEDED);
        g.setProvider(provider);
        g.setModel(model);
        g.setDurationMs(durationMs);
    }
}
