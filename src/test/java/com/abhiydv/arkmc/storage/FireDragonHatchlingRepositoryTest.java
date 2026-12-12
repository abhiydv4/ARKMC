package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.fire.FireDragonEggState;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonHatchlingRepositoryTest {
    private Connection database() throws Exception {
        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE fire_dragon_eggs (
                        egg_id TEXT PRIMARY KEY, nest_id TEXT NOT NULL, world_uuid TEXT,
                        x REAL, y REAL, z REAL, state TEXT NOT NULL,
                        incubation_progress REAL NOT NULL DEFAULT 0.0,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE fire_dragon_hatchlings (
                        hatchling_id TEXT PRIMARY KEY, egg_id TEXT NOT NULL UNIQUE,
                        world_uuid TEXT NOT NULL, x REAL NOT NULL, y REAL NOT NULL, z REAL NOT NULL,
                        entity_uuid TEXT UNIQUE, state TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }
        return connection;
    }

    private UUID insertReadyEgg(Connection connection) throws Exception {
        UUID eggId = UUID.randomUUID();
        try (var insert = connection.prepareStatement("""
                INSERT INTO fire_dragon_eggs(egg_id,nest_id,world_uuid,x,y,z,state,incubation_progress)
                VALUES(?,?,?,12.0,70.0,-4.0,'INCUBATING',1.0)
                """)) {
            insert.setString(1, eggId.toString());
            insert.setString(2, UUID.randomUUID().toString());
            insert.setString(3, UUID.randomUUID().toString());
            insert.executeUpdate();
        }
        return eggId;
    }

    @Test
    void claimsFullyIncubatedEggExactlyOnceAndCreatesPendingSpawn() throws Exception {
        try (Connection connection = database()) {
            FireDragonHatchlingRepository repository = new FireDragonHatchlingRepository(connection);
            UUID eggId = insertReadyEgg(connection);
            UUID hatchlingId = UUID.randomUUID();

            assertTrue(repository.claimReadyEgg(eggId, hatchlingId));
            assertFalse(repository.claimReadyEgg(eggId, UUID.randomUUID()));
            assertEquals(FireDragonEggState.HATCHED, FireDragonEggState.valueOf(
                    scalar(connection, "SELECT state FROM fire_dragon_eggs WHERE egg_id='" + eggId + "'")));
            var pending = repository.findPending();
            assertEquals(1, pending.size());
            assertEquals(hatchlingId, pending.getFirst().hatchlingId());
            assertEquals(12.0, pending.getFirst().x());
        }
    }

    @Test
    void refusesEggThatHasNotFinishedIncubating() throws Exception {
        try (Connection connection = database()) {
            FireDragonHatchlingRepository repository = new FireDragonHatchlingRepository(connection);
            UUID eggId = insertReadyEgg(connection);
            try (var update = connection.prepareStatement(
                    "UPDATE fire_dragon_eggs SET incubation_progress=0.99 WHERE egg_id=?")) {
                update.setString(1, eggId.toString());
                update.executeUpdate();
            }
            assertFalse(repository.claimReadyEgg(eggId, UUID.randomUUID()));
            assertTrue(repository.findPending().isEmpty());
        }
    }

    @Test
    void pendingRequestCanBeMarkedSpawnedOnlyOnce() throws Exception {
        try (Connection connection = database()) {
            FireDragonHatchlingRepository repository = new FireDragonHatchlingRepository(connection);
            UUID eggId = insertReadyEgg(connection);
            UUID hatchlingId = UUID.randomUUID();
            UUID entityId = UUID.randomUUID();
            assertTrue(repository.claimReadyEgg(eggId, hatchlingId));
            assertTrue(repository.markSpawned(hatchlingId, entityId));
            assertFalse(repository.markSpawned(hatchlingId, UUID.randomUUID()));
            assertTrue(repository.findPending().isEmpty());
        }
    }

    private String scalar(Connection connection, String sql) throws Exception {
        try (var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }
}
