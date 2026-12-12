package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonBehavior;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;
import com.abhiydv.arkmc.storage.FireDragonTamingRepository;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

/** Prototype knockout, torpor decay and cooked-meat taming handler. */
public final class FireDragonTamingController implements Listener {
    private final ARKMCPlugin plugin;
    private final FireDragonTamingRepository progressRepository;
    private final NamespacedKey dragonIdKey;
    private final NamespacedKey speciesKey;
    private BukkitTask task;

    public FireDragonTamingController(ARKMCPlugin plugin, FireDragonTamingRepository progressRepository) {
        this.plugin = plugin;
        this.progressRepository = progressRepository;
        dragonIdKey = new NamespacedKey(plugin, "dragon_id");
        speciesKey = new NamespacedKey(plugin, "dragon_species");
    }

    public void start() {
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::decayTorpor, 20L, 20L);
    }

    public void stop() {
        if (task != null) { task.cancel(); task = null; }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon) || !isFireDragon(dragon)) return;
        UUID id = dragonId(dragon);
        if (id == null) return;
        try {
            DragonIdentity identity = plugin.getDragonRepository().findById(id);
            if (identity == null || identity.tameState() == DragonTameState.DEAD
                    || identity.tameState() == DragonTameState.TAMED) return;
            if (identity.tameState() == DragonTameState.UNCONSCIOUS) {
                event.setCancelled(true);
                return;
            }
            double threshold = plugin.getConfig().getDouble("dragons.taming.knockout-health-percent", 20.0);
            FireDragonTamingRules.KnockoutResult result = FireDragonTamingRules.knockoutResult(
                    identity.tameState() == DragonTameState.WILD, false,
                    dragon.getHealth(), dragon.getMaxHealth(), event.getFinalDamage(), threshold);
            if (result != FireDragonTamingRules.KnockoutResult.KNOCK_OUT) return;
            event.setCancelled(true);
            double knockoutHealth = dragon.getMaxHealth() * threshold / 100.0;
            dragon.setHealth(Math.max(1.0, knockoutHealth));
            dragon.setAI(false);
            DragonIdentity unconscious = copy(identity, dragon, null, null,
                    dragon.getHealth(), DragonTameState.UNCONSCIOUS, DragonBehavior.PASSIVE);
            plugin.getDragonRepository().save(unconscious);
            double torpor = plugin.getConfig().getDouble("species.fire.stats.torpor", 100.0);
            progressRepository.save(id, new FireDragonTamingRepository.Progress(torpor, 0.0));
            dragon.setCustomName("Unconscious Fire Dragon");
            dragon.setCustomNameVisible(true);
            dragon.getWorld().playSound(dragon.getLocation(), org.bukkit.Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 1.0f, 0.6f);
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING, "Fire Dragon knockout state could not be saved.", exception);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFeed(PlayerInteractEntityEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND
                || !(event.getRightClicked() instanceof EnderDragon dragon) || !isFireDragon(dragon)) return;
        UUID id = dragonId(dragon);
        if (id == null) return;
        try {
            DragonIdentity identity = plugin.getDragonRepository().findById(id);
            if (identity == null || identity.tameState() != DragonTameState.UNCONSCIOUS) return;
            event.setCancelled(true);
            var held = event.getPlayer().getInventory().getItemInMainHand();
            Material requiredFoodItem;
            try {
                requiredFoodItem = Material.valueOf(plugin.getConfig().getString("species.fire.taming.food-material", "COOKED_BEEF"));
            } catch (IllegalArgumentException exception) {
                requiredFoodItem = Material.COOKED_BEEF;
            }
            if (held.getType() != requiredFoodItem || held.getAmount() <= 0) return;
            FireDragonTamingRepository.Progress progress = progressRepository.find(id);
            if (progress == null || progress.torpor() <= 0.0) return;
            double foodValue = plugin.getConfig().getDouble("species.fire.taming.food-value-per-item", 1.0);
            double requiredFood = plugin.getConfig().getDouble("species.fire.taming.required-food", 10.0);
            double next = FireDragonTamingRules.feedProgress(progress.tamingProgress(), foodValue, requiredFood);
            // Save progress first so a database failure never consumes the player food.
            // A crash between these operations can still duplicate progress; durable inventory journaling remains future work.
            progressRepository.save(id, new FireDragonTamingRepository.Progress(progress.torpor(), next));
            held.setAmount(held.getAmount() - 1);
            event.getPlayer().sendMessage("Fire Dragon taming progress: " + Math.round(next * 100.0) + "%");
            if (FireDragonTamingRules.canFinishTaming(true, next, progress.torpor())) {
                DragonIdentity tamed = copy(identity, dragon, event.getPlayer().getUniqueId(),
                        identity.customName(), dragon.getHealth(), DragonTameState.TAMED, DragonBehavior.FOLLOW);
                plugin.getDragonRepository().save(tamed);
                progressRepository.delete(id);
                dragon.setAI(false);
                dragon.setCustomName("Fire Dragon (Tamed)");
                dragon.setCustomNameVisible(true);
                event.getPlayer().sendMessage("You tamed the Fire Dragon! Naming and command controls are coming next.");
            }
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING, "Fire Dragon feeding action failed safely.", exception);
        }
    }

    private void decayTorpor() {
        try {
            List<DragonIdentity> active = plugin.getDragonRepository().findActive();
            for (DragonIdentity identity : active) {
                if (identity.species() != DragonSpecies.FIRE
                        || identity.tameState() != DragonTameState.UNCONSCIOUS) continue;
                FireDragonTamingRepository.Progress progress = progressRepository.find(identity.dragonId());
                if (progress == null) continue;
                double decay = plugin.getConfig().getDouble("dragons.taming.default-torpor-decay-per-second", 0.25);
                double torpor = FireDragonTamingRules.torporAfterDecay(progress.torpor(), decay, 1.0);
                progressRepository.save(identity.dragonId(),
                        new FireDragonTamingRepository.Progress(torpor, progress.tamingProgress()));
                if (torpor > 0.0) continue;
                EnderDragon dragon = findLoadedDragon(identity.dragonId());
                if (dragon != null) {
                    dragon.setAI(false);
                    dragon.setCustomName("Fire Dragon Lv. " + identity.level() + " [prototype]");
                }
                DragonIdentity awake = new DragonIdentity(identity.dragonId(), identity.species(),
                        identity.worldId(), identity.x(), identity.y(), identity.z(), null,
                        identity.customName(), identity.level(), identity.health(), identity.maxHealth(),
                        DragonTameState.WILD, DragonBehavior.HOSTILE);
                plugin.getDragonRepository().save(awake);
                progressRepository.delete(identity.dragonId());
            }
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING, "Fire Dragon torpor update skipped.", exception);
        }
    }

    private EnderDragon findLoadedDragon(UUID id) {
        for (var world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof EnderDragon dragon && id.equals(dragonId(dragon))) return dragon;
            }
        }
        return null;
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

    private static DragonIdentity copy(DragonIdentity old, EnderDragon entity, UUID owner, String name,
                                       double health, DragonTameState state, DragonBehavior behavior) {
        return new DragonIdentity(old.dragonId(), old.species(), entity.getWorld().getUID(),
                entity.getLocation().getX(), entity.getLocation().getY(), entity.getLocation().getZ(),
                owner, name, old.level(), health, entity.getMaxHealth(), state, behavior);
    }
}
