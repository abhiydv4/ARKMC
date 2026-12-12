package com.abhiydv.arkmc.dragon.fire;

/** Pure, validated rules for Fire Dragon knockout and taming progression. */
public final class FireDragonTamingRules {
    public enum KnockoutResult { IGNORE, KNOCK_OUT, ALREADY_UNCONSCIOUS, DEAD }

    private FireDragonTamingRules() {}

    public static KnockoutResult knockoutResult(boolean wild, boolean alreadyUnconscious,
                                                 double currentHealth, double maxHealth,
                                                 double incomingDamage, double thresholdPercent) {
        if (!wild || !Double.isFinite(currentHealth) || !Double.isFinite(maxHealth)
                || !Double.isFinite(incomingDamage) || !Double.isFinite(thresholdPercent)
                || maxHealth <= 0.0 || currentHealth < 0.0 || currentHealth > maxHealth
                || incomingDamage < 0.0 || thresholdPercent <= 0.0 || thresholdPercent >= 100.0) {
            return KnockoutResult.IGNORE;
        }
        if (alreadyUnconscious) return KnockoutResult.ALREADY_UNCONSCIOUS;
        if (currentHealth - incomingDamage <= 0.0) return KnockoutResult.DEAD;
        if ((currentHealth - incomingDamage) / maxHealth <= thresholdPercent / 100.0) {
            return KnockoutResult.KNOCK_OUT;
        }
        return KnockoutResult.IGNORE;
    }

    public static double torporAfterDecay(double currentTorpor, double decayPerSecond, double elapsedSeconds) {
        if (!Double.isFinite(currentTorpor) || currentTorpor < 0.0
                || !Double.isFinite(decayPerSecond) || decayPerSecond < 0.0
                || !Double.isFinite(elapsedSeconds) || elapsedSeconds < 0.0) {
            throw new IllegalArgumentException("Torpor and elapsed decay values must be finite and non-negative");
        }
        return Math.max(0.0, currentTorpor - decayPerSecond * elapsedSeconds);
    }

    public static double feedProgress(double currentProgress, double foodValue, double requiredFood) {
        if (!Double.isFinite(currentProgress) || currentProgress < 0.0 || currentProgress > 1.0
                || !Double.isFinite(foodValue) || foodValue <= 0.0
                || !Double.isFinite(requiredFood) || requiredFood <= 0.0) {
            throw new IllegalArgumentException("Taming progress and food values are invalid");
        }
        return Math.min(1.0, currentProgress + foodValue / requiredFood);
    }

    public static boolean canFinishTaming(boolean unconscious, double progress, double torpor) {
        return unconscious && Double.isFinite(progress) && progress >= 1.0
                && Double.isFinite(torpor) && torpor > 0.0;
    }
}
