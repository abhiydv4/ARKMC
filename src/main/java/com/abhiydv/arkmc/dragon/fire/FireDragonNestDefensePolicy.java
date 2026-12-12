package com.abhiydv.arkmc.dragon.fire;

/** Decides how a wild Fire Dragon should react to an intruder near its nest. */
public final class FireDragonNestDefensePolicy {
    public static final double WARNING_RADIUS = 24.0;
    public static final double DEFENSE_RADIUS = 12.0;
    public static final double EGG_CRITICAL_RADIUS = 5.0;

    public enum Response {
        IGNORE,
        WARN,
        DEFEND,
        EGG_CRITICAL
    }

    private FireDragonNestDefensePolicy() {}

    /**
     * Uses 3D distance from the nest center. Invalid measurements fail safely to IGNORE.
     * The caller is responsible for excluding the dragon's owner and other trusted players.
     */
    public static Response evaluate(double distanceFromNest) {
        if (!Double.isFinite(distanceFromNest) || distanceFromNest < 0.0) {
            return Response.IGNORE;
        }
        if (distanceFromNest <= EGG_CRITICAL_RADIUS) {
            return Response.EGG_CRITICAL;
        }
        if (distanceFromNest <= DEFENSE_RADIUS) {
            return Response.DEFEND;
        }
        if (distanceFromNest <= WARNING_RADIUS) {
            return Response.WARN;
        }
        return Response.IGNORE;
    }
}
