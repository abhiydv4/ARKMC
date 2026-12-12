package com.abhiydv.arkmc;

import com.abhiydv.arkmc.storage.DatabaseManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

public final class ARKMCPlugin extends JavaPlugin {
    private DatabaseManager databaseManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        try {
            databaseManager = new DatabaseManager(this);
            databaseManager.open();
        } catch (Exception exception) {
            getLogger().log(Level.SEVERE, "Could not initialize ARKMC storage. Disabling plugin.", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        PluginCommand command = Objects.requireNonNull(getCommand("arkmc"), "Missing arkmc command in plugin.yml");
        command.setExecutor(new ARKMCCommand(this));
        getLogger().info("ARKMC " + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) databaseManager.close();
        getLogger().info("ARKMC disabled.");
    }

    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public void reloadARKMC() { reloadConfig(); }
}
