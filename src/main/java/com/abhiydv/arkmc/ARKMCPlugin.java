package com.abhiydv.arkmc;

import com.abhiydv.arkmc.dragon.DragonRegistry;
import com.abhiydv.arkmc.storage.DatabaseManager;
import com.abhiydv.arkmc.storage.DragonRepository;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

public final class ARKMCPlugin extends JavaPlugin {
    private DatabaseManager databaseManager;
    private DragonRepository dragonRepository;
    private DragonRegistry dragonRegistry;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        try {
            databaseManager = new DatabaseManager(this);
            databaseManager.open();
            dragonRepository = new DragonRepository(databaseManager.getConnection());
            dragonRegistry = DragonRegistry.fromConfig(getConfig());
        } catch (Exception exception) {
            getLogger().log(Level.SEVERE, "Could not initialize ARKMC shared engine. Disabling plugin.", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        PluginCommand command = Objects.requireNonNull(getCommand("arkmc"), "Missing arkmc command in plugin.yml");
        command.setExecutor(new ARKMCCommand(this));
        getLogger().info("Loaded " + dragonRegistry.size() + " dragon species into the registry.");
        getLogger().info("ARKMC " + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) databaseManager.close();
        getLogger().info("ARKMC disabled.");
    }

    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public DragonRepository getDragonRepository() { return dragonRepository; }
    public DragonRegistry getDragonRegistry() { return dragonRegistry; }

    public void reloadARKMC() {
        reloadConfig();
        dragonRegistry = DragonRegistry.fromConfig(getConfig());
    }
}
