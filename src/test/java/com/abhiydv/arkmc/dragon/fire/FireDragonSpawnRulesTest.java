package com.abhiydv.arkmc.dragon.fire;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonSpawnRulesTest {
    private FireDragonSpawnRules.Settings settings() {
        return new FireDragonSpawnRules.Settings(true,
                Set.of("BASALT_DELTAS", "NETHER_WASTES", "BADLANDS", "ERODED_BADLANDS", "WOODED_BADLANDS"),
                3, 1, 48.0, 96.0, 256.0, 0.03428571428571429, 0.08);
    }

    private FireDragonSpawnRules.Candidate candidate() {
        return new FireDragonSpawnRules.Candidate("badlands", 0, 0, 64.0, 300.0, true, true);
    }

    @Test void allowsEligibleNightSpawn() {
        var decision = FireDragonSpawnRules.evaluate(candidate(), settings(), 0.079);
        assertTrue(decision.allowed());
        assertEquals(FireDragonSpawnRules.Rejection.NONE, decision.rejection());
    }

    @Test void rejectsDisabledBiomeAndUnsafeLocation() {
        var badBiome = new FireDragonSpawnRules.Candidate("forest", 0, 0, 64, 300, true, true);
        var unsafe = new FireDragonSpawnRules.Candidate("badlands", 0, 0, 64, 300, false, true);
        assertEquals(FireDragonSpawnRules.Rejection.DISABLED_BIOME,
                FireDragonSpawnRules.evaluate(badBiome, settings(), 0.0).rejection());
        assertEquals(FireDragonSpawnRules.Rejection.UNSAFE_LOCATION,
                FireDragonSpawnRules.evaluate(unsafe, settings(), 0.0).rejection());
    }

    @Test void enforcesWorldAndChunkPopulationCaps() {
        var worldFull = new FireDragonSpawnRules.Candidate("badlands", 3, 0, 64, 300, true, true);
        var chunkFull = new FireDragonSpawnRules.Candidate("badlands", 0, 1, 64, 300, true, true);
        assertEquals(FireDragonSpawnRules.Rejection.WORLD_POPULATION_LIMIT,
                FireDragonSpawnRules.evaluate(worldFull, settings(), 0.0).rejection());
        assertEquals(FireDragonSpawnRules.Rejection.CHUNK_POPULATION_LIMIT,
                FireDragonSpawnRules.evaluate(chunkFull, settings(), 0.0).rejection());
    }

    @Test void enforcesPlayerAndNestDistances() {
        var tooClose = new FireDragonSpawnRules.Candidate("badlands", 0, 0, 47.9, 300, true, true);
        var tooFar = new FireDragonSpawnRules.Candidate("badlands", 0, 0, 96.1, 300, true, true);
        var nestClose = new FireDragonSpawnRules.Candidate("badlands", 0, 0, 64, 255.9, true, true);
        assertEquals(FireDragonSpawnRules.Rejection.PLAYER_TOO_CLOSE,
                FireDragonSpawnRules.evaluate(tooClose, settings(), 0.0).rejection());
        assertEquals(FireDragonSpawnRules.Rejection.PLAYER_TOO_FAR,
                FireDragonSpawnRules.evaluate(tooFar, settings(), 0.0).rejection());
        assertEquals(FireDragonSpawnRules.Rejection.NEST_TOO_CLOSE,
                FireDragonSpawnRules.evaluate(nestClose, settings(), 0.0).rejection());
    }

    @Test void allowsSpawnAtExactMinimumNestDistance() {
        var boundary = new FireDragonSpawnRules.Candidate("badlands", 0, 0, 64, 256.0, true, true);
        assertTrue(FireDragonSpawnRules.evaluate(boundary, settings(), 0.0).allowed());
    }

    @Test void appliesLowerDayChanceAndNightChance() {
        var day = new FireDragonSpawnRules.Candidate("badlands", 0, 0, 64, 300, true, false);
        assertTrue(FireDragonSpawnRules.evaluate(day, settings(), 0.03).allowed());
        assertEquals(FireDragonSpawnRules.Rejection.CHANCE_ROLL_FAILED,
                FireDragonSpawnRules.evaluate(day, settings(), 0.04).rejection());
        assertTrue(FireDragonSpawnRules.evaluate(candidate(), settings(), 0.07).allowed());
    }

    @Test void disabledSettingsNeverAllowSpawn() {
        var disabled = new FireDragonSpawnRules.Settings(false, Set.of("BADLANDS"),
                3, 1, 48, 96, 256, 0.03, 0.08);
        assertEquals(FireDragonSpawnRules.Rejection.SPAWNING_DISABLED,
                FireDragonSpawnRules.evaluate(candidate(), disabled, 0.0).rejection());
    }

    @Test void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> new FireDragonSpawnRules.Settings(
                true, Set.of("BADLANDS"), 0, 1, 48, 96, 256, 0.03, 0.08));
        assertThrows(IllegalArgumentException.class, () -> new FireDragonSpawnRules.Settings(
                true, Set.of("BADLANDS"), 3, 1, 96, 48, 256, 0.03, 0.08));
        assertThrows(IllegalArgumentException.class, () -> new FireDragonSpawnRules.Settings(
                true, Set.of("BADLANDS"), 3, 1, 48, 96, 256, 1.1, 0.08));
    }

    @Test void loadsSpawnSettingsFromYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("species.fire.spawning.enabled", true);
        yaml.set("species.fire.spawning.allowed-biomes", java.util.List.of("BADLANDS", "NETHER_WASTES"));
        yaml.set("species.fire.spawning.max-per-world", 4);
        var loaded = FireDragonSpawnRules.fromConfig(yaml);
        assertTrue(loaded.enabled());
        assertEquals(4, loaded.maxPerWorld());
        assertTrue(loaded.allowedBiomes().contains("NETHER_WASTES"));
    }
}
