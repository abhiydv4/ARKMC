package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireDragonEggTemperatureTest {
    @Test void netherIsWarmWithoutNearbyHeat() {
        assertTrue(FireDragonEggTemperature.isWarm(true, false));
    }
    @Test void overworldNeedsNearbyHeat() {
        assertFalse(FireDragonEggTemperature.isWarm(false, false));
        assertTrue(FireDragonEggTemperature.isWarm(false, true));
    }
}
