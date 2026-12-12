package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EnderDragon;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/** Fire immunity and exactly-once death/loot handling for the current tagged entity adapter. */
public final class FireDragonCombatListener implements Listener {
    private final ARKMCPlugin plugin;
    private final NamespacedKey dragonIdKey;
    private final NamespacedKey speciesKey;

    public FireDragonCombatListener(ARKMCPlugin plugin) {
        this.plugin = plugin;
        this.dragonIdKey = new NamespacedKey(plugin, "dragon_id");
        this.speciesKey = new NamespacedKey(plugin, "dragon_species");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFireDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon) || !isFireDragon(dragon)) return;
        switch (event.getCause()) {
            case FIRE, FIRE_TICK, LAVA, HOT_FLOOR -> {
                event.setCancelled(true);
                dragon.setFireTicks(0);
            }
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon) || !isFireDragon(dragon)) return;
        event.getDrops().clear();
        event.setDroppedExp(0);

        UUID dragonId = readDragonId(dragon);
        if (dragonId == null) return;
        try {
            DragonIdentity identity = plugin.getDragonRepository().findById(dragonId);
            if (identity == null || identity.species() != DragonSpecies.FIRE) return;
            if (!plugin.getDragonRepository().claimDeathAndDrops(dragonId)) return;
            boolean tamed = identity.tameState() == DragonTameState.TAMED;
            Map<Material, Integer> drops = FireDragonLootTable.roll(
                    plugin.getConfig().getBoolean("species.fire.loot.enabled", true),
                    tamed,
                    plugin.getConfig().getBoolean("species.fire.loot.tamed-drops", false),
                    plugin.getConfig().getDouble("species.fire.loot.fire-heart-chance", 0.08),
                    ThreadLocalRandom.current());
            for (Map.Entry<Material, Integer> drop : drops.entrySet()) {
                event.getDrops().add(createDrop(drop.getKey(), drop.getValue(), displayName(drop.getKey())));
            }
        } catch (SQLException | RuntimeException exception) {
            event.getDrops().clear();
            plugin.getLogger().log(Level.SEVERE,
                    "Fire Dragon death could not be safely claimed; drops suppressed to prevent duplication.", exception);
        }
    }

    private boolean isFireDragon(EnderDragon dragon) {
        return DragonSpecies.FIRE.id().equals(
                dragon.getPersistentDataContainer().get(speciesKey, PersistentDataType.STRING));
    }

    private UUID readDragonId(EnderDragon dragon) {
        String value = dragon.getPersistentDataContainer().get(dragonIdKey, PersistentDataType.STRING);
        if (value == null) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Fire Dragon death ignored because its dragon_id tag is invalid.");
            return null;
        }
    }

    private static ItemStack createDrop(Material material, int amount, String name) {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static String displayName(Material material) {
        return switch (material) {
            case PRISMARINE_SHARD -> "Fire Scales";
            case BONE -> "Fire Claws";
            case FLINT -> "Burning Fangs";
            case BLAZE_ROD -> "Fire Heart";
            default -> material.name();
        };
    }
}
