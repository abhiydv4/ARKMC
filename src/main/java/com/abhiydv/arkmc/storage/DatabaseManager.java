package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.ARKMCPlugin;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseManager implements AutoCloseable {
    private final ARKMCPlugin plugin;
    private Connection connection;

    public DatabaseManager(ARKMCPlugin plugin) { this.plugin = plugin; }

    public void open() throws SQLException {
        File folder = plugin.getDataFolder();
        if (!folder.exists() && !folder.mkdirs()) throw new SQLException("Could not create plugin data directory");
        File databaseFile = new File(folder, "arkmc.db");
        connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS dragons (
                    dragon_id TEXT PRIMARY KEY,
                    species TEXT NOT NULL,
                    world_uuid TEXT,
                    x REAL, y REAL, z REAL,
                    owner_uuid TEXT,
                    custom_name TEXT,
                    level INTEGER NOT NULL DEFAULT 1,
                    health REAL NOT NULL DEFAULT 100.0,
                    max_health REAL NOT NULL DEFAULT 100.0,
                    tame_state TEXT NOT NULL DEFAULT 'WILD',
                    behaviour TEXT NOT NULL DEFAULT 'HOSTILE',
                    data_json TEXT NOT NULL DEFAULT '{}',
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS arkmc_schema (version INTEGER PRIMARY KEY, applied_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT OR IGNORE INTO arkmc_schema(version) VALUES (1)");
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS dragon_death_claims (
                    dragon_id TEXT PRIMARY KEY,
                    claimed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS fire_dragon_nests (
                    nest_id TEXT PRIMARY KEY,
                    world_uuid TEXT NOT NULL,
                    x REAL NOT NULL,
                    y REAL NOT NULL,
                    z REAL NOT NULL,
                    protection_radius REAL NOT NULL,
                    egg_id TEXT,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_dragons_world_species ON dragons(world_uuid, species)");
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_dragons_owner ON dragons(owner_uuid)");
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_fire_nests_world ON fire_dragon_nests(world_uuid)");
            statement.executeUpdate("INSERT OR IGNORE INTO arkmc_schema(version) VALUES (2)");
        }
        plugin.getLogger().info("SQLite database initialized (schema version 2).");
    }

    public Connection getConnection() {
        if (connection == null) throw new IllegalStateException("Database is not open");
        return connection;
    }

    @Override
    public void close() {
        if (connection == null) return;
        try {
            connection.close();
            plugin.getLogger().info("SQLite database closed.");
        } catch (SQLException exception) {
            plugin.getLogger().severe("Could not close SQLite database: " + exception.getMessage());
        } finally {
            connection = null;
        }
    }
}
