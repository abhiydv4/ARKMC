package com.abhiydv.arkmc.dragon.fire;

import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.random.RandomGenerator;

/** Deterministic-shape loot roll; the caller supplies the random source for testability. */
public final class FireDragonLootTable {
    private FireDragonLootTable() {}

    public static Map<Material, Integer> roll(boolean enabled, boolean tamed,
                                               boolean allowTamedDrops, double fireHeartChance,
                                               RandomGenerator random) {
        if (random == null) throw new IllegalArgumentException("random is required");
        if (!Double.isFinite(fireHeartChance) || fireHeartChance < 0.0 || fireHeartChance > 1.0) {
            throw new IllegalArgumentException("fireHeartChance must be between 0 and 1");
        }
        if (!enabled || (tamed && !allowTamedDrops)) return Map.of();

        Map<Material, Integer> drops = new LinkedHashMap<>();
        drops.put(Material.PRISMARINE_SHARD, random.nextInt(4, 9)); // Fire Scales
        drops.put(Material.BONE, random.nextInt(1, 4));             // Fire Claws
        int fangs = random.nextInt(0, 3);
        if (fangs > 0) drops.put(Material.FLINT, fangs);            // Burning Fangs
        if (random.nextDouble() < fireHeartChance) drops.put(Material.BLAZE_ROD, 1); // Fire Heart
        return Map.copyOf(drops);
    }
}
