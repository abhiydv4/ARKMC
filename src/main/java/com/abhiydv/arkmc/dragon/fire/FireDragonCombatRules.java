package com.abhiydv.arkmc.dragon.fire;

/** Small, Bukkit-independent gate for a Fire Dragon's close-range nest strike. */
public final class FireDragonCombatRules {
    private FireDragonCombatRules() {}

    public static boolean canStrike(FireDragonThreatAssessment.Decision decision,
                                    double distanceToDragon, double strikeRange) {
        if (decision == null || !Double.isFinite(distanceToDragon) || distanceToDragon < 0.0
                || !Double.isFinite(strikeRange) || strikeRange <= 0.0) return false;
        boolean hostileDecision = decision == FireDragonThreatAssessment.Decision.ATTACK_INTRUDER
                || decision == FireDragonThreatAssessment.Decision.DEFEND_EGG;
        return hostileDecision && distanceToDragon <= strikeRange;
    }
}
