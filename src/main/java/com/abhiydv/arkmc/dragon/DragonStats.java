package com.abhiydv.arkmc.dragon;

/** Immutable common stat container. Species-specific balance is defined in each phase. */
public record DragonStats(
        double maxHealth,
        double armor,
        double biteDamage,
        double clawDamage,
        double tailDamage,
        double groundSpeed,
        double flightSpeed,
        double stamina,
        double torpor
) {
    public DragonStats {
        requirePositive("maxHealth", maxHealth);
        requireNonNegative("armor", armor);
        requireNonNegative("biteDamage", biteDamage);
        requireNonNegative("clawDamage", clawDamage);
        requireNonNegative("tailDamage", tailDamage);
        requirePositive("groundSpeed", groundSpeed);
        requirePositive("flightSpeed", flightSpeed);
        requirePositive("stamina", stamina);
        requirePositive("torpor", torpor);
    }

    private static void requirePositive(String name, double value) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(name + " must be a finite value greater than zero");
        }
    }

    private static void requireNonNegative(String name, double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be a finite non-negative value");
        }
    }
}
