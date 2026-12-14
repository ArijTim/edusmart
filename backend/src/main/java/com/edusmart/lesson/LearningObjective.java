package com.edusmart.lesson;

import com.edusmart.course.Course;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/** A measurable objective of a course, e.g. "OOP-2 Apply inheritance". */
@Entity
@Table(name = "learning_objectives")
@Getter
@Setter
@NoArgsConstructor
public class LearningObjective {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String title;

    private String description;

    @CreationTimestamp
    private Instant createdAt;

    /** Objectives that should be mastered before this one. */
    @ManyToMany
    @JoinTable(name = "objective_prerequisites",
            joinColumns = @JoinColumn(name = "objective_id"),
            inverseJoinColumns = @JoinColumn(name = "prerequisite_id"))
    private Set<LearningObjective> prerequisites = new LinkedHashSet<>();

    /** Lessons teaching this objective (inverse side of Lesson.objectives). */
    @ManyToMany(mappedBy = "objectives")
    private Set<Lesson> lessons = new LinkedHashSet<>();
}
