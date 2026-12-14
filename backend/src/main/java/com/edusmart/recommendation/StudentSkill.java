package com.edusmart.recommendation;

import com.edusmart.lesson.LearningObjective;
import com.edusmart.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Estimated mastery (0..1) of one learning objective by one student. */
@Entity
@Table(name = "student_skills")
@Getter
@Setter
@NoArgsConstructor
public class StudentSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "objective_id")
    private LearningObjective objective;

    @Column(nullable = false)
    private BigDecimal mastery;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SkillLevel level;

    private int evidenceCount;

    /** Score (0..1) of the most recent evidence. */
    private BigDecimal lastScore;

    @Column(nullable = false)
    private Instant lastAssessedAt = Instant.now();
}
