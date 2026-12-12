package com.abhiydv.arkmc.dragon;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class DragonSpeciesTest {
    @Test
    void allEightSpeciesHaveUniqueStableIds() {
        assertEquals(8, DragonSpecies.values().length);
        var ids = Arrays.stream(DragonSpecies.values()).map(DragonSpecies::id).toList();
        assertEquals(8, new HashSet<>(ids).size());
    }

    @Test
    void speciesLookupIsCaseInsensitive() {
        assertEquals(DragonSpecies.FIRE, DragonSpecies.fromId("FIRE"));
        assertEquals(DragonSpecies.ANCIENT, DragonSpecies.fromId("ancient"));
    }

    @Test
    void unknownSpeciesIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DragonSpecies.fromId("water"));
    }
}
