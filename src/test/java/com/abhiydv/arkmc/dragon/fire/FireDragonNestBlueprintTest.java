package com.abhiydv.arkmc.dragon.fire;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonNestBlueprintTest {
    @Test
    void blueprintHasUniqueOffsetsAndCentralMagmaCore() {
        var placements = FireDragonNestBlueprint.placements();
        Set<String> offsets = new HashSet<>();
        for (var placement : placements) {
            assertTrue(offsets.add(placement.x() + ":" + placement.z()));
        }
        assertEquals(13, placements.size());
        assertEquals(new FireDragonNestBlueprint.Placement(0, 0, Material.MAGMA_BLOCK),
                placements.get(0));
    }

    @Test
    void blueprintStaysWithinFiveByFiveFootprintAndUsesExpectedMaterials() {
        for (var placement : FireDragonNestBlueprint.placements()) {
            assertTrue(Math.abs(placement.x()) <= 2);
            assertTrue(Math.abs(placement.z()) <= 2);
            assertTrue(placement.material() == Material.MAGMA_BLOCK
                    || placement.material() == Material.BLACKSTONE
                    || placement.material() == Material.BASALT);
        }
    }

    @Test
    void naturalSurfacePolicyRejectsPlayerBuildAndHazardMaterials() {
        assertTrue(FireDragonNestGenerator.isNaturalSurface(Material.NETHERRACK));
        assertTrue(FireDragonNestGenerator.isNaturalSurface(Material.GRASS_BLOCK));
        assertFalse(FireDragonNestGenerator.isNaturalSurface(Material.OAK_PLANKS));
        assertFalse(FireDragonNestGenerator.isNaturalSurface(Material.CHEST));
        assertFalse(FireDragonNestGenerator.isNaturalSurface(Material.LAVA));
        assertFalse(FireDragonNestGenerator.isNaturalSurface(Material.WATER));
    }
}
