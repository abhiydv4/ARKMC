package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.storage.FireDragonEggRepository;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.sql.SQLException;
import java.util.logging.Level;

/** Main-thread incubation service. Cold conditions pause progress without resetting it. */
public final class FireDragonEggIncubator {
    private final ARKMCPlugin plugin;
    private final FireDragonEggRepository repository;
    private int taskId = -1;

    public FireDragonEggIncubator(ARKMCPlugin plugin) {
        this.plugin = plugin;
        this.repository = plugin.getFireDragonEggRepository();
    }

    public void start() {
        stop();
        if (!plugin.getConfig().getBoolean("species.fire.eggs.incubation.enabled", true)) {
            plugin.getLogger().info("Fire Dragon egg incubation is disabled by config.");
            return;
        }
        taskId = plugin.getServer().getScheduler().scheduleSyncRepeatingTask(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (taskId >= 0) {
            plugin.getServer().getScheduler().cancelTask(taskId);
            taskId = -1;
        }
    }

    private void tick() {
        int durationMinutes = Math.max(1,
                plugin.getConfig().getInt("species.fire.eggs.incubation.duration-minutes", 20));
        int heatRadius = Math.max(1,
                plugin.getConfig().getInt("species.fire.eggs.incubation.heat-radius-blocks", 4));
        try {
            for (FireDragonEgg egg : repository.findPlacedEggs()) {
                World world = plugin.getServer().getWorld(egg.worldId());
                if (world == null) continue;
                int x = egg.x().intValue(), y = egg.y().intValue(), z = egg.z().intValue();
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                Block eggBlock = world.getBlockAt(x, y, z);
                if (eggBlock.getType() != Material.DRAGON_EGG) continue;
                if (egg.incubationProgress() >= 1.0) continue;
                if (!isWarm(world, eggBlock.getLocation(), heatRadius)) continue;

                if (egg.state() == FireDragonEggState.PLACED
                        && !repository.transition(egg.eggId(), FireDragonEggState.PLACED,
                        FireDragonEggState.INCUBATING, world.getUID(), (double) x, (double) y, (double) z)) {
                    continue;
                }
                double next = FireDragonEggIncubation.progressAfter(
                        egg.incubationProgress(), 1L, durationMinutes);
                if (repository.updateIncubationProgress(egg.eggId(), next) && next >= 1.0) {
                    Location center = eggBlock.getLocation().add(0.5, 0.5, 0.5);
                    world.spawnParticle(Particle.FLAME, center, 24, 0.35, 0.25, 0.35, 0.01);
                    plugin.getLogger().info("Fire Dragon Egg " + egg.eggId()
                            + " has completed incubation and is ready for the hatchling stage.");
                }
            }
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE, "Fire Dragon egg incubation tick failed", exception);
        }
    }

    private boolean isWarm(World world, Location center, int radius) {
        if (FireDragonEggTemperature.isWarm(world.getEnvironment() == World.Environment.NETHER, false)) {
            return true;
        }
        int cx = center.getBlockX(), cy = center.getBlockY(), cz = center.getBlockZ();
        for (int chunkX = (cx - radius) >> 4; chunkX <= (cx + radius) >> 4; chunkX++) {
            for (int chunkZ = (cz - radius) >> 4; chunkZ <= (cz + radius) >> 4; chunkZ++) {
                if (!world.isChunkLoaded(chunkX, chunkZ)) return false;
            }
        }
        int verticalRadius = Math.max(1, radius / 2);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -verticalRadius; dy <= verticalRadius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz + dy * dy > radius * radius) continue;
                    Material type = world.getBlockAt(cx + dx, cy + dy, cz + dz).getType();
                    if (isHeatSource(type)) return true;
                }
            }
        }
        return false;
    }

    private boolean isHeatSource(Material material) {
        return switch (material) {
            case MAGMA_BLOCK, LAVA, FIRE, SOUL_FIRE, CAMPFIRE, SOUL_CAMPFIRE -> true;
            default -> false;
        };
    }
}
