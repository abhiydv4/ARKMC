package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.*;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DragonRepositoryTest {
    private Connection createDatabase() throws Exception {
        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE dragons (
                    dragon_id TEXT PRIMARY KEY, species TEXT NOT NULL, world_uuid TEXT,
                    x REAL, y REAL, z REAL, owner_uuid TEXT, custom_name TEXT,
                    level INTEGER NOT NULL, health REAL NOT NULL, max_health REAL NOT NULL,
                    tame_state TEXT NOT NULL, behaviour TEXT NOT NULL,
                    data_json TEXT NOT NULL DEFAULT '{}',
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP, updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE dragon_death_claims (
                    dragon_id TEXT PRIMARY KEY,
                    claimed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
        }
        return connection;
    }

    @Test
    void savesAndReloadsDragonIdentity() throws Exception {
        try (Connection connection = createDatabase()) {
            DragonRepository repository = new DragonRepository(connection);
            UUID id = UUID.randomUUID();
            DragonIdentity dragon = new DragonIdentity(id, DragonSpecies.FIRE, UUID.randomUUID(),
                    10, 70, -5, UUID.randomUUID(), "Cinder", 4, 210, 210,
                    DragonTameState.TAMED, DragonBehavior.FOLLOW);

            repository.save(dragon);
            var loaded = repository.findActive();

            assertEquals(1, loaded.size());
            assertEquals(id, loaded.getFirst().dragonId());
            assertEquals("Cinder", loaded.getFirst().customName());
            assertEquals(DragonBehavior.FOLLOW, loaded.getFirst().behavior());
        }
    }

    @Test
    void deathAndLootCanOnlyBeClaimedOnce() throws Exception {
        try (Connection connection = createDatabase()) {
            DragonRepository repository = new DragonRepository(connection);
            UUID id = UUID.randomUUID();
            repository.save(new DragonIdentity(id, DragonSpecies.FIRE, UUID.randomUUID(),
                    0, 64, 0, null, null, 1, 180, 180,
                    DragonTameState.WILD, DragonBehavior.HOSTILE));

            assertTrue(repository.claimDeathAndDrops(id));
            assertFalse(repository.claimDeathAndDrops(id));
            // A delayed save from an old entity snapshot must never revive a dead record.
            repository.save(new DragonIdentity(id, DragonSpecies.FIRE, UUID.randomUUID(),
                    0, 64, 0, null, null, 1, 180, 180,
                    DragonTameState.WILD, DragonBehavior.HOSTILE));
            assertTrue(repository.findActive().isEmpty());
        }
    }
}
