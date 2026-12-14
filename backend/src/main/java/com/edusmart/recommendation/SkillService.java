package com.edusmart.recommendation;

import com.edusmart.lesson.LearningObjective;
import com.edusmart.user.User;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SkillService {
    private final StudentSkillRepository skills;
    private final EntityManager em;

    /** Points earned / possible for one objective in one grading event. */
    public record Evidence(BigDecimal earned, BigDecimal possible) {
        public Evidence plus(Evidence other) {
            return new Evidence(earned.add(other.earned), possible.add(other.possible));
        }

        public BigDecimal ratio() {
            return possible.signum() == 0 ? BigDecimal.ZERO : earned.divide(possible, 4, RoundingMode.HALF_UP);
        }
    }

    /** Updates the mastery of every objective with evidence and returns their ids. Joins the caller's transaction. */
    @Transactional
    public Set<Long> applyEvidence(Long studentId, Map<Long, Evidence> byObjective) {
        Instant now = Instant.now();
        byObjective.forEach((objectiveId, evidence) -> {
            if (evidence.possible().signum() == 0) return;
            StudentSkill s = skills.findByStudentIdAndObjectiveId(studentId, objectiveId).orElseGet(() -> {
                StudentSkill fresh = new StudentSkill();
                fresh.setStudent(em.getReference(User.class, studentId));
                fresh.setObjective(em.getReference(LearningObjective.class, objectiveId));
                return fresh;
            });
            BigDecimal ratio = evidence.ratio();
            s.setMastery(SkillModel.update(s.getId() == null ? null : s.getMastery(), ratio));
            s.setLevel(SkillModel.levelOf(s.getMastery()));
            s.setEvidenceCount(s.getEvidenceCount() + 1);
            s.setLastScore(ratio.setScale(3, RoundingMode.HALF_UP));
            s.setLastAssessedAt(now);
            skills.save(s);
        });
        return byObjective.keySet();
    }
}
