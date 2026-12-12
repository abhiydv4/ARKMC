package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.storage.FireDragonEggRepository;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.sql.SQLException;
import java.util.UUID;
import java.util.ArrayList;
import java.util.logging.Level;

/** Handles physical egg placement and pickup with SQLite compare-and-set state transitions. */
public final class FireDragonEggListener implements Listener {
    private final ARKMCPlugin plugin;
    private final FireDragonEggRepository repository;
    private final FireDragonEggItem eggItems;

    public FireDragonEggListener(ARKMCPlugin plugin) {
        this.plugin = plugin;
        this.repository = plugin.getFireDragonEggRepository();
        this.eggItems = new FireDragonEggItem(plugin);
    }


    /** Reconciles only already-loaded chunks; never force-loads terrain during startup. */
    public void reconcileLoadedEggBlocks() {
        try {
            for (var egg : repository.findPlacedEggs()) {
                var world = plugin.getServer().getWorld(egg.worldId());
                if (world == null) continue;
                int blockX = egg.x().intValue(), blockY = egg.y().intValue(), blockZ = egg.z().intValue();
                if (!world.isChunkLoaded(blockX >> 4, blockZ >> 4)) continue;
                if (world.getBlockAt(blockX, blockY, blockZ).getType() != Material.DRAGON_EGG) {
                    if (repository.transition(egg.eggId(), egg.state(), FireDragonEggState.DESTROYED,
                            null, null, null, null)) {
                        plugin.getLogger().warning("Marked missing Fire Dragon Egg " + egg.eggId()
                                + " as DESTROYED during loaded-chunk recovery.");
                    }
                }
            }
        } catch (SQLException exception) {
            plugin.getLogger().log(Level.SEVERE, "Fire Dragon Egg restart reconciliation failed", exception);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockExplosion(BlockExplodeEvent event) {
        protectTrackedEggsFromFailedExplosionClaim(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityExplosion(EntityExplodeEvent event) {
        protectTrackedEggsFromFailedExplosionClaim(event.blockList());
    }

    private void protectTrackedEggsFromFailedExplosionClaim(java.util.List<Block> affectedBlocks) {
        for (Block block : new ArrayList<>(affectedBlocks)) {
            if (block.getType() != Material.DRAGON_EGG) continue;
            try {
                var egg = repository.findAt(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
                if (egg.isEmpty()) continue;
                boolean claimed = repository.transition(egg.get().eggId(), egg.get().state(),
                        FireDragonEggState.DESTROYED, null, null, null, null);
                if (!claimed) {
                    affectedBlocks.remove(block);
                    plugin.getLogger().warning("Preserved Fire Dragon Egg " + egg.get().eggId()
                            + " because its explosion destruction could not be claimed.");
                } else {
                    plugin.getLogger().info("Fire Dragon Egg " + egg.get().eggId() + " was destroyed by an explosion.");
                }
            } catch (SQLException exception) {
                affectedBlocks.remove(block);
                plugin.getLogger().log(Level.SEVERE, "Could not record Fire Dragon Egg explosion; preserving block.", exception);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEggPlace(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Block clicked = event.getClickedBlock();
        if (clicked == null) return;
        if (clicked.getType() == Material.DRAGON_EGG) {
            try {
                if (repository.findAt(clicked.getWorld().getUID(), clicked.getX(), clicked.getY(), clicked.getZ()).isPresent()) {
                    event.setCancelled(true);
                    return;
                }
            } catch (SQLException exception) {
                event.setCancelled(true);
                plugin.getLogger().log(Level.SEVERE, "Could not validate Fire Dragon Egg interaction", exception);
                return;
            }
        }
        ItemStack held = event.getItem();
        UUID eggId = eggItems.readId(held);
        if (eggId == null) return;

        event.setCancelled(true);
        Block target = clicked.getRelative(event.getBlockFace());
        if (!target.getType().isAir() && !target.isPassable()) {
            event.getPlayer().sendMessage("That location cannot hold a Fire Dragon Egg.");
            return;
        }
        if (!target.getWorld().getWorldBorder().isInside(target.getLocation())) {
            event.getPlayer().sendMessage("You cannot place an egg outside the world border.");
            return;
        }

        try {
            boolean claimed = repository.transition(eggId, FireDragonEggState.ITEM,
                    FireDragonEggState.PLACED, target.getWorld().getUID(),
                    (double) target.getX(), (double) target.getY(), (double) target.getZ());
            if (!claimed) {
                event.getPlayer().sendMessage("This egg item is no longer active. It may be a duplicate.");
                held.setAmount(held.getAmount() - 1);
                return;
            }
            target.setType(Material.DRAGON_EGG, false);
            if (held.getAmount() <= 1) {
                event.getPlayer().getInventory().setItemInMainHand(null);
            } else {
                held.setAmount(held.getAmount() - 1);
            }
            event.getPlayer().sendMessage("Fire Dragon Egg placed. Its identity is saved.");
        } catch (SQLException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not place Fire Dragon Egg " + eggId, exception);
            event.getPlayer().sendMessage("Egg placement failed because storage was unavailable. Keep the item and contact an admin.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEggBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.DRAGON_EGG) return;
        try {
            var egg = repository.findAt(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
            if (egg.isEmpty()) return;

            event.setCancelled(true);
            boolean claimed = repository.transition(egg.get().eggId(), FireDragonEggState.PLACED,
                    FireDragonEggState.ITEM, null, null, null, null);
            if (!claimed) {
                event.getPlayer().sendMessage("This egg is already being moved or has changed state.");
                return;
            }
            block.setType(Material.AIR, false);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.2, 0.5),
                    eggItems.create(egg.get().eggId()));
            event.getPlayer().sendMessage("Fire Dragon Egg collected safely.");
        } catch (SQLException exception) {
            event.setCancelled(true);
            plugin.getLogger().log(Level.SEVERE, "Could not collect Fire Dragon Egg at " + block.getLocation(), exception);
            event.getPlayer().sendMessage("Egg pickup failed because storage was unavailable.");
        }
    }
}
