package com.edusmart.progress;

import com.edusmart.lesson.Lesson;
import com.edusmart.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "lesson_progress")
@Getter
@Setter
@NoArgsConstructor
public class LessonProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id")
    private Lesson lesson;

    private boolean completed;

    private Instant completedAt;

    private int timeSpentSeconds;

    @Column(nullable = false)
    private Instant lastViewedAt = Instant.now();

    public static LessonProgress start(User student, Lesson lesson) {
        LessonProgress p = new LessonProgress();
        p.setStudent(student);
        p.setLesson(lesson);
        return p;
    }
}
