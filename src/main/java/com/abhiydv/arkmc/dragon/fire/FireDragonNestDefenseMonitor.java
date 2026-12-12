package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;
import com.abhiydv.arkmc.storage.FireDragonNestRepository;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Connects nest-defense decisions to nearby players. This monitor only issues
 * escalating warnings; it deliberately does not pretend the placeholder dragon
 * can attack or navigate while its native AI is disabled.
 */
public final class FireDragonNestDefenseMonitor {
    private static final long SCAN_INTERVAL_TICKS = 20L;
    private static final long MESSAGE_COOLDOWN_TICKS = 200L;

    private final ARKMCPlugin plugin;
    private final FireDragonNestRepository nests;
    private final Map<String, Long> lastMessageTick = new HashMap<>();
    private BukkitTask task;
    private long currentTick;

    public FireDragonNestDefenseMonitor(ARKMCPlugin plugin, FireDragonNestRepository nests) {
        this.plugin = plugin;
        this.nests = nests;
    }

    public void start() {
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(
                plugin, this::scan, SCAN_INTERVAL_TICKS, SCAN_INTERVAL_TICKS);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        lastMessageTick.clear();
        currentTick = 0L;
    }

    private void scan() {
        currentTick += SCAN_INTERVAL_TICKS;
        final List<DragonIdentity> dragons;
        final List<FireDragonNest> savedNests;
        try {
            dragons = plugin.getDragonRepository().findActive();
            savedNests = nests.findAll();
        } catch (SQLException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Fire Dragon nest-defense scan skipped because SQLite could not be read.", exception);
            return;
        }

        for (DragonIdentity dragon : dragons) {
            if (dragon.species() != DragonSpecies.FIRE || dragon.tameState() != DragonTameState.WILD) {
                continue;
            }
            World world = plugin.getServer().getWorld(dragon.worldId());
            if (world == null) continue;

            FireDragonNest nearestNest = nearestNestForDragon(dragon, savedNests);
            if (nearestNest == null) continue;

            for (Player player : world.getPlayers()) {
                if (dragon.ownerId() != null && dragon.ownerId().equals(player.getUniqueId())) continue;

                double distance = distance(
                        nearestNest.x(), nearestNest.y(), nearestNest.z(),
                        player.getLocation().getX(), player.getLocation().getY(), player.getLocation().getZ());
                FireDragonNestDefensePolicy.Response response =
                        FireDragonNestDefensePolicy.evaluate(distance);
                if (response == FireDragonNestDefensePolicy.Response.IGNORE) continue;

                notifyIfDue(player, nearestNest, response);
            }
        }

        // Bound memory use when players visit many different nests over time.
        if (lastMessageTick.size() > 4096) {
            lastMessageTick.entrySet().removeIf(entry ->
                    currentTick - entry.getValue() > MESSAGE_COOLDOWN_TICKS * 3);
        }
    }

    private FireDragonNest nearestNestForDragon(DragonIdentity dragon, List<FireDragonNest> savedNests) {
        FireDragonNest nearest = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (FireDragonNest nest : savedNests) {
            if (!nest.worldId().equals(dragon.worldId())) continue;
            double distance = distance(nest.x(), nest.y(), nest.z(), dragon.x(), dragon.y(), dragon.z());
            if (distance <= FireDragonNestDefensePolicy.WARNING_RADIUS && distance < nearestDistance) {
                nearest = nest;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private void notifyIfDue(Player player, FireDragonNest nest,
                             FireDragonNestDefensePolicy.Response response) {
        String key = nest.nestId() + ":" + player.getUniqueId();
        Long last = lastMessageTick.get(key);
        if (last != null && currentTick - last < MESSAGE_COOLDOWN_TICKS) return;

        String message = switch (response) {
            case WARN -> ChatColor.GOLD + "You are entering a Fire Dragon's nesting territory.";
            case DEFEND -> ChatColor.RED + "A Fire Dragon is defending its nest. Move away!";
            case EGG_CRITICAL -> ChatColor.DARK_RED + "You are dangerously close to a Fire Dragon egg!";
            case IGNORE -> null;
        };
        if (message != null) {
            player.sendMessage(message);
            lastMessageTick.put(key, currentTick);
        }
    }

    private static double distance(double x1, double y1, double z1,
                                   double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
