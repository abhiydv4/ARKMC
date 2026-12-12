package com.abhiydv.arkmc.dragon.fire;

import java.util.Objects;
import java.util.UUID;

/** Stable persisted location for one Fire Dragon nest. */
public record FireDragonNest(
        UUID nestId,
        UUID worldId,
        double x,
        double y,
        double z,
        double protectionRadius,
        UUID eggId
) {
    public FireDragonNest {
        Objects.requireNonNull(nestId, "nestId");
        Objects.requireNonNull(worldId, "worldId");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Nest coordinates must be finite");
        }
        if (!Double.isFinite(protectionRadius) || protectionRadius <= 0.0) {
            throw new IllegalArgumentException("Nest protection radius must be positive and finite");
        }
    }
}
