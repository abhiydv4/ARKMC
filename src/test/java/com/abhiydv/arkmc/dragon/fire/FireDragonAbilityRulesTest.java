package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireDragonAbilityRulesTest {
    @Test void requiresWildConsciousTargetWithinRange() {
        assertTrue(FireDragonAbilityRules.canUse(FireDragonAbilityRules.Ability.FIRE_BREATH,true,true,true,10,12));
        assertFalse(FireDragonAbilityRules.canUse(FireDragonAbilityRules.Ability.FIRE_BREATH,false,true,true,2,12));
        assertFalse(FireDragonAbilityRules.canUse(FireDragonAbilityRules.Ability.FIRE_BREATH,true,false,true,2,12));
        assertFalse(FireDragonAbilityRules.canUse(FireDragonAbilityRules.Ability.FIRE_BREATH,true,true,false,2,12));
        assertFalse(FireDragonAbilityRules.canUse(FireDragonAbilityRules.Ability.FIRE_BREATH,true,true,true,13,12));
    }
    @Test void validatesDamageAndCooldown() {
        assertEquals(8.0,FireDragonAbilityRules.damage(FireDragonAbilityRules.Ability.FIREBALL,8.0));
        assertEquals(200,FireDragonAbilityRules.cooldownTicks(FireDragonAbilityRules.Ability.EMBER_ROAR,200));
        assertThrows(IllegalArgumentException.class,()->FireDragonAbilityRules.damage(FireDragonAbilityRules.Ability.FIREBALL,Double.NaN));
        assertThrows(IllegalArgumentException.class,()->FireDragonAbilityRules.cooldownTicks(FireDragonAbilityRules.Ability.FIRE_BREATH,0));
    }
    @Test void checksForwardCone() {
        assertTrue(FireDragonAbilityRules.inForwardCone(1.0,0.7));
        assertTrue(FireDragonAbilityRules.inForwardCone(0.8,0.7));
        assertFalse(FireDragonAbilityRules.inForwardCone(0.6,0.7));
        assertFalse(FireDragonAbilityRules.inForwardCone(Double.NaN,0.7));
    }
}
