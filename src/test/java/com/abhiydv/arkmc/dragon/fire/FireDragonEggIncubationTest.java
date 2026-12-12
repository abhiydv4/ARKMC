package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireDragonEggIncubationTest {
    @Test void twentyMinutesOfWarmthCompletesIncubation() {
        assertEquals(1.0, FireDragonEggIncubation.progressAfter(0.0, 1200, 20));
    }
    @Test void coldTimeIsNotAddedByTheProgressCalculator() {
        assertEquals(0.25, FireDragonEggIncubation.progressAfter(0.25, 0, 20));
    }
    @Test void progressNeverExceedsOne() {
        assertEquals(1.0, FireDragonEggIncubation.progressAfter(0.9, 1200, 20));
    }
    @Test void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> FireDragonEggIncubation.progressAfter(-0.1, 1, 20));
        assertThrows(IllegalArgumentException.class, () -> FireDragonEggIncubation.progressAfter(0.0, -1, 20));
        assertThrows(IllegalArgumentException.class, () -> FireDragonEggIncubation.progressAfter(0.0, 1, 0));
    }
}
