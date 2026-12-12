package com.abhiydv.arkmc.dragon.fire;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonNestProtectionTest {
    @Test
    void protectsInsideAndExactlyOnRadiusBoundary() {
        UUID world = UUID.randomUUID();
        assertTrue(FireDragonNestProtection.isProtected(world, 0, 64, 0, 24, world, 0, 64, 0));
        assertTrue(FireDragonNestProtection.isProtected(world, 0, 64, 0, 24, world, 24, 64, 0));
        assertFalse(FireDragonNestProtection.isProtected(world, 0, 64, 0, 24, world, 24.01, 64, 0));
    }

    @Test
    void protectionIsWorldSpecificAndUsesThreeDimensionalDistance() {
        UUID world = UUID.randomUUID();
        assertFalse(FireDragonNestProtection.isProtected(world, 0, 64, 0, 24, UUID.randomUUID(), 0, 64, 0));
        assertTrue(FireDragonNestProtection.isProtected(world, 0, 64, 0, 24, world, 0, 80, 0));
        assertFalse(FireDragonNestProtection.isProtected(world, 0, 64, 0, 24, world, 0, 88.01, 0));
    }

    @Test
    void invalidRadiusOrCoordinatesDoNotProtect() {
        UUID world = UUID.randomUUID();
        assertFalse(FireDragonNestProtection.isProtected(world, 0, 0, 0, 0, world, 0, 0, 0));
        assertFalse(FireDragonNestProtection.isProtected(world, 0, 0, 0, Double.NaN, world, 0, 0, 0));
    }
}
