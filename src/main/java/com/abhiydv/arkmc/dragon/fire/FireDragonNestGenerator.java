package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.storage.FireDragonNestRepository;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Places a conservative nest footprint over natural surface blocks only.
 * This deliberately avoids claiming compatibility with third-party claim plugins.
 */
public final class FireDragonNestGenerator {
    private final ARKMCPlugin plugin;
    private final FireDragonNestRepository repository;

    private record Change(Block block, BlockState original, Material replacement) {}

    public FireDragonNestGenerator(ARKMCPlugin plugin, FireDragonNestRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    public FireDragonNest generate(Location requestedCenter) throws SQLException {
        if (!plugin.getConfig().getBoolean("species.fire.nests.enabled", false)) {
            throw new IllegalArgumentException("Fire Dragon nest generation is disabled in config.yml.");
        }
        if (requestedCenter == null || requestedCenter.getWorld() == null) {
            throw new IllegalArgumentException("A valid world location is required.");
        }

        World world = requestedCenter.getWorld();
        int centerX = requestedCenter.getBlockX();
        int centerZ = requestedCenter.getBlockZ();
        if (repository.countInWorld(world.getUID())
                >= plugin.getConfig().getInt("species.fire.nests.max-per-world", 8)) {
            throw new IllegalArgumentException("This world has reached its Fire Dragon nest limit.");
        }

        double minSpacing = plugin.getConfig().getDouble("species.fire.nests.min-spacing-blocks", 256.0);
        double radius = plugin.getConfig().getDouble("species.fire.nests.protection-radius-blocks", 24.0);
        List<Change> changes = new ArrayList<>();
        int centerY = Integer.MIN_VALUE;

        for (FireDragonNestBlueprint.Placement placement : FireDragonNestBlueprint.placements()) {
            int x = centerX + placement.x();
            int z = centerZ + placement.z();
            int chunkX = x >> 4;
            int chunkZ = z >> 4;
            if (!world.isChunkLoaded(chunkX, chunkZ)) {
                throw new IllegalArgumentException("Nest placement cannot load chunks. Keep the whole area loaded.");
            }
            Block surface = world.getHighestBlockAt(x, z);
            if (!world.getWorldBorder().isInside(surface.getLocation())) {
                throw new IllegalArgumentException("Nest placement is outside the world border.");
            }
            if (!isNaturalSurface(surface.getType()) || surface.getState() instanceof TileState) {
                throw new IllegalArgumentException("Nest placement found a non-natural or protected-looking block at "
                        + x + ", " + surface.getY() + ", " + z + ". No blocks were changed.");
            }
            if (centerY == Integer.MIN_VALUE) centerY = surface.getY();
            if (Math.abs(surface.getY() - centerY) > 2) {
                throw new IllegalArgumentException("Nest terrain is too uneven. No blocks were changed.");
            }
            changes.add(new Change(surface, surface.getState(), placement.material()));
        }

        if (repository.nearestDistance(world.getUID(), centerX + 0.5, centerY + 0.5, centerZ + 0.5) < minSpacing) {
            throw new IllegalArgumentException("Another Fire Dragon nest is too close.");
        }

        UUID nestId = UUID.randomUUID();
        FireDragonNest nest = new FireDragonNest(
                nestId, world.getUID(), centerX + 0.5, centerY + 0.5, centerZ + 0.5, radius, null);

        try {
            for (Change change : changes) {
                change.block().setType(change.replacement(), false);
            }
            if (!repository.createIfSpaced(nest, minSpacing)) {
                rollback(changes);
                throw new IllegalArgumentException("Another Fire Dragon nest was created too close to this location.");
            }
            return nest;
        } catch (SQLException | RuntimeException exception) {
            rollback(changes);
            throw exception;
        }
    }

    private void rollback(List<Change> changes) {
        for (int i = changes.size() - 1; i >= 0; i--) {
            Change change = changes.get(i);
            change.original().update(true, false);
        }
    }

    /** Only natural terrain is eligible; player-built blocks and tile entities are never overwritten. */
    public static boolean isNaturalSurface(Material material) {
        return switch (material) {
            case STONE, DEEPSLATE, ANDESITE, DIORITE, GRANITE, TUFF, CALCITE,
                    DIRT, COARSE_DIRT, ROOTED_DIRT, GRASS_BLOCK, PODZOL, MYCELIUM,
                    SAND, RED_SAND, GRAVEL, CLAY, TERRACOTTA,
                    NETHERRACK, BASALT, SMOOTH_BASALT, BLACKSTONE, SOUL_SAND, SOUL_SOIL -> true;
            default -> false;
        };
    }
}
