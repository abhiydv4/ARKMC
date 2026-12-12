package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FireDragonThreatAssessmentTest {
    private static final FireDragonNestDefensePolicy.Response IGNORE = FireDragonNestDefensePolicy.Response.IGNORE;
    private static final FireDragonNestDefensePolicy.Response WARN = FireDragonNestDefensePolicy.Response.WARN;
    private static final FireDragonNestDefensePolicy.Response DEFEND = FireDragonNestDefensePolicy.Response.DEFEND;
    private static final FireDragonNestDefensePolicy.Response EGG = FireDragonNestDefensePolicy.Response.EGG_CRITICAL;

    @Test
    void ignoresWrongWorldUnconsciousOwnerTrustedAndOccludedCandidates() {
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, false, true, false, false, true, true, 1.0, DEFEND);
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, true, false, false, false, true, true, 1.0, DEFEND);
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, true, true, true, false, true, true, 1.0, DEFEND);
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, true, true, false, true, true, true, 1.0, DEFEND);
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, true, true, false, false, false, true, 1.0, DEFEND);
    }

    @Test
    void warnsWithoutSelectingTargetsInOuterTerritory() {
        assertDecision(FireDragonThreatAssessment.Decision.WARN_ONLY, true, true, false, false, true, true, 1.0, WARN);
    }

    @Test
    void selectsIntruderForNestDefense() {
        assertDecision(FireDragonThreatAssessment.Decision.ATTACK_INTRUDER, true, true, false, false, true, true, 0.5, DEFEND);
    }

    @Test
    void eggThreatOverridesLowHealthRetreat() {
        assertDecision(FireDragonThreatAssessment.Decision.DEFEND_EGG, true, true, false, false, true, true, 0.01, EGG);
    }

    @Test
    void retreatsAtOrBelowFifteenPercentOutsideEggCriticalRadius() {
        assertDecision(FireDragonThreatAssessment.Decision.RETREAT, true, true, false, false, true, true, 0.15, DEFEND);
        assertDecision(FireDragonThreatAssessment.Decision.RETREAT, true, true, false, false, true, true, 0.10, WARN);
    }

    @Test
    void ignoresInvalidHealthAndNoThreat() {
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, true, true, false, false, true, true, Double.NaN, DEFEND);
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, true, true, false, false, true, true, 1.01, DEFEND);
        assertDecision(FireDragonThreatAssessment.Decision.IGNORE, true, true, false, false, true, true, 1.0, IGNORE);
    }

    private static void assertDecision(FireDragonThreatAssessment.Decision expected,
                                       boolean sameWorld, boolean wild, boolean owner, boolean trusted,
                                       boolean hasLineOfSight, boolean unused, double health,
                                       FireDragonNestDefensePolicy.Response response) {
        assertEquals(expected, FireDragonThreatAssessment.evaluate(
                sameWorld, wild, owner, trusted, hasLineOfSight, health, response));
    }
}
