package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.dragon.DragonStats;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireDragonStatsTest {
    @Test void levelOneMatchesBaseline() {
        DragonStats s = FireDragonStats.forLevel(1);
        assertEquals(180.0, s.maxHealth()); assertEquals(8.0, s.armor());
        assertEquals(12.0, s.biteDamage()); assertEquals(16.0, s.clawDamage());
        assertEquals(20.0, s.tailDamage()); assertEquals(100.0, s.stamina());
        assertEquals(100.0, s.torpor());
    }
    @Test void levelFiftyMatchesBaseline() {
        DragonStats s = FireDragonStats.forLevel(50);
        assertEquals(670.0, s.maxHealth()); assertEquals(18.0, s.armor(), 1e-9);
        assertEquals(36.5, s.biteDamage()); assertEquals(45.4, s.clawDamage(), 1e-9);
        assertEquals(49.4, s.tailDamage(), 1e-9); assertEquals(198.0, s.stamina());
        assertEquals(198.0, s.torpor());
    }
    @Test void rejectsLevelsOutsideRange() {
        assertThrows(IllegalArgumentException.class, () -> FireDragonStats.forLevel(0));
        assertThrows(IllegalArgumentException.class, () -> FireDragonStats.forLevel(51));
    }
    @Test void supportsConfigOverridesAndPerLevelFallbacks() {
        YamlConfiguration c = new YamlConfiguration(); c.set("species.fire.stats.max-health", 250.0);
        assertEquals(250.0, FireDragonStats.forLevel(1, c).maxHealth());
        assertEquals(260.0, FireDragonStats.forLevel(2, c).maxHealth());
    }
    @Test void rejectsInvalidConfiguredValues() {
        YamlConfiguration c = new YamlConfiguration(); c.set("species.fire.stats.max-health", -1.0);
        assertThrows(IllegalArgumentException.class, () -> FireDragonStats.forLevel(1, c));
    }
}
