package com.abhiydv.arkmc;

import com.abhiydv.arkmc.dragon.DragonRegistry;
import com.abhiydv.arkmc.dragon.fire.FireDragonSpawnManager;
import com.abhiydv.arkmc.dragon.fire.FireDragonEggListener;
import com.abhiydv.arkmc.dragon.fire.FireDragonNestProtectionListener;
import com.abhiydv.arkmc.dragon.fire.FireDragonNestDefenseMonitor;
import com.abhiydv.arkmc.dragon.fire.FireDragonRuntimeController;
import com.abhiydv.arkmc.dragon.fire.FireDragonCombatListener;
import com.abhiydv.arkmc.dragon.fire.FireDragonEggIncubator;
import com.abhiydv.arkmc.dragon.fire.FireDragonSpawner;
import com.abhiydv.arkmc.storage.DatabaseManager;
import com.abhiydv.arkmc.storage.DragonRepository;
import com.abhiydv.arkmc.storage.FireDragonNestRepository;
import com.abhiydv.arkmc.storage.FireDragonEggRepository;
import com.abhiydv.arkmc.storage.FireDragonHatchlingRepository;
import com.abhiydv.arkmc.storage.FireDragonTamingRepository;
import com.abhiydv.arkmc.dragon.fire.FireDragonTamingController;
import com.abhiydv.arkmc.dragon.fire.FireDragonHatchlingService;
import com.abhiydv.arkmc.dragon.fire.FireDragonAbilityController;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

public final class ARKMCPlugin extends JavaPlugin {
    private DatabaseManager databaseManager;
    private DragonRepository dragonRepository;
    private FireDragonNestRepository fireDragonNestRepository;
    private FireDragonEggRepository fireDragonEggRepository;
    private FireDragonHatchlingRepository fireDragonHatchlingRepository;
    private FireDragonTamingRepository fireDragonTamingRepository;
    private FireDragonTamingController fireDragonTamingController;
    private FireDragonHatchlingService fireDragonHatchlingService;
    private DragonRegistry dragonRegistry;
    private FireDragonSpawnManager fireDragonSpawnManager;
    private FireDragonEggIncubator fireDragonEggIncubator;
    private FireDragonNestDefenseMonitor fireDragonNestDefenseMonitor;
    private FireDragonRuntimeController fireDragonRuntimeController;
    private FireDragonAbilityController fireDragonAbilityController;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        try {
            databaseManager = new DatabaseManager(this);
            databaseManager.open();
            dragonRepository = new DragonRepository(databaseManager.getConnection());
            fireDragonNestRepository = new FireDragonNestRepository(databaseManager.getConnection());
            fireDragonEggRepository = new FireDragonEggRepository(databaseManager.getConnection());
            fireDragonHatchlingRepository = new FireDragonHatchlingRepository(databaseManager.getConnection());
            fireDragonTamingRepository = new FireDragonTamingRepository(databaseManager.getConnection());
            dragonRegistry = DragonRegistry.fromConfig(getConfig());
        } catch (Exception exception) {
            getLogger().log(Level.SEVERE, "Could not initialize ARKMC shared engine. Disabling plugin.", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        PluginCommand command = Objects.requireNonNull(getCommand("arkmc"), "Missing arkmc command in plugin.yml");
        command.setExecutor(new ARKMCCommand(this));
        FireDragonEggListener eggListener = new FireDragonEggListener(this);
        getServer().getPluginManager().registerEvents(eggListener, this);
        getServer().getPluginManager().registerEvents(new FireDragonCombatListener(this), this);
        fireDragonTamingController = new FireDragonTamingController(this, fireDragonTamingRepository);
        getServer().getPluginManager().registerEvents(fireDragonTamingController, this);
        fireDragonTamingController.start();
        getServer().getPluginManager().registerEvents(
                new FireDragonNestProtectionListener(this, fireDragonNestRepository), this);
        getServer().getScheduler().runTaskLater(this, eggListener::reconcileLoadedEggBlocks, 1L);
        fireDragonEggIncubator = new FireDragonEggIncubator(this);
        fireDragonEggIncubator.start();
        fireDragonNestDefenseMonitor = new FireDragonNestDefenseMonitor(this, fireDragonNestRepository);
        fireDragonNestDefenseMonitor.start();
        fireDragonAbilityController = new FireDragonAbilityController(this, fireDragonNestRepository);
        fireDragonAbilityController.start();
        fireDragonRuntimeController = new FireDragonRuntimeController(this);
        fireDragonRuntimeController.start();
        fireDragonHatchlingService = new FireDragonHatchlingService(this, fireDragonHatchlingRepository);
        fireDragonHatchlingService.start();
        fireDragonSpawnManager = new FireDragonSpawnManager(this, new FireDragonSpawner(this));
        fireDragonSpawnManager.start();
        getLogger().info("Loaded " + dragonRegistry.size() + " dragon species into the registry.");
        getLogger().info("Fire Dragon spawn scanner scheduled; all natural-spawn safety gates are currently disabled.");
        getLogger().info("ARKMC " + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (fireDragonSpawnManager != null) fireDragonSpawnManager.stop();
        if (fireDragonEggIncubator != null) fireDragonEggIncubator.stop();
        if (fireDragonNestDefenseMonitor != null) fireDragonNestDefenseMonitor.stop();
        if (fireDragonAbilityController != null) fireDragonAbilityController.stop();
        if (fireDragonRuntimeController != null) fireDragonRuntimeController.stop();
        if (fireDragonHatchlingService != null) fireDragonHatchlingService.stop();
        if (fireDragonTamingController != null) fireDragonTamingController.stop();
        if (databaseManager != null) databaseManager.close();
        getLogger().info("ARKMC disabled.");
    }

    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public DragonRepository getDragonRepository() { return dragonRepository; }
    public FireDragonNestRepository getFireDragonNestRepository() { return fireDragonNestRepository; }
    public FireDragonEggRepository getFireDragonEggRepository() { return fireDragonEggRepository; }
    public FireDragonHatchlingRepository getFireDragonHatchlingRepository() { return fireDragonHatchlingRepository; }
    public DragonRegistry getDragonRegistry() { return dragonRegistry; }

    public void reloadARKMC() {
        reloadConfig();
        dragonRegistry = DragonRegistry.fromConfig(getConfig());
        if (fireDragonSpawnManager != null) fireDragonSpawnManager.start();
        if (fireDragonEggIncubator != null) fireDragonEggIncubator.start();
        if (fireDragonNestDefenseMonitor != null) fireDragonNestDefenseMonitor.start();
        if (fireDragonAbilityController != null) fireDragonAbilityController.start();
        if (fireDragonRuntimeController != null) fireDragonRuntimeController.start();
        if (fireDragonHatchlingService != null) fireDragonHatchlingService.start();
        if (fireDragonTamingController != null) fireDragonTamingController.start();
    }
}
