package com.edusmart.ai;

import com.edusmart.assessment.Difficulty;
import com.edusmart.assessment.Quiz;
import com.edusmart.course.Course;
import com.edusmart.lesson.Lesson;
import com.edusmart.module.CourseModule;
import com.edusmart.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/** Audit record of one AI generation request (also used for rate limiting). */
@Entity
@Table(name = "ai_quiz_generations")
@Getter
@Setter
@NoArgsConstructor
public class AiQuizGeneration {
    public enum Status { PENDING, SUCCEEDED, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id")
    private User teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id")
    private CourseModule module;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id")
    private Lesson lesson;

    @Column(nullable = false)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    private int questionCount;

    /** Comma separated QuestionType names. */
    @Column(nullable = false)
    private String questionTypes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    private String provider;
    private String model;
    private String errorMessage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    private Long durationMs;

    @CreationTimestamp
    private Instant createdAt;
}
