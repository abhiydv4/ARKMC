package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.dragon.fire.FireDragonNest;
import com.abhiydv.arkmc.storage.FireDragonNestRepository;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

import java.sql.SQLException;
import java.util.List;

/** Enforces the persisted protection radius around Fire Dragon nests. */
public final class FireDragonNestProtectionListener implements Listener {
    private final ARKMCPlugin plugin;
    private final FireDragonNestRepository repository;

    public FireDragonNestProtectionListener(ARKMCPlugin plugin, FireDragonNestRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (isProtected(event.getBlock().getLocation(), event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (isProtected(event.getBlock().getLocation(), event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        removeProtectedBlocks(event.blockList(), event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        removeProtectedBlocks(event.blockList(), event.getLocation());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> isProtected(block.getLocation(), null))
                || isProtected(event.getBlock().getRelative(event.getDirection()).getLocation(), null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> isProtected(block.getLocation(), null))
                || isProtected(event.getBlock().getRelative(event.getDirection()).getLocation(), null)) {
            event.setCancelled(true);
        }
    }

    private void removeProtectedBlocks(List<Block> blocks, Location source) {
        blocks.removeIf(block -> isProtected(block.getLocation(), null));
    }

    private boolean isProtected(Location location, Player player) {
        if (player != null && player.hasPermission("arkmc.admin")) return false;
        if (location.getWorld() == null) return false;
        try {
            for (FireDragonNest nest : repository.findAll()) {
                if (FireDragonNestProtection.isProtected(
                        nest.worldId(), nest.x(), nest.y(), nest.z(), nest.protectionRadius(),
                        location.getWorld().getUID(),
                        location.getBlockX() + 0.5, location.getBlockY() + 0.5, location.getBlockZ() + 0.5)) {
                    if (player != null) player.sendMessage(org.bukkit.ChatColor.RED
                            + "This area is protected by a Fire Dragon nest.");
                    return true;
                }
            }
            return false;
        } catch (SQLException exception) {
            plugin.getLogger().warning("Could not verify Fire Dragon nest protection; blocking the action: "
                    + exception.getMessage());
            return true;
        }
    }
}
