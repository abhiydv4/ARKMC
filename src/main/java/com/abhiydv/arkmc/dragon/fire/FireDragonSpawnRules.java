package com.abhiydv.arkmc.dragon.fire;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Pure, deterministic eligibility policy for natural Fire Dragon spawning.
 * This class does not spawn entities or access the Bukkit world.
 */
public final class FireDragonSpawnRules {
    private FireDragonSpawnRules() {}

    public enum Rejection {
        NONE,
        SPAWNING_DISABLED,
        DISABLED_BIOME,
        UNSAFE_LOCATION,
        WORLD_POPULATION_LIMIT,
        CHUNK_POPULATION_LIMIT,
        PLAYER_TOO_CLOSE,
        PLAYER_TOO_FAR,
        NEST_TOO_CLOSE,
        CHANCE_ROLL_FAILED
    }

    public record Candidate(
            String biome,
            int wildDragonsInWorld,
            int wildDragonsInChunk,
            double nearestPlayerDistance,
            double nearestNestDistance,
            boolean safeLocation,
            boolean night
    ) {
        public Candidate {
            if (biome == null || biome.isBlank()) throw new IllegalArgumentException("Biome is required");
            if (wildDragonsInWorld < 0 || wildDragonsInChunk < 0) {
                throw new IllegalArgumentException("Population counts cannot be negative");
            }
            if (Double.isNaN(nearestPlayerDistance) || nearestPlayerDistance < 0.0
                    || Double.isNaN(nearestNestDistance) || nearestNestDistance < 0.0) {
                throw new IllegalArgumentException("Distances must be non-negative numbers");
            }
        }
    }

    public record Settings(
            boolean enabled,
            Set<String> allowedBiomes,
            int maxPerWorld,
            int maxPerChunk,
            double minPlayerDistance,
            double maxPlayerDistance,
            double minNestDistance,
            double dayChance,
            double nightChance
    ) {
        public Settings {
            if (allowedBiomes == null || allowedBiomes.isEmpty()) {
                throw new IllegalArgumentException("At least one allowed biome is required");
            }
            allowedBiomes = allowedBiomes.stream()
                    .map(value -> value.toUpperCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
            if (maxPerWorld < 1 || maxPerChunk < 1) {
                throw new IllegalArgumentException("Population limits must be positive");
            }
            if (!Double.isFinite(minPlayerDistance) || !Double.isFinite(maxPlayerDistance)
                    || minPlayerDistance < 0.0 || maxPlayerDistance <= minPlayerDistance
                    || !Double.isFinite(minNestDistance) || minNestDistance < 0.0) {
                throw new IllegalArgumentException("Invalid spawn distance settings");
            }
            validateChance(dayChance, "dayChance");
            validateChance(nightChance, "nightChance");
        }
    }

    public record Decision(boolean allowed, Rejection rejection) {
        public static Decision allow() { return new Decision(true, Rejection.NONE); }
        public static Decision reject(Rejection reason) { return new Decision(false, reason); }
    }

    public static Settings fromConfig(FileConfiguration config) {
        return new Settings(
                config.getBoolean("species.fire.spawning.enabled", false),
                Set.copyOf(config.getStringList("species.fire.spawning.allowed-biomes")),
                config.getInt("species.fire.spawning.max-per-world", 3),
                config.getInt("species.fire.spawning.max-per-chunk", 1),
                config.getDouble("species.fire.spawning.min-player-distance", 48.0),
                config.getDouble("species.fire.spawning.max-player-distance", 96.0),
                config.getDouble("species.fire.spawning.min-nest-distance", 256.0),
                config.getDouble("species.fire.spawning.day-chance", 0.03428571428571429),
                config.getDouble("species.fire.spawning.night-chance", 0.08)
        );
    }

    public static Decision evaluate(Candidate candidate, Settings settings, double chanceRoll) {
        if (!Double.isFinite(chanceRoll) || chanceRoll < 0.0 || chanceRoll >= 1.0) {
            throw new IllegalArgumentException("Chance roll must be in [0, 1)");
        }
        if (!settings.enabled()) return Decision.reject(Rejection.SPAWNING_DISABLED);
        if (!settings.allowedBiomes().contains(candidate.biome().toUpperCase(Locale.ROOT))) {
            return Decision.reject(Rejection.DISABLED_BIOME);
        }
        if (!candidate.safeLocation()) return Decision.reject(Rejection.UNSAFE_LOCATION);
        if (candidate.wildDragonsInWorld() >= settings.maxPerWorld()) {
            return Decision.reject(Rejection.WORLD_POPULATION_LIMIT);
        }
        if (candidate.wildDragonsInChunk() >= settings.maxPerChunk()) {
            return Decision.reject(Rejection.CHUNK_POPULATION_LIMIT);
        }
        if (candidate.nearestPlayerDistance() < settings.minPlayerDistance()) {
            return Decision.reject(Rejection.PLAYER_TOO_CLOSE);
        }
        if (candidate.nearestPlayerDistance() > settings.maxPlayerDistance()) {
            return Decision.reject(Rejection.PLAYER_TOO_FAR);
        }
        if (candidate.nearestNestDistance() < settings.minNestDistance()) {
            return Decision.reject(Rejection.NEST_TOO_CLOSE);
        }
        double chance = candidate.night() ? settings.nightChance() : settings.dayChance();
        if (chanceRoll >= chance) return Decision.reject(Rejection.CHANCE_ROLL_FAILED);
        return Decision.allow();
    }

    private static void validateChance(double chance, String name) {
        if (!Double.isFinite(chance) || chance < 0.0 || chance > 1.0) {
            throw new IllegalArgumentException(name + " must be between 0 and 1");
        }
    }
}
