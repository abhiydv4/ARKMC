package com.abhiydv.arkmc.dragon.fire;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonLootTableTest {
    @Test
    void wildDragonGetsExpectedLootRanges() {
        var drops = FireDragonLootTable.roll(true, false, false, 1.0, new Random(7));
        assertTrue(drops.get(Material.PRISMARINE_SHARD) >= 4 && drops.get(Material.PRISMARINE_SHARD) <= 8);
        assertTrue(drops.get(Material.BONE) >= 1 && drops.get(Material.BONE) <= 3);
        assertTrue(drops.getOrDefault(Material.FLINT, 0) >= 0 && drops.getOrDefault(Material.FLINT, 0) <= 2);
        assertEquals(1, drops.get(Material.BLAZE_ROD));
    }

    @Test
    void tamedDragonDropsNothingByDefault() {
        assertTrue(FireDragonLootTable.roll(true, true, false, 1.0, new Random(1)).isEmpty());
    }

    @Test
    void lootCanBeDisabled() {
        assertTrue(FireDragonLootTable.roll(false, false, false, 1.0, new Random(1)).isEmpty());
    }

    @Test
    void tamedLootRequiresExplicitOptIn() {
        var drops = FireDragonLootTable.roll(true, true, true, 0.0, new Random(3));
        assertTrue(drops.containsKey(Material.PRISMARINE_SHARD));
        assertFalse(drops.containsKey(Material.BLAZE_ROD));
    }

    @Test
    void rejectsInvalidRareDropChance() {
        assertThrows(IllegalArgumentException.class,
                () -> FireDragonLootTable.roll(true, false, false, 1.1, new Random(1)));
    }
}
