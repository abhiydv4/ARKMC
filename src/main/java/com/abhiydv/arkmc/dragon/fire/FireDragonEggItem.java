package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

/** Creates and identifies the physical Fire Dragon egg item using persistent item metadata. */
public final class FireDragonEggItem {
    private final NamespacedKey eggIdKey;

    public FireDragonEggItem(ARKMCPlugin plugin) {
        this.eggIdKey = new NamespacedKey(plugin, "fire_dragon_egg_id");
    }

    public ItemStack create(UUID eggId) {
        ItemStack item = new ItemStack(Material.DRAGON_EGG, 1);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "Fire Dragon Egg");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "A rare egg from a Fire Dragon nest.",
                ChatColor.DARK_GRAY + "Unique ID: " + eggId
        ));
        meta.getPersistentDataContainer().set(eggIdKey, PersistentDataType.STRING, eggId.toString());
        item.setItemMeta(meta);
        return item;
    }

    public UUID readId(ItemStack item) {
        if (item == null || item.getType() != Material.DRAGON_EGG || !item.hasItemMeta()) return null;
        String value = item.getItemMeta().getPersistentDataContainer()
                .get(eggIdKey, PersistentDataType.STRING);
        if (value == null) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public boolean isFireDragonEgg(ItemStack item) {
        return readId(item) != null;
    }
}
