package com.abhiydv.arkmc.dragon.fire;

/** Validated balance and eligibility rules for the three Fire Dragon abilities. */
public final class FireDragonAbilityRules {
    public enum Ability { FIRE_BREATH, FIREBALL, EMBER_ROAR }
    private FireDragonAbilityRules() {}

    public static boolean canUse(Ability ability, boolean wild, boolean conscious,
                                boolean hasTarget, double distance, double range) {
        if (ability == null || !wild || !conscious || !hasTarget
                || !Double.isFinite(distance) || distance < 0.0
                || !Double.isFinite(range) || range <= 0.0) return false;
        return distance <= range;
    }

    public static double damage(Ability ability, double configuredDamage) {
        if (ability == null || !Double.isFinite(configuredDamage) || configuredDamage <= 0.0) {
            throw new IllegalArgumentException("Ability damage must be finite and positive");
        }
        return configuredDamage;
    }

    public static long cooldownTicks(Ability ability, long configuredTicks) {
        if (ability == null || configuredTicks < 1L) {
            throw new IllegalArgumentException("Ability cooldown must be at least one tick");
        }
        return configuredTicks;
    }

    /** Checks whether a target is inside a forward cone using normalized direction vectors. */
    public static boolean inForwardCone(double forwardDot, double minimumDot) {
        return Double.isFinite(forwardDot) && Double.isFinite(minimumDot)
                && forwardDot >= minimumDot && forwardDot <= 1.0;
    }
}
