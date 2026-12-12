package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;
import com.abhiydv.arkmc.storage.FireDragonNestRepository;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Executes close-range nest-defense strikes for the current Fire Dragon prototype.
 * It does not navigate or fly; targets must already be within configured strike range.
 */
public final class FireDragonNestCombatController {
    private static final long SCAN_INTERVAL_TICKS = 20L;
    private final ARKMCPlugin plugin;
    private final FireDragonNestRepository nests;
    private final NamespacedKey dragonIdKey;
    private final NamespacedKey speciesKey;
    private final Map<String, Long> lastStrikeTick = new HashMap<>();
    private BukkitTask task;
    private long currentTick;

    public FireDragonNestCombatController(ARKMCPlugin plugin, FireDragonNestRepository nests) {
        this.plugin = plugin;
        this.nests = nests;
        this.dragonIdKey = new NamespacedKey(plugin, "dragon_id");
        this.speciesKey = new NamespacedKey(plugin, "dragon_species");
    }

    public void start() {
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::scan, SCAN_INTERVAL_TICKS, SCAN_INTERVAL_TICKS);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        lastStrikeTick.clear();
        currentTick = 0L;
    }

    private void scan() {
        currentTick += SCAN_INTERVAL_TICKS;
        try {
            List<FireDragonNest> savedNests = nests.findAll();
            for (World world : plugin.getServer().getWorlds()) {
                for (Entity entity : world.getEntities()) {
                    if (!(entity instanceof EnderDragon dragon) || !isFireDragon(dragon)) continue;
                    UUID dragonId = dragonId(dragon);
                    if (dragonId == null) continue;
                    DragonIdentity identity = plugin.getDragonRepository().findById(dragonId);
                    if (identity == null || identity.species() != DragonSpecies.FIRE
                            || identity.tameState() != DragonTameState.WILD) continue;

                    FireDragonNest nest = nearestNest(dragon, savedNests);
                    if (nest == null) continue;
                    double maxHealth = dragon.getMaxHealth();
                    if (maxHealth <= 0.0) continue;
                    double healthFraction = Math.max(0.0, Math.min(1.0, dragon.getHealth() / maxHealth));

                    for (Player player : world.getPlayers()) {
                        if (identity.ownerId() != null && identity.ownerId().equals(player.getUniqueId())) continue;
                        double nestDistance = distance(nest.x(), nest.y(), nest.z(),
                                player.getLocation().getX(), player.getLocation().getY(), player.getLocation().getZ());
                        FireDragonNestDefensePolicy.Response response = FireDragonNestDefensePolicy.evaluate(nestDistance);
                        if (response == FireDragonNestDefensePolicy.Response.IGNORE) continue;

                        double dragonDistance = dragon.getLocation().distance(player.getLocation());
                        FireDragonThreatAssessment.Decision decision = FireDragonThreatAssessment.evaluate(
                                true, true, false, false, dragon.hasLineOfSight(player), healthFraction, response);
                        double strikeRange = plugin.getConfig().getDouble("species.fire.combat.strike-range-blocks", 5.0);
                        if (!FireDragonCombatRules.canStrike(decision, dragonDistance, strikeRange)) continue;

                        String key = dragonId + ":" + player.getUniqueId();
                        long cooldown = Math.max(20L, plugin.getConfig().getLong("species.fire.combat.strike-cooldown-ticks", 60L));
                        Long last = lastStrikeTick.get(key);
                        if (last != null && currentTick - last < cooldown) continue;

                        double damage = plugin.getConfig().getDouble("species.fire.combat.strike-damage", 6.0);
                        if (!Double.isFinite(damage) || damage <= 0.0) continue;
                        player.damage(damage, dragon);
                        lastStrikeTick.put(key, currentTick);
                    }
                }
            }
            if (lastStrikeTick.size() > 4096) {
                lastStrikeTick.entrySet().removeIf(entry -> currentTick - entry.getValue() > 1200L);
            }
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Fire Dragon nest-combat scan skipped because its state could not be read safely.", exception);
        }
    }

    private boolean isFireDragon(EnderDragon dragon) {
        return DragonSpecies.FIRE.id().equals(
                dragon.getPersistentDataContainer().get(speciesKey, PersistentDataType.STRING));
    }

    private UUID dragonId(EnderDragon dragon) {
        String value = dragon.getPersistentDataContainer().get(dragonIdKey, PersistentDataType.STRING);
        if (value == null) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private FireDragonNest nearestNest(EnderDragon dragon, List<FireDragonNest> savedNests) {
        FireDragonNest nearest = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (FireDragonNest nest : savedNests) {
            if (!nest.worldId().equals(dragon.getWorld().getUID())) continue;
            double distance = distance(nest.x(), nest.y(), nest.z(),
                    dragon.getLocation().getX(), dragon.getLocation().getY(), dragon.getLocation().getZ());
            if (distance <= FireDragonNestDefensePolicy.WARNING_RADIUS && distance < nearestDistance) {
                nearest = nest;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static double distance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
