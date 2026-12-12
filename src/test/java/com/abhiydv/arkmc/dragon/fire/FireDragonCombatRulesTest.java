package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireDragonCombatRulesTest {
    @Test void allowsCloseRangeNestDefense() {
        assertTrue(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.ATTACK_INTRUDER, 4.0, 5.0));
        assertTrue(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.DEFEND_EGG, 5.0, 5.0));
    }
    @Test void rejectsWarningRetreatAndIgnoredCandidates() {
        assertFalse(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.WARN_ONLY, 1.0, 5.0));
        assertFalse(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.RETREAT, 1.0, 5.0));
        assertFalse(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.IGNORE, 1.0, 5.0));
    }
    @Test void rejectsTargetsOutsideRangeAndInvalidNumbers() {
        assertFalse(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.ATTACK_INTRUDER, 5.01, 5.0));
        assertFalse(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.ATTACK_INTRUDER, Double.NaN, 5.0));
        assertFalse(FireDragonCombatRules.canStrike(FireDragonThreatAssessment.Decision.ATTACK_INTRUDER, 1.0, 0.0));
    }
}
