package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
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
                    if (previous == null || previous.tameState().name().equals("DEAD")) continue;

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
}
