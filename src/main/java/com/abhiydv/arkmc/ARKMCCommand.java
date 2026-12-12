package com.abhiydv.arkmc;

import com.abhiydv.arkmc.dragon.DragonIdentity;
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
}
