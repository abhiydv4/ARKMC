package com.abhiydv.arkmc.dragon.fire;

import com.abhiydv.arkmc.ARKMCPlugin;
import com.abhiydv.arkmc.storage.FireDragonHatchlingRepository;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;

import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Creates a small visible hatchling prototype. The ArmorStand/dragon-head appearance is temporary,
 * not a custom animated dragon model. PENDING records are retried only in already-loaded chunks.
 */
public final class FireDragonHatchlingService {
    private final ARKMCPlugin plugin;
    private final FireDragonHatchlingRepository repository;
    private final NamespacedKey hatchlingKey;
    private int taskId = -1;

    public FireDragonHatchlingService(ARKMCPlugin plugin, FireDragonHatchlingRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
        this.hatchlingKey = new NamespacedKey(plugin, "hatchling_id");
    }

    public void start() {
        stop();
        taskId = plugin.getServer().getScheduler().scheduleSyncRepeatingTask(plugin, this::tick, 40L, 40L);
    }

    public void stop() {
        if (taskId >= 0) {
            plugin.getServer().getScheduler().cancelTask(taskId);
            taskId = -1;
        }
    }

    private void tick() {
        try {
            for (FireDragonEgg egg : plugin.getFireDragonEggRepository().findPlacedEggs()) {
                if (egg.state() != FireDragonEggState.INCUBATING || egg.incubationProgress() < 1.0) continue;
                repository.claimReadyEgg(egg.eggId(), UUID.randomUUID());
            }
            for (FireDragonHatchlingRepository.PendingHatchling pending : repository.findPending()) {
                var world = plugin.getServer().getWorld(pending.worldId());
                if (world == null) continue;
                int blockX = (int) Math.floor(pending.x());
                int blockY = (int) Math.floor(pending.y());
                int blockZ = (int) Math.floor(pending.z());
                if (!world.isChunkLoaded(blockX >> 4, blockZ >> 4)) continue;

                Entity existing = findExisting(world.getChunkAt(blockX >> 4, blockZ >> 4), pending.hatchlingId());
                if (existing != null) {
                    world.getBlockAt(blockX, blockY, blockZ).setType(Material.AIR, false);
                    repository.markSpawned(pending.hatchlingId(), existing.getUniqueId());
                    continue;
                }

                if (world.getBlockAt(blockX, blockY, blockZ).getType() != Material.DRAGON_EGG) {
                    // Keep the durable request pending instead of silently losing the hatchling.
                    continue;
                }
                Location spawnAt = new Location(world, pending.x() + 0.5, pending.y() + 0.1,
                        pending.z() + 0.5);
                ArmorStand hatchling = world.spawn(spawnAt, ArmorStand.class, stand -> {
                    stand.setSmall(true);
                    stand.setBasePlate(false);
                    stand.setArms(false);
                    stand.setGravity(true);
                    stand.setPersistent(true);
                    stand.setInvulnerable(true);
                    stand.setCustomName("Fire Dragon Hatchling (prototype)");
                    stand.setCustomNameVisible(true);
                    stand.getEquipment().setHelmet(new org.bukkit.inventory.ItemStack(Material.DRAGON_HEAD));
                    stand.getPersistentDataContainer().set(hatchlingKey, PersistentDataType.STRING,
                            pending.hatchlingId().toString());
                });
                world.getBlockAt(blockX, blockY, blockZ).setType(Material.AIR, false);
                repository.markSpawned(pending.hatchlingId(), hatchling.getUniqueId());
                plugin.getLogger().info("Created Fire Dragon hatchling prototype " + pending.hatchlingId()
                        + " from egg " + pending.eggId() + ".");
            }
        } catch (SQLException | RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE, "Fire Dragon hatchling processing failed", exception);
        }
    }

    private Entity findExisting(org.bukkit.Chunk chunk, UUID hatchlingId) {
        for (Entity entity : chunk.getEntities()) {
            String stored = entity.getPersistentDataContainer().get(hatchlingKey, PersistentDataType.STRING);
            if (hatchlingId.toString().equals(stored)) return entity;
        }
        return null;
    }
}
