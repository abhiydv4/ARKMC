package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.DragonBehavior;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.EnderDragon;
import org.bukkit.persistence.PersistentDataType;

import java.sql.SQLException;
import java.util.UUID;

/**
 * First live entity adapter. Uses the vanilla Ender Dragon as a temporary gameplay
 * placeholder; it is deliberately not presented as the final Fire Dragon model.
 */
public final class FireDragonSpawner {
    private final ARKMCPlugin plugin;
    private final NamespacedKey dragonIdKey;
    private final NamespacedKey speciesKey;
    private final NamespacedKey levelKey;

    public FireDragonSpawner(ARKMCPlugin plugin) {
        this.plugin = plugin;
        this.dragonIdKey = new NamespacedKey(plugin, "dragon_id");
        this.speciesKey = new NamespacedKey(plugin, "dragon_species");
        this.levelKey = new NamespacedKey(plugin, "dragon_level");
    }

    public DragonIdentity spawnPrototype(Location location, int level) throws SQLException {
        if (location.getWorld() == null) throw new IllegalArgumentException("A loaded world is required");
        if (level < FireDragonStats.MIN_LEVEL || level > FireDragonStats.MAX_LEVEL) {
            throw new IllegalArgumentException("Fire Dragon level must be between 1 and 50");
        }
        if (!location.getWorld().getWorldBorder().isInside(location)
                || location.getY() < location.getWorld().getMinHeight()
                || location.getY() >= location.getWorld().getMaxHeight()
                || !location.getBlock().isPassable()) {
            throw new IllegalArgumentException("The spawn location must be inside the world border and have clear space");
        }

        FireDragonStats stats = new FireDragonStats();
        var values = FireDragonStats.forLevel(level, plugin.getConfig());
        UUID id = UUID.randomUUID();
        EnderDragon entity = location.getWorld().spawn(location, EnderDragon.class, dragon -> {
            dragon.setPersistent(true);
            dragon.setAI(false);
            dragon.setCustomName("Fire Dragon Lv. " + level + " [prototype]");
            dragon.setCustomNameVisible(true);
            dragon.setRemoveWhenFarAway(false);
            AttributeInstance maxHealth = dragon.getAttribute(Attribute.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(values.maxHealth());
                dragon.setHealth(values.maxHealth());
            }
            AttributeInstance armor = dragon.getAttribute(Attribute.ARMOR);
            if (armor != null) armor.setBaseValue(values.armor());
            dragon.getPersistentDataContainer().set(dragonIdKey, PersistentDataType.STRING, id.toString());
            dragon.getPersistentDataContainer().set(speciesKey, PersistentDataType.STRING, DragonSpecies.FIRE.id());
            dragon.getPersistentDataContainer().set(levelKey, PersistentDataType.INTEGER, level);
        });

        DragonIdentity identity = new DragonIdentity(
                id, DragonSpecies.FIRE, location.getWorld().getUID(),
                entity.getLocation().getX(), entity.getLocation().getY(), entity.getLocation().getZ(),
                null, null, level, entity.getHealth(), values.maxHealth(),
                DragonTameState.WILD, DragonBehavior.HOSTILE
        );
        try {
            plugin.getDragonRepository().save(identity);
            return identity;
        } catch (SQLException | RuntimeException exception) {
            entity.remove();
            throw exception;
        }
    }
}
