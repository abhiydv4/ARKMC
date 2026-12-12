package com.abhiydv.arkmc.dragon.fire;

/** Deterministic warmth policy for Fire Dragon egg incubation. */
public final class FireDragonEggTemperature {
    private FireDragonEggTemperature() {}

    /** Nether environments are naturally warm; other environments need a nearby heat source. */
    public static boolean isWarm(boolean netherEnvironment, boolean nearbyHeatSource) {
        return netherEnvironment || nearbyHeatSource;
    }
}
