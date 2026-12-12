package com.abhiydv.arkmc.dragon;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class DragonIdentityTest {
    @Test
    void acceptsValidIdentity() {
        DragonIdentity identity = new DragonIdentity(
                UUID.randomUUID(), DragonSpecies.FIRE, UUID.randomUUID(),
                1, 64, 1, null, "Cinder", 1, 180, 180,
                DragonTameState.WILD, DragonBehavior.HOSTILE);
        assertEquals("Cinder", identity.customName());
    }

    @Test
    void rejectsHealthAboveMaximum() {
        assertThrows(IllegalArgumentException.class, () -> new DragonIdentity(
                UUID.randomUUID(), DragonSpecies.FIRE, UUID.randomUUID(),
                1, 64, 1, null, null, 1, 181, 180,
                DragonTameState.WILD, DragonBehavior.HOSTILE));
    }

    @Test
    void rejectsInvalidLevelAndLongName() {
        assertThrows(IllegalArgumentException.class, () -> new DragonIdentity(
                UUID.randomUUID(), DragonSpecies.FIRE, UUID.randomUUID(),
                1, 64, 1, null, null, 0, 100, 180,
                DragonTameState.WILD, DragonBehavior.HOSTILE));
        assertThrows(IllegalArgumentException.class, () -> new DragonIdentity(
                UUID.randomUUID(), DragonSpecies.FIRE, UUID.randomUUID(),
                1, 64, 1, null, "x".repeat(33), 1, 100, 180,
                DragonTameState.WILD, DragonBehavior.HOSTILE));
    }
}
