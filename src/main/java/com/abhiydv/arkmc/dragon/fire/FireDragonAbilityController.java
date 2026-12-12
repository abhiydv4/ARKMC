package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;
import com.abhiydv.arkmc.storage.FireDragonNestRepository;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Prototype ability executor for tagged wild Fire Dragons guarding persisted nests.
 * The native EnderDragon placeholder remains stationary; abilities trigger only
 * against players already inside the configured ranges.
 */
public final class FireDragonAbilityController {
    private static final long SCAN_TICKS = 20L;
    private final ARKMCPlugin plugin;
    private final FireDragonNestRepository nests;
    private final NamespacedKey dragonIdKey;
    private final NamespacedKey speciesKey;
    private final Map<String, Long> cooldowns = new HashMap<>();
    private BukkitTask task;
    private long tick;

    public FireDragonAbilityController(ARKMCPlugin plugin, FireDragonNestRepository nests) {
        this.plugin = plugin;
        this.nests = nests;
        dragonIdKey = new NamespacedKey(plugin, "dragon_id");
        speciesKey = new NamespacedKey(plugin, "dragon_species");
    }

    public void start() {
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::scan, SCAN_TICKS, SCAN_TICKS);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        cooldowns.clear();
        tick = 0L;
    }

    private void scan() {
        tick += SCAN_TICKS;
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
                    Player target = nearestIntruder(dragon, nest, world);
                    if (target == null) continue;
                    double distance = dragon.getLocation().distance(target.getLocation());
                    if (distance <= plugin.getConfig().getDouble("species.fire.abilities.breath.range", 12.0)
                            && inCone(dragon, target, 0.70)
                            && ready(dragonId, "breath", "species.fire.abilities.breath.cooldown-ticks", 200L)) {
                        fireBreath(dragon, target);
                        continue;
                    }
                    if (distance <= plugin.getConfig().getDouble("species.fire.abilities.fireball.range", 20.0)
                            && dragon.hasLineOfSight(target)
                            && ready(dragonId, "fireball", "species.fire.abilities.fireball.cooldown-ticks", 320L)) {
                        fireball(dragon, target);
                        continue;
                    }
                    double roarRadius = plugin.getConfig().getDouble("species.fire.abilities.roar.radius", 6.0);
                    if (distance <= roarRadius
                            && ready(dragonId, "roar", "species.fire.abilities.roar.cooldown-ticks", 600L)) {
                        emberRoar(dragon, world, roarRadius);
                    }
                }
            }
            if (cooldowns.size() > 4096) cooldowns.entrySet().removeIf(e -> tick - e.getValue() > 2400L);
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING, "Fire Dragon ability scan skipped safely.", exception);
        }
    }

    private Player nearestIntruder(EnderDragon dragon, FireDragonNest nest, World world) {
        Player nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (Player player : world.getPlayers()) {
            double nestDistance = distance(nest.x(), nest.y(), nest.z(), player.getLocation().getX(),
                    player.getLocation().getY(), player.getLocation().getZ());
            if (FireDragonNestDefensePolicy.evaluate(nestDistance) == FireDragonNestDefensePolicy.Response.IGNORE) continue;
            double dragonDistance = dragon.getLocation().distance(player.getLocation());
            if (dragonDistance < best && dragon.hasLineOfSight(player)) {
                best = dragonDistance;
                nearest = player;
            }
        }
        return nearest;
    }

    private void fireBreath(EnderDragon dragon, Player target) {
        double range = plugin.getConfig().getDouble("species.fire.abilities.breath.range", 12.0);
        double damage = safeDamage("species.fire.abilities.breath.damage", 10.0);
        Vector forward = dragon.getLocation().getDirection().normalize();
        Location origin = dragon.getEyeLocation();
        Vector toTarget = target.getEyeLocation().toVector().subtract(origin.toVector());
        if (toTarget.lengthSquared() == 0.0) return;
        Vector direction = toTarget.clone().normalize();
        if (!FireDragonAbilityRules.inForwardCone(forward.dot(direction), 0.70)
                || origin.distance(target.getEyeLocation()) > range) return;
        World world = dragon.getWorld();
        for (double step = 1.0; step <= range; step += 1.0) {
            Location point = origin.clone().add(forward.clone().multiply(step));
            world.spawnParticle(Particle.FLAME, point, 5, 0.25, 0.25, 0.25, 0.01);
            world.spawnParticle(Particle.SMOKE, point, 2, 0.15, 0.15, 0.15, 0.005);
        }
        target.damage(damage, dragon);
        target.setFireTicks(Math.max(target.getFireTicks(), 60));
        world.playSound(origin, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.65f);
    }

    private void fireball(EnderDragon dragon, Player target) {
        Location origin = dragon.getEyeLocation().add(dragon.getLocation().getDirection().multiply(2.0));
        Vector direction = target.getEyeLocation().toVector().subtract(origin.toVector());
        if (direction.lengthSquared() == 0.0) return;
        SmallFireball projectile = dragon.getWorld().spawn(origin, SmallFireball.class);
        projectile.setShooter(dragon);
        projectile.setDirection(direction.normalize());
        projectile.setIsIncendiary(true);
        projectile.setYield(0.0f);
        dragon.getWorld().playSound(origin, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.9f);
    }

    private void emberRoar(EnderDragon dragon, World world, double radius) {
        Location center = dragon.getLocation();
        double damage = safeDamage("species.fire.abilities.roar.damage", 5.0);
        world.spawnParticle(Particle.FLAME, center, 45, radius / 2.0, 1.0, radius / 2.0, 0.03);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, center, 20, radius / 2.0, 1.0, radius / 2.0, 0.02);
        world.playSound(center, Sound.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.7f);
        for (Player player : world.getPlayers()) {
            if (player.getLocation().distance(center) > radius || !dragon.hasLineOfSight(player)) continue;
            player.damage(damage, dragon);
            Vector push = player.getLocation().toVector().subtract(center.toVector());
            if (push.lengthSquared() > 0.0) player.setVelocity(push.normalize().multiply(1.1).setY(0.45));
        }
    }

    private boolean ready(UUID dragonId, String ability, String path, long fallback) {
        long cooldown = Math.max(20L, plugin.getConfig().getLong(path, fallback));
        String key = dragonId + ":" + ability;
        Long last = cooldowns.get(key);
        if (last != null && tick - last < cooldown) return false;
        cooldowns.put(key, tick);
        return true;
    }

    private double safeDamage(String path, double fallback) {
        double configured = plugin.getConfig().getDouble(path, fallback);
        try {
            return FireDragonAbilityRules.damage(FireDragonAbilityRules.Ability.FIRE_BREATH, configured);
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Invalid ability damage at " + path + "; using safe fallback.");
            return fallback;
        }
    }

    private boolean inCone(EnderDragon dragon, Player player, double minimumDot) {
        Vector forward = dragon.getLocation().getDirection().normalize();
        Vector toward = player.getEyeLocation().toVector().subtract(dragon.getEyeLocation().toVector());
        return toward.lengthSquared() > 0.0
                && FireDragonAbilityRules.inForwardCone(forward.dot(toward.normalize()), minimumDot);
    }

    private boolean isFireDragon(EnderDragon dragon) {
        return DragonSpecies.FIRE.id().equals(dragon.getPersistentDataContainer()
                .get(speciesKey, PersistentDataType.STRING));
    }

    private UUID dragonId(EnderDragon dragon) {
        String value = dragon.getPersistentDataContainer().get(dragonIdKey, PersistentDataType.STRING);
        if (value == null) return null;
        try { return UUID.fromString(value); }
        catch (IllegalArgumentException exception) { return null; }
    }

    private FireDragonNest nearestNest(EnderDragon dragon, List<FireDragonNest> savedNests) {
        FireDragonNest nearest = null;
        double best = FireDragonNestDefensePolicy.WARNING_RADIUS;
        for (FireDragonNest nest : savedNests) {
            if (!nest.worldId().equals(dragon.getWorld().getUID())) continue;
            double distance = distance(nest.x(), nest.y(), nest.z(), dragon.getLocation().getX(),
                    dragon.getLocation().getY(), dragon.getLocation().getZ());
            if (distance < best) { best = distance; nearest = nest; }
        }
        return nearest;
    }

    private static double distance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx=x1-x2, dy=y1-y2, dz=z1-z2;
        return Math.sqrt(dx*dx+dy*dy+dz*dz);
    }
}
