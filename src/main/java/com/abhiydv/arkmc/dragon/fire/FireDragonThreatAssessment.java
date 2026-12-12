package com.abhiydv.arkmc.dragon.fire;

/**
 * Pure target-selection policy for the Fire Dragon nest AI.
 * This computes a decision only; it does not move entities or apply damage.
 */
public final class FireDragonThreatAssessment {
    public enum Decision {
        IGNORE,
        WARN_ONLY,
        ATTACK_INTRUDER,
        DEFEND_EGG,
        RETREAT
    }

    private FireDragonThreatAssessment() {}

    /**
     * Evaluates one player candidate. Distances are represented by the already
     * calculated nest-defense response so the policy remains independent of Bukkit.
     *
     * @param sameWorld whether dragon and player are in the same world
     * @param wild whether the dragon is wild and conscious
     * @param owner whether the candidate is the dragon owner
     * @param trusted whether the candidate is explicitly trusted
     * @param hasLineOfSight whether the dragon can see the candidate
     * @param healthFraction current health divided by maximum health, in [0, 1]
     * @param nestResponse response calculated by FireDragonNestDefensePolicy
     */
    public static Decision evaluate(
            boolean sameWorld,
            boolean wild,
            boolean owner,
            boolean trusted,
            boolean hasLineOfSight,
            double healthFraction,
            FireDragonNestDefensePolicy.Response nestResponse
    ) {
        if (!sameWorld || !wild || owner || trusted || !hasLineOfSight || nestResponse == null
                || !Double.isFinite(healthFraction) || healthFraction < 0.0 || healthFraction > 1.0) {
            return Decision.IGNORE;
        }

        if (nestResponse == FireDragonNestDefensePolicy.Response.EGG_CRITICAL) {
            return Decision.DEFEND_EGG;
        }
        if (healthFraction <= 0.15) {
            return Decision.RETREAT;
        }
        return switch (nestResponse) {
            case IGNORE -> Decision.IGNORE;
            case WARN -> Decision.WARN_ONLY;
            case DEFEND -> Decision.ATTACK_INTRUDER;
            case EGG_CRITICAL -> Decision.DEFEND_EGG;
        };
    }
}
