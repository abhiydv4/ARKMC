package com.abhiydv.arkmc;

import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonBehavior;
import com.abhiydv.arkmc.dragon.DragonTameState;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;
import com.abhiydv.arkmc.dragon.fire.FireDragonNest;
import com.abhiydv.arkmc.dragon.fire.FireDragonNestGenerator;
import com.abhiydv.arkmc.dragon.fire.FireDragonEgg;
import com.abhiydv.arkmc.dragon.fire.FireDragonEggItem;
import com.abhiydv.arkmc.dragon.fire.FireDragonEggState;
import com.abhiydv.arkmc.dragon.fire.FireDragonSpawner;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class ARKMCCommand implements CommandExecutor {
    private final ARKMCPlugin plugin;
    public ARKMCCommand(ARKMCPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "ARKMC " + ChatColor.GRAY + "Dragon Survival");
            sender.sendMessage(ChatColor.YELLOW + "Version: " + ChatColor.WHITE + plugin.getPluginMeta().getVersion());
            sender.sendMessage(ChatColor.YELLOW + "Registered species: " + ChatColor.WHITE + plugin.getDragonRegistry().size());
            sender.sendMessage(ChatColor.YELLOW + "Storage: " + ChatColor.WHITE + "SQLite");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("arkmc.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
                return true;
            }
            plugin.reloadARKMC();
            sender.sendMessage(ChatColor.GREEN + "ARKMC configuration reloaded.");
            return true;
        }
        if (args[0].equalsIgnoreCase("egg")) {
            if (!sender.hasPermission("arkmc.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Only an in-game player can receive a test egg.");
                return true;
            }
            if (args.length != 3 || !args[1].equalsIgnoreCase("give")) {
                sender.sendMessage(ChatColor.RED + "Usage: /arkmc egg give <nest-uuid>");
                return true;
            }
            if (player.getInventory().firstEmpty() == -1) {
                sender.sendMessage(ChatColor.RED + "Make one empty inventory slot before receiving the egg.");
                return true;
            }
            try {
                UUID nestId = UUID.fromString(args[2]);
                var nest = plugin.getFireDragonNestRepository().find(nestId);
                if (nest.isEmpty()) {
                    sender.sendMessage(ChatColor.RED + "No Fire Dragon nest exists with that UUID.");
                    return true;
                }
                UUID eggId = nest.get().eggId();
                if (eggId == null) {
                    eggId = UUID.randomUUID();
                    if (!plugin.getFireDragonEggRepository().createForNest(nestId, eggId)) {
                        sender.sendMessage(ChatColor.RED + "This nest already has an egg or could not create one.");
                        return true;
                    }
                }
                FireDragonEgg egg = plugin.getFireDragonEggRepository().find(eggId).orElse(null);
                if (egg == null || egg.state() != FireDragonEggState.IN_NEST) {
                    sender.sendMessage(ChatColor.RED + "This nest's egg has already left the nest or is no longer available.");
                    return true;
                }
                if (!plugin.getFireDragonEggRepository().transition(eggId, FireDragonEggState.IN_NEST,
                        FireDragonEggState.ITEM, null, null, null, null)) {
                    sender.sendMessage(ChatColor.RED + "The egg state changed. Try again.");
                    return true;
                }
                player.getInventory().addItem(new FireDragonEggItem(plugin).create(eggId));
                sender.sendMessage(ChatColor.GREEN + "Received Fire Dragon Egg " + eggId
                        + ". Right-click a block to place it.");
            } catch (IllegalArgumentException exception) {
                sender.sendMessage(ChatColor.RED + "That is not a valid nest UUID.");
            } catch (Exception exception) {
                plugin.getLogger().severe("Could not issue Fire Dragon Egg: " + exception.getMessage());
                sender.sendMessage(ChatColor.RED + "Could not issue the egg. Check the server console.");
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("dragon")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Only a player can manage an owned dragon.");
                return true;
            }
            if (args.length < 4 || !(args[1].equalsIgnoreCase("rename") || args[1].equalsIgnoreCase("behavior"))) {
                sender.sendMessage(ChatColor.RED + "Usage: /arkmc dragon rename <dragon-uuid> <name> OR /arkmc dragon behavior <dragon-uuid> <follow|stay|guard|passive|aggressive>");
                return true;
            }
            try {
                UUID dragonId = UUID.fromString(args[2]);
                DragonIdentity old = plugin.getDragonRepository().findById(dragonId);
                if (old == null || old.tameState() != DragonTameState.TAMED
                        || !player.getUniqueId().equals(old.ownerId())) {
                    sender.sendMessage(ChatColor.RED + "That dragon is not owned by you.");
                    return true;
                }
                DragonIdentity updated;
                if (args[1].equalsIgnoreCase("rename")) {
                    String name = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length)).trim();
                    if (name.isBlank() || name.length() > 32 || name.matches(".*[§&].*")) {
                        sender.sendMessage(ChatColor.RED + "Name must be 1-32 characters and cannot contain formatting codes.");
                        return true;
                    }
                    updated = new DragonIdentity(old.dragonId(), old.species(), old.worldId(),
                            old.x(), old.y(), old.z(), old.ownerId(), name, old.level(), old.health(),
                            old.maxHealth(), old.tameState(), old.behavior());
                } else {
                    DragonBehavior behavior;
                    try { behavior = DragonBehavior.valueOf(args[3].toUpperCase(java.util.Locale.ROOT)); }
                    catch (IllegalArgumentException exception) {
                        sender.sendMessage(ChatColor.RED + "Behavior must be follow, stay, guard, passive or aggressive.");
                        return true;
                    }
                    if (behavior == DragonBehavior.HOSTILE) {
                        sender.sendMessage(ChatColor.RED + "HOSTILE is reserved for wild dragons.");
                        return true;
                    }
                    updated = new DragonIdentity(old.dragonId(), old.species(), old.worldId(),
                            old.x(), old.y(), old.z(), old.ownerId(), old.customName(), old.level(),
                            old.health(), old.maxHealth(), old.tameState(), behavior);
                }
                plugin.getDragonRepository().save(updated);
                syncLoadedDragon(updated);
                sender.sendMessage(ChatColor.GREEN + "Dragon record updated. Behavior is stored, but active follow/stay/guard AI is not implemented yet.");
            } catch (IllegalArgumentException exception) {
                sender.sendMessage(ChatColor.RED + "Invalid dragon UUID or command value.");
            } catch (Exception exception) {
                plugin.getLogger().severe("Could not update owned dragon: " + exception.getMessage());
                sender.sendMessage(ChatColor.RED + "Could not update the dragon. Check console.");
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("spawn")) {
            if (!sender.hasPermission("arkmc.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Only an in-game player can use this test spawn command.");
                return true;
            }
            if (args.length < 2 || !args[1].equalsIgnoreCase("fire") || args.length > 3) {
                sender.sendMessage(ChatColor.RED + "Usage: /arkmc spawn fire [level]");
                return true;
            }
            int level = 1;
            if (args.length == 3) {
                try {
                    level = Integer.parseInt(args[2]);
                } catch (NumberFormatException exception) {
                    sender.sendMessage(ChatColor.RED + "Level must be a number from 1 to 50.");
                    return true;
                }
            }
            try {
                DragonIdentity dragon = new FireDragonSpawner(plugin)
                        .spawnPrototype(player.getLocation().clone().add(0, 3, 0), level);
                sender.sendMessage(ChatColor.GREEN + "Spawned Fire Dragon prototype " + dragon.dragonId()
                        + " at level " + level + ". This uses the vanilla Ender Dragon placeholder.");
            } catch (IllegalArgumentException exception) {
                sender.sendMessage(ChatColor.RED + exception.getMessage());
            } catch (Exception exception) {
                plugin.getLogger().severe("Could not spawn Fire Dragon prototype: " + exception.getMessage());
                sender.sendMessage(ChatColor.RED + "Spawn failed. Check the server console.");
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("nest")) {
            if (!sender.hasPermission("arkmc.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Only an in-game player can generate a test nest.");
                return true;
            }
            if (args.length != 2 || !args[1].equalsIgnoreCase("fire")) {
                sender.sendMessage(ChatColor.RED + "Usage: /arkmc nest fire");
                return true;
            }
            try {
                FireDragonNest nest = new FireDragonNestGenerator(plugin, plugin.getFireDragonNestRepository())
                        .generate(player.getLocation());
                sender.sendMessage(ChatColor.GREEN + "Generated Fire Dragon nest " + nest.nestId()
                        + " at " + (int) nest.x() + ", " + (int) nest.y() + ", " + (int) nest.z()
                        + " and saved it to SQLite.");
            } catch (IllegalArgumentException exception) {
                sender.sendMessage(ChatColor.RED + exception.getMessage());
            } catch (Exception exception) {
                plugin.getLogger().severe("Could not generate Fire Dragon nest: " + exception.getMessage());
                sender.sendMessage(ChatColor.RED + "Nest generation failed. Check the server console.");
            }
            return true;
        }
        sender.sendMessage(ChatColor.RED + "Usage: /arkmc [info|reload|spawn fire [level]|nest fire|egg give <nest-uuid>]");
        return true;
    }

    private void syncLoadedDragon(DragonIdentity identity) {
        NamespacedKey idKey = new NamespacedKey(plugin, "dragon_id");
        NamespacedKey speciesKey = new NamespacedKey(plugin, "dragon_species");
        for (var world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof EnderDragon dragon)) continue;
                String rawId = dragon.getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
                String species = dragon.getPersistentDataContainer().get(speciesKey, PersistentDataType.STRING);
                if (!identity.dragonId().toString().equals(rawId) || !identity.species().id().equals(species)) continue;
                String display = identity.customName() == null ? "Fire Dragon" : identity.customName();
                dragon.setCustomName(display + " [Lv. " + identity.level() + "]");
                dragon.setCustomNameVisible(true);
                return;
            }
        }
    }
}
