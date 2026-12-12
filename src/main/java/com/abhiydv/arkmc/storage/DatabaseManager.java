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
            // SQLite disables FK enforcement by default. Enable it before any writes on this connection.
            statement.execute("PRAGMA foreign_keys = ON");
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
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS fire_dragon_eggs (
                    egg_id TEXT PRIMARY KEY,
                    nest_id TEXT NOT NULL UNIQUE,
                    world_uuid TEXT,
                    x REAL, y REAL, z REAL,
                    state TEXT NOT NULL CHECK(state IN ('IN_NEST','ITEM','PLACED','INCUBATING','HATCHED','DESTROYED')),
                    incubation_progress REAL NOT NULL DEFAULT 0.0 CHECK(incubation_progress >= 0.0 AND incubation_progress <= 1.0),
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY(nest_id) REFERENCES fire_dragon_nests(nest_id)
                )
                """);
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_fire_eggs_state ON fire_dragon_eggs(state)");
            statement.executeUpdate("INSERT OR IGNORE INTO arkmc_schema(version) VALUES (2)");
            statement.executeUpdate("INSERT OR IGNORE INTO arkmc_schema(version) VALUES (3)");
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS fire_dragon_hatchlings (
                    hatchling_id TEXT PRIMARY KEY,
                    egg_id TEXT NOT NULL UNIQUE,
                    world_uuid TEXT NOT NULL,
                    x REAL NOT NULL,
                    y REAL NOT NULL,
                    z REAL NOT NULL,
                    entity_uuid TEXT UNIQUE,
                    state TEXT NOT NULL CHECK(state IN ('PENDING','SPAWNED')),
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY(egg_id) REFERENCES fire_dragon_eggs(egg_id)
                )
                """);
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_fire_hatchlings_state ON fire_dragon_hatchlings(state)");
            statement.executeUpdate("INSERT OR IGNORE INTO arkmc_schema(version) VALUES (4)");
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS fire_dragon_taming (
                    dragon_id TEXT PRIMARY KEY,
                    torpor REAL NOT NULL CHECK(torpor >= 0.0),
                    taming_progress REAL NOT NULL CHECK(taming_progress >= 0.0 AND taming_progress <= 1.0),
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            statement.executeUpdate("INSERT OR IGNORE INTO arkmc_schema(version) VALUES (5)");
        }
        plugin.getLogger().info("SQLite database initialized (schema version 5).");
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
