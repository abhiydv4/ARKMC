package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireDragonTamingRulesTest {
    @Test void knocksOutWildDragonAtConfiguredHealthThresholdWithoutKillingIt() {
        assertEquals(FireDragonTamingRules.KnockoutResult.KNOCK_OUT,
                FireDragonTamingRules.knockoutResult(true,false,50,180,15,20));
        assertEquals(FireDragonTamingRules.KnockoutResult.IGNORE,
                FireDragonTamingRules.knockoutResult(false,false,50,180,15,20));
        assertEquals(FireDragonTamingRules.KnockoutResult.DEAD,
                FireDragonTamingRules.knockoutResult(true,false,10,180,15,20));
        assertEquals(FireDragonTamingRules.KnockoutResult.ALREADY_UNCONSCIOUS,
                FireDragonTamingRules.knockoutResult(true,true,50,180,15,20));
    }
    @Test void torporDecaysAndNeverBecomesNegative() {
        assertEquals(97.5,FireDragonTamingRules.torporAfterDecay(100,0.25,10),1e-9);
        assertEquals(0.0,FireDragonTamingRules.torporAfterDecay(1,1,5));
        assertThrows(IllegalArgumentException.class,()->FireDragonTamingRules.torporAfterDecay(-1,1,1));
    }
    @Test void foodAddsCappedTamingProgress() {
        assertEquals(0.25,FireDragonTamingRules.feedProgress(0,25,100),1e-9);
        assertEquals(1.0,FireDragonTamingRules.feedProgress(0.9,25,100),1e-9);
        assertTrue(FireDragonTamingRules.canFinishTaming(true,1.0,1.0));
        assertFalse(FireDragonTamingRules.canFinishTaming(false,1.0,1.0));
        assertFalse(FireDragonTamingRules.canFinishTaming(true,1.0,0.0));
    }
}
