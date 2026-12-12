package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * Periodically searches only already-loaded chunks around online players.
 * Natural spawning remains opt-in and is additionally gated until nest support
 * is implemented, so the current placeholder entity cannot appear unexpectedly.
 */
public final class FireDragonSpawnManager {
    private static final int ATTEMPTS_PER_PLAYER = 4;
    private static final int CLEAR_RADIUS = 2;
    private static final int CLEAR_HEIGHT = 4;

    private final ARKMCPlugin plugin;
    private final FireDragonSpawner spawner;
    private BukkitTask task;

    public FireDragonSpawnManager(ARKMCPlugin plugin, FireDragonSpawner spawner) {
        this.plugin = plugin;
        this.spawner = spawner;
    }

    public void start() {
        stop();
        long intervalSeconds = Math.max(10L,
                plugin.getConfig().getLong("dragons.natural-spawning.spawn-attempt-interval-seconds", 90L));
        long intervalTicks = intervalSeconds * 20L;
        task = plugin.getServer().getScheduler().runTaskTimer(
                plugin, this::scanLoadedWorlds, intervalTicks, intervalTicks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void scanLoadedWorlds() {
        if (!plugin.getConfig().getBoolean("dragons.natural-spawning.enabled", false)
                || !plugin.getConfig().getBoolean("species.fire.spawning.enabled", false)
                || !plugin.getConfig().getBoolean("species.fire.spawning.nest-system-ready", false)) {
            return;
        }

        final FireDragonSpawnRules.Settings settings;
        final List<DragonIdentity> active;
        try {
            settings = FireDragonSpawnRules.fromConfig(plugin.getConfig());
            active = new ArrayList<>(plugin.getDragonRepository().findActive());
        } catch (RuntimeException | SQLException exception) {
            plugin.getLogger().log(Level.WARNING, "Fire Dragon spawn scan could not load settings or active dragons.", exception);
            return;
        }

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            World world = player.getWorld();
            for (int attempt = 0; attempt < ATTEMPTS_PER_PLAYER; attempt++) {
                Location candidate = chooseCandidate(player);
                if (candidate == null) continue;

                int chunkX = candidate.getBlockX() >> 4;
                int chunkZ = candidate.getBlockZ() >> 4;
                if (!world.isChunkLoaded(chunkX, chunkZ)) continue;

                double nearestPlayerDistance = nearestPlayerDistance(world, candidate);
                final double nearestNestDistance;
                try {
                    nearestNestDistance = plugin.getFireDragonNestRepository().nearestDistance(
                            world.getUID(), candidate.getX(), candidate.getY(), candidate.getZ());
                } catch (SQLException exception) {
                    plugin.getLogger().log(Level.WARNING,
                            "Could not check Fire Dragon nest spacing; skipping this spawn candidate.", exception);
                    continue;
                }
                int worldCount = countWildFireDragons(active, world, null, null);
                int chunkCount = countWildFireDragons(active, world, chunkX, chunkZ);
                boolean night = world.getTime() >= 13000L && world.getTime() < 23000L;
                String biome = world.getBiome(candidate).name();

                FireDragonSpawnRules.Candidate ruleCandidate = new FireDragonSpawnRules.Candidate(
                        biome, worldCount, chunkCount, nearestPlayerDistance,
                        nearestNestDistance, isSafeDragonSpace(candidate), night);
                FireDragonSpawnRules.Decision decision = FireDragonSpawnRules.evaluate(
                        ruleCandidate, settings, ThreadLocalRandom.current().nextDouble());
                if (!decision.allowed()) continue;

                try {
                    DragonIdentity spawned = spawner.spawnPrototype(candidate, 1);
                    active.add(spawned);
                    plugin.getLogger().info("Spawned Fire Dragon prototype " + spawned.dragonId()
                            + " in " + world.getName() + " at "
                            + candidate.getBlockX() + ", " + candidate.getBlockY() + ", " + candidate.getBlockZ());
                    break;
                } catch (SQLException | IllegalArgumentException exception) {
                    plugin.getLogger().log(Level.WARNING, "Could not spawn a Fire Dragon at "
                            + candidate.getBlockX() + ", " + candidate.getBlockY() + ", " + candidate.getBlockZ(), exception);
                }
            }
        }
    }

    private Location chooseCandidate(Player player) {
        World world = player.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble(0.0, Math.PI * 2.0);
        double minDistance = plugin.getConfig().getDouble("species.fire.spawning.min-player-distance", 48.0);
        double maxDistance = plugin.getConfig().getDouble("species.fire.spawning.max-player-distance", 96.0);
        double distance = random.nextDouble(minDistance, maxDistance);
        int x = player.getLocation().getBlockX() + (int) Math.round(Math.cos(angle) * distance);
        int z = player.getLocation().getBlockZ() + (int) Math.round(Math.sin(angle) * distance);

        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        if (!world.isChunkLoaded(chunkX, chunkZ)) return null;

        Block surface = world.getHighestBlockAt(x, z);
        int y = surface.getY() + 1;
        if (y < world.getMinHeight() || y + CLEAR_HEIGHT >= world.getMaxHeight()) return null;
        Location location = new Location(world, x + 0.5, y, z + 0.5);
        if (!world.getWorldBorder().isInside(location)) return null;
        return isSafeDragonSpace(location) ? location : null;
    }

    private boolean isSafeDragonSpace(Location location) {
        World world = location.getWorld();
        if (world == null || !world.getWorldBorder().isInside(location)) return false;
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        if (y <= world.getMinHeight() || y + CLEAR_HEIGHT >= world.getMaxHeight()) return false;

        Block floor = world.getBlockAt(x, y - 1, z);
        if (!floor.getType().isSolid() || isHazard(floor.getType())) return false;

        for (int dx = -CLEAR_RADIUS; dx <= CLEAR_RADIUS; dx++) {
            for (int dz = -CLEAR_RADIUS; dz <= CLEAR_RADIUS; dz++) {
                for (int dy = 0; dy < CLEAR_HEIGHT; dy++) {
                    Block block = world.getBlockAt(x + dx, y + dy, z + dz);
                    Material type = block.getType();
                    if (!block.isPassable() || isHazard(type)) return false;
                }
            }
        }
        return true;
    }

    private boolean isHazard(Material material) {
        return material == Material.LAVA || material == Material.FIRE || material == Material.SOUL_FIRE
                || material == Material.MAGMA_BLOCK || material == Material.CACTUS
                || material == Material.POWDER_SNOW || material == Material.CAMPFIRE
                || material == Material.SOUL_CAMPFIRE;
    }

    private double nearestPlayerDistance(World world, Location location) {
        double nearest = Double.POSITIVE_INFINITY;
        for (Player online : world.getPlayers()) {
            nearest = Math.min(nearest, online.getLocation().distance(location));
        }
        return nearest;
    }

    private int countWildFireDragons(List<DragonIdentity> active, World world, Integer chunkX, Integer chunkZ) {
        int count = 0;
        for (DragonIdentity dragon : active) {
            if (dragon.species() != DragonSpecies.FIRE || dragon.tameState() != DragonTameState.WILD
                    || !dragon.worldId().equals(world.getUID())) continue;
            if (chunkX != null && (((int) Math.floor(dragon.x())) >> 4) != chunkX) continue;
            if (chunkZ != null && (((int) Math.floor(dragon.z())) >> 4) != chunkZ) continue;
            count++;
        }
        return count;
    }
}
