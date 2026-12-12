package com.abhiydv.arkmc.dragon;

import java.util.Objects;
import java.util.UUID;

public record DragonIdentity(
        UUID dragonId,
        DragonSpecies species,
        UUID worldId,
        double x,
        double y,
        double z,
        UUID ownerId,
        String customName,
        int level,
        double health,
        double maxHealth,
        DragonTameState tameState,
        DragonBehavior behavior
) {
    public DragonIdentity {
        Objects.requireNonNull(dragonId, "dragonId");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(worldId, "worldId");
        Objects.requireNonNull(tameState, "tameState");
        Objects.requireNonNull(behavior, "behavior");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Dragon coordinates must be finite");
        }
        if (level < 1) throw new IllegalArgumentException("Dragon level must be at least 1");
        if (!Double.isFinite(maxHealth) || maxHealth <= 0) {
            throw new IllegalArgumentException("maxHealth must be finite and greater than zero");
        }
        if (!Double.isFinite(health) || health < 0 || health > maxHealth) {
            throw new IllegalArgumentException("health must be between zero and maxHealth");
        }
        if (customName != null && customName.length() > 32) {
            throw new IllegalArgumentException("Dragon name cannot exceed 32 characters");
        }
    }
}
