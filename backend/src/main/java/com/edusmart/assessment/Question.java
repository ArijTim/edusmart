package com.edusmart.assessment;

import com.edusmart.lesson.LearningObjective;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions")
@Getter
@Setter
@NoArgsConstructor
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    /** The objective this question assesses — the link that makes grading diagnostic. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "learning_objective_id")
    private LearningObjective learningObjective;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionType type;

    @Column(nullable = false)
    private String statement;

    private String explanation;

    @Enumerated(EnumType.STRING)
    private Difficulty difficulty = Difficulty.MEDIUM;

    @Column(nullable = false)
    private BigDecimal points = BigDecimal.ONE;

    private int position;

    @CreationTimestamp
    private Instant createdAt;

    /** Choices — or, for SHORT_ANSWER, the accepted answers (all marked correct). */
    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC, id ASC")
    private List<AnswerOption> options = new ArrayList<>();
}
