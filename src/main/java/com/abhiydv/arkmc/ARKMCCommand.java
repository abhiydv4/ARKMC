package com.abhiydv.arkmc;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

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
        sender.sendMessage(ChatColor.RED + "Usage: /arkmc [info|reload]");
        return true;
    }
}
