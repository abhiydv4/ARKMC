package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FireDragonNestDefensePolicyTest {
    @Test
    void ignoresIntrudersOutsideWarningTerritory() {
        assertEquals(FireDragonNestDefensePolicy.Response.IGNORE,
                FireDragonNestDefensePolicy.evaluate(24.01));
        assertEquals(FireDragonNestDefensePolicy.Response.IGNORE,
                FireDragonNestDefensePolicy.evaluate(100.0));
    }

    @Test
    void warnsInsideOuterTerritoryIncludingBoundary() {
        assertEquals(FireDragonNestDefensePolicy.Response.WARN,
                FireDragonNestDefensePolicy.evaluate(24.0));
        assertEquals(FireDragonNestDefensePolicy.Response.WARN,
                FireDragonNestDefensePolicy.evaluate(12.01));
    }

    @Test
    void defendsInsideInnerTerritoryIncludingBoundary() {
        assertEquals(FireDragonNestDefensePolicy.Response.DEFEND,
                FireDragonNestDefensePolicy.evaluate(12.0));
        assertEquals(FireDragonNestDefensePolicy.Response.DEFEND,
                FireDragonNestDefensePolicy.evaluate(5.01));
    }

    @Test
    void prioritizesImmediateEggThreatIncludingBoundary() {
        assertEquals(FireDragonNestDefensePolicy.Response.EGG_CRITICAL,
                FireDragonNestDefensePolicy.evaluate(5.0));
        assertEquals(FireDragonNestDefensePolicy.Response.EGG_CRITICAL,
                FireDragonNestDefensePolicy.evaluate(0.0));
    }

    @Test
    void invalidDistancesAreIgnored() {
        assertEquals(FireDragonNestDefensePolicy.Response.IGNORE,
                FireDragonNestDefensePolicy.evaluate(-1.0));
        assertEquals(FireDragonNestDefensePolicy.Response.IGNORE,
                FireDragonNestDefensePolicy.evaluate(Double.NaN));
        assertEquals(FireDragonNestDefensePolicy.Response.IGNORE,
                FireDragonNestDefensePolicy.evaluate(Double.POSITIVE_INFINITY));
    }
}
