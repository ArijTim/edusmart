package com.edusmart.recommendation;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Student skill model — an exponential moving average of per-objective evidence.
 * <pre>
 * first evidence : mastery = e
 * afterwards     : mastery = 0.4 × old + 0.6 × e
 * level          : WEAK < 0.50 ≤ DEVELOPING < 0.80 ≤ PROFICIENT
 * </pre>
 */
public final class SkillModel {
    public static final BigDecimal ALPHA = new BigDecimal("0.6");
    public static final BigDecimal WEAK_BELOW = new BigDecimal("0.50");
    public static final BigDecimal PROFICIENT_FROM = new BigDecimal("0.80");

    private SkillModel() {}

    public static BigDecimal update(BigDecimal previous, BigDecimal evidence) {
        BigDecimal e = clamp(evidence);
        if (previous == null) {
            return e.setScale(3, RoundingMode.HALF_UP);
        }
        return BigDecimal.ONE.subtract(ALPHA).multiply(previous).add(ALPHA.multiply(e)).setScale(3, RoundingMode.HALF_UP);
    }

    public static SkillLevel levelOf(BigDecimal mastery) {
        if (mastery.compareTo(WEAK_BELOW) < 0) return SkillLevel.WEAK;
        if (mastery.compareTo(PROFICIENT_FROM) < 0) return SkillLevel.DEVELOPING;
        return SkillLevel.PROFICIENT;
    }

    private static BigDecimal clamp(BigDecimal v) {
        return v.max(BigDecimal.ZERO).min(BigDecimal.ONE);
    }
}
