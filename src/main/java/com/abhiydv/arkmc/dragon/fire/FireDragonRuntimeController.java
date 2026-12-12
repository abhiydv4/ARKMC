package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonBehavior;
import com.abhiydv.arkmc.dragon.DragonTameState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Synchronizes loaded Fire Dragon prototype entities with their durable SQLite identity.
 * It intentionally does not enable vanilla Ender Dragon AI or perform combat.
 */
public final class FireDragonRuntimeController {
    private static final long INTERVAL_TICKS = 100L;

    private final ARKMCPlugin plugin;
    private final NamespacedKey dragonIdKey;
    private final NamespacedKey speciesKey;
    private final Map<UUID, DragonIdentity> identities = new HashMap<>();
    private BukkitTask task;

    public FireDragonRuntimeController(ARKMCPlugin plugin) {
        this.plugin = plugin;
        this.dragonIdKey = new NamespacedKey(plugin, "dragon_id");
        this.speciesKey = new NamespacedKey(plugin, "dragon_species");
    }

    public void start() {
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::synchronize, INTERVAL_TICKS, INTERVAL_TICKS);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        identities.clear();
    }

    private void synchronize() {
        try {
            List<DragonIdentity> active = plugin.getDragonRepository().findActive();
            identities.clear();
            for (DragonIdentity identity : active) {
                if (identity.species() == DragonSpecies.FIRE) identities.put(identity.dragonId(), identity);
            }

            for (World world : plugin.getServer().getWorlds()) {
                for (Entity entity : world.getEntities()) {
                    if (!(entity instanceof EnderDragon dragon)) continue;
                    String idText = dragon.getPersistentDataContainer().get(dragonIdKey, PersistentDataType.STRING);
                    String species = dragon.getPersistentDataContainer().get(speciesKey, PersistentDataType.STRING);
                    if (idText == null || !DragonSpecies.FIRE.id().equals(species)) continue;

                    UUID id;
                    try {
                        id = UUID.fromString(idText);
                    } catch (IllegalArgumentException invalidId) {
                        plugin.getLogger().warning("Ignoring Fire Dragon prototype with invalid dragon_id PDC: " + idText);
                        continue;
                    }
                    DragonIdentity previous = identities.get(id);
                    if (previous == null || previous.tameState() == DragonTameState.DEAD) continue;
                    if (previous.tameState() == DragonTameState.TAMED && previous.behavior() == DragonBehavior.FOLLOW && previous.ownerId() != null) {
                        followOwnerSafely(dragon, previous.ownerId());
                    }
                    var location = dragon.getLocation();
                    double maxHealth = dragon.getMaxHealth();
                    double health = Math.min(dragon.getHealth(), maxHealth);
                    if (!changed(previous, location.getX(), location.getY(), location.getZ(), health, maxHealth)) continue;

                    DragonIdentity updated = new DragonIdentity(
                            previous.dragonId(), previous.species(), world.getUID(),
                            location.getX(), location.getY(), location.getZ(),
                            previous.ownerId(), previous.customName(), previous.level(),
                            health, maxHealth, previous.tameState(), previous.behavior());
                    plugin.getDragonRepository().save(updated);
                    identities.put(id, updated);
                }
            }
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Fire Dragon runtime synchronization skipped; saved identity remains unchanged.", exception);
        }
    }

    private static boolean changed(DragonIdentity previous, double x, double y, double z,
                                   double health, double maxHealth) {
        return Math.abs(previous.x() - x) > 0.25
                || Math.abs(previous.y() - y) > 0.25
                || Math.abs(previous.z() - z) > 0.25
                || Math.abs(previous.health() - health) > 0.01
                || Math.abs(previous.maxHealth() - maxHealth) > 0.01;
    }
    /** Moves a prototype in small steps only in the owner loaded world. */
    private void followOwnerSafely(EnderDragon dragon, UUID ownerId) {
        Player owner = plugin.getServer().getPlayer(ownerId);
        if (owner == null || !owner.isOnline() || owner.getWorld() != dragon.getWorld()) return;
        Location current = dragon.getLocation();
        Location ownerLocation = owner.getLocation();
        double distanceSquared = current.distanceSquared(ownerLocation);
        if (distanceSquared < 36.0 || distanceSquared > 4096.0) return;
        Vector direction = ownerLocation.toVector().subtract(current.toVector());
        direction.setY(0);
        if (direction.lengthSquared() < 0.0001) return;
        direction.normalize().multiply(1.25);
        Location destination = current.clone().add(direction);
        destination.setYaw(current.getYaw());
        destination.setPitch(current.getPitch());
        if (isSafeLoadedDestination(destination)) dragon.teleport(destination);
    }

    private boolean isSafeLoadedDestination(Location destination) {
        World world = destination.getWorld();
        if (world == null || !world.getWorldBorder().isInside(destination)) return false;
        int chunkX = destination.getBlockX() >> 4;
        int chunkZ = destination.getBlockZ() >> 4;
        if (!world.isChunkLoaded(chunkX, chunkZ)) return false;
        int x = destination.getBlockX(), y = destination.getBlockY(), z = destination.getBlockZ();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = 0; dy <= 2; dy++) {
            Block block = world.getBlockAt(x + dx, y + dy, z + dz);
            if (!block.isPassable() || block.isLiquid()) return false;
            Material type = block.getType();
            if (type == Material.FIRE || type == Material.SOUL_FIRE || type == Material.CACTUS
                    || type == Material.MAGMA_BLOCK || type == Material.CAMPFIRE
                    || type == Material.SOUL_CAMPFIRE || type == Material.POWDER_SNOW) return false;
        }
        Block floor = world.getBlockAt(x, y - 1, z);
        return floor.getType().isSolid() && !floor.isLiquid();
    }
}
