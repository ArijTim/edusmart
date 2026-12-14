package com.edusmart.recommendation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class SkillModelTest {

    @Test
    void firstEvidenceBecomesTheMastery() {
        assertThat(SkillModel.update(null, new BigDecimal("0.25"))).isEqualByComparingTo("0.250");
    }

    @Test
    void laterEvidenceIsAnExponentialMovingAverage() {
        // 0.4 × 0.5 + 0.6 × 1.0 = 0.8
        assertThat(SkillModel.update(new BigDecimal("0.5"), BigDecimal.ONE)).isEqualByComparingTo("0.800");
        // 0.4 × 0.8 + 0.6 × 0 = 0.32
        assertThat(SkillModel.update(new BigDecimal("0.8"), BigDecimal.ZERO)).isEqualByComparingTo("0.320");
    }

    @Test
    void evidenceIsClampedToTheUnitInterval() {
        assertThat(SkillModel.update(null, new BigDecimal("1.7"))).isEqualByComparingTo("1.000");
        assertThat(SkillModel.update(null, new BigDecimal("-0.2"))).isEqualByComparingTo("0.000");
    }

    @ParameterizedTest
    @CsvSource({"0.000, WEAK", "0.499, WEAK", "0.500, DEVELOPING", "0.799, DEVELOPING", "0.800, PROFICIENT", "1.000, PROFICIENT"})
    void levelThresholds(String mastery, SkillLevel level) {
        assertThat(SkillModel.levelOf(new BigDecimal(mastery))).isEqualTo(level);
    }
}
