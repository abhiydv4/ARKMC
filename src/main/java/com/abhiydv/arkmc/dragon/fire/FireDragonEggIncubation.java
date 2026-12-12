package com.abhiydv.arkmc.dragon.fire;

/** Pure time-to-progress calculation for the Fire Dragon egg incubation cycle. */
public final class FireDragonEggIncubation {
    private FireDragonEggIncubation() {}

    public static double progressAfter(double currentProgress, long elapsedSeconds, int durationMinutes) {
        if (!Double.isFinite(currentProgress) || currentProgress < 0.0 || currentProgress > 1.0) {
            throw new IllegalArgumentException("Current progress must be between 0 and 1");
        }
        if (elapsedSeconds < 0 || durationMinutes <= 0) {
            throw new IllegalArgumentException("Elapsed time must be non-negative and duration must be positive");
        }
        double durationSeconds = durationMinutes * 60.0;
        return Math.min(1.0, currentProgress + elapsedSeconds / durationSeconds);
    }
}
