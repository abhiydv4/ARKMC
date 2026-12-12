package com.abhiydv.arkmc.dragon.fire;

import java.util.Objects;
import java.util.UUID;

/** Persisted identity and lifecycle snapshot for a Fire Dragon egg. */
public record FireDragonEgg(
        UUID eggId,
        UUID nestId,
        UUID worldId,
        FireDragonEggState state,
        double incubationProgress,
        Double x,
        Double y,
        Double z
) {
    public FireDragonEgg {
        Objects.requireNonNull(eggId, "eggId");
        Objects.requireNonNull(nestId, "nestId");
        Objects.requireNonNull(state, "state");
        if (!Double.isFinite(incubationProgress) || incubationProgress < 0.0 || incubationProgress > 1.0) {
            throw new IllegalArgumentException("Incubation progress must be between 0 and 1");
        }
        boolean hasAnyCoordinate = x != null || y != null || z != null;
        boolean hasAllCoordinates = x != null && y != null && z != null;
        if (hasAnyCoordinate != hasAllCoordinates) {
            throw new IllegalArgumentException("Egg coordinates must be either all present or all absent");
        }
        if (hasAllCoordinates && (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z))) {
            throw new IllegalArgumentException("Egg coordinates must be finite");
        }
        if ((state == FireDragonEggState.PLACED || state == FireDragonEggState.INCUBATING)
                && (worldId == null || !hasAllCoordinates)) {
            throw new IllegalArgumentException("Placed and incubating eggs require a world and coordinates");
        }
        if ((state == FireDragonEggState.ITEM || state == FireDragonEggState.HATCHED
                || state == FireDragonEggState.DESTROYED) && (worldId != null || hasAllCoordinates)) {
            throw new IllegalArgumentException("Egg state " + state + " cannot retain a world location");
        }
    }
}
