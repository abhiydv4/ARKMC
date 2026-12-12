package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.dragon.DragonStats;
import org.bukkit.configuration.file.FileConfiguration;

/** Fire Dragon's level-scaled combat and movement stats. */
public final class FireDragonStats {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 50;
    private FireDragonStats() {}

    public static DragonStats forLevel(int level) { return forLevel(level, null); }

    public static DragonStats forLevel(int level, FileConfiguration config) {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Fire Dragon level must be between 1 and 50");
        }
        int offset = level - MIN_LEVEL;
        return new DragonStats(
                value(config, "max-health", 180.0, 10.0, offset),
                value(config, "armor", 8.0, 10.0 / 49.0, offset),
                value(config, "bite-damage", 12.0, 0.5, offset),
                value(config, "claw-damage", 16.0, 0.6, offset),
                value(config, "tail-damage", 20.0, 0.6, offset),
                value(config, "ground-speed", 0.25, 0.07 / 49.0, offset),
                value(config, "flight-speed", 0.30, 0.12 / 49.0, offset),
                value(config, "stamina", 100.0, 2.0, offset),
                value(config, "torpor", 100.0, 2.0, offset));
    }

    private static double value(FileConfiguration config, String key, double base, double perLevel, int offset) {
        double configuredBase = config == null ? base : config.getDouble("species.fire.stats." + key, base);
        double configured = configuredBase + perLevel * offset;
        if (config == null) return configured;
        String path = "species.fire.stats." + key;
        boolean mustBePositive = key.equals("max-health") || key.equals("ground-speed")
                || key.equals("flight-speed") || key.equals("stamina") || key.equals("torpor");
        if (!Double.isFinite(configured) || configured < 0.0 || (mustBePositive && configured == 0.0)) {
            throw new IllegalArgumentException("Invalid Fire Dragon stat at " + path);
        }
        return configured;
    }
}
