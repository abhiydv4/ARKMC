package com.abhiydv.arkmc.dragon.fire;

import org.bukkit.Material;

import java.util.List;

/** Small deterministic scorched-stone footprint. Offsets are relative to the nest center. */
public final class FireDragonNestBlueprint {
    private FireDragonNestBlueprint() {}

    public record Placement(int x, int z, Material material) {}

    private static final List<Placement> PLACEMENTS = List.of(
            new Placement(0, 0, Material.MAGMA_BLOCK),
            new Placement(0, -1, Material.BLACKSTONE),
            new Placement(1, -1, Material.BASALT),
            new Placement(1, 0, Material.BLACKSTONE),
            new Placement(1, 1, Material.BASALT),
            new Placement(0, 1, Material.BLACKSTONE),
            new Placement(-1, 1, Material.BASALT),
            new Placement(-1, 0, Material.BLACKSTONE),
            new Placement(-1, -1, Material.BASALT),
            new Placement(0, -2, Material.BLACKSTONE),
            new Placement(2, 0, Material.BLACKSTONE),
            new Placement(0, 2, Material.BLACKSTONE),
            new Placement(-2, 0, Material.BLACKSTONE)
    );

    public static List<Placement> placements() {
        return PLACEMENTS;
    }
}
