package com.abhiydv.arkmc;

import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.fire.FireDragonNest;
import com.abhiydv.arkmc.dragon.fire.FireDragonNestGenerator;
import com.abhiydv.arkmc.dragon.fire.FireDragonSpawner;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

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
        sender.sendMessage(ChatColor.RED + "Usage: /arkmc [info|reload|spawn fire [level]|nest fire]");
        return true;
    }
}
