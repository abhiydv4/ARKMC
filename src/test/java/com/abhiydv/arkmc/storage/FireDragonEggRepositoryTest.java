package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.fire.FireDragonEgg;
import com.abhiydv.arkmc.dragon.fire.FireDragonEggState;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonEggRepositoryTest {
    private Connection createDatabase() throws Exception {
        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE fire_dragon_nests (
                    nest_id TEXT PRIMARY KEY,
                    world_uuid TEXT NOT NULL,
                    x REAL NOT NULL, y REAL NOT NULL, z REAL NOT NULL,
                    protection_radius REAL NOT NULL,
                    egg_id TEXT,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE fire_dragon_eggs (
                    egg_id TEXT PRIMARY KEY,
                    nest_id TEXT NOT NULL UNIQUE,
                    world_uuid TEXT,
                    x REAL, y REAL, z REAL,
                    state TEXT NOT NULL,
                    incubation_progress REAL NOT NULL DEFAULT 0.0,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
        }
        return connection;
    }

    private UUID insertNest(Connection connection) throws Exception {
        UUID nestId = UUID.randomUUID();
        try (var statement = connection.prepareStatement("""
                INSERT INTO fire_dragon_nests(nest_id, world_uuid, x, y, z, protection_radius)
                VALUES (?, ?, 12.5, 70, -8.5, 24)
                """)) {
            statement.setString(1, nestId.toString());
            statement.setString(2, UUID.randomUUID().toString());
            statement.executeUpdate();
        }
        return nestId;
    }

    @Test
    void createsOneDurableEggAndLinksItToItsNest() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonEggRepository repository = new FireDragonEggRepository(connection);
            UUID nestId = insertNest(connection);
            UUID eggId = UUID.randomUUID();

            assertTrue(repository.createForNest(nestId, eggId));
            assertFalse(repository.createForNest(nestId, UUID.randomUUID()));

            FireDragonEgg egg = repository.find(eggId).orElseThrow();
            assertEquals(nestId, egg.nestId());
            assertEquals(FireDragonEggState.IN_NEST, egg.state());
            assertEquals(0.0, egg.incubationProgress());
            assertEquals(12.5, egg.x());
            try (var query = connection.prepareStatement("SELECT egg_id FROM fire_dragon_nests WHERE nest_id=?")) {
                query.setString(1, nestId.toString());
                try (var result = query.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(eggId.toString(), result.getString(1));
                }
            }
        }
    }

    @Test
    void compareAndSetPreventsDuplicatePickupAndSupportsPlacement() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonEggRepository repository = new FireDragonEggRepository(connection);
            UUID nestId = insertNest(connection);
            UUID eggId = UUID.randomUUID();
            assertTrue(repository.createForNest(nestId, eggId));

            assertTrue(repository.transition(eggId, FireDragonEggState.IN_NEST,
                    FireDragonEggState.ITEM, null, null, null, null));
            assertFalse(repository.transition(eggId, FireDragonEggState.IN_NEST,
                    FireDragonEggState.ITEM, null, null, null, null));

            UUID worldId = UUID.randomUUID();
            assertTrue(repository.transition(eggId, FireDragonEggState.ITEM,
                    FireDragonEggState.PLACED, worldId, 30.5, 72.0, -10.5));
            FireDragonEgg placed = repository.find(eggId).orElseThrow();
            assertEquals(FireDragonEggState.PLACED, placed.state());
            assertEquals(worldId, placed.worldId());
            assertEquals(30.5, placed.x());
        }
    }

    @Test
    void incubationProgressIsMonotonicAndHatchCanBeClaimedOnlyOnce() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonEggRepository repository = new FireDragonEggRepository(connection);
            UUID nestId = insertNest(connection);
            UUID eggId = UUID.randomUUID();
            UUID worldId = UUID.randomUUID();
            assertTrue(repository.createForNest(nestId, eggId));
            assertTrue(repository.transition(eggId, FireDragonEggState.IN_NEST,
                    FireDragonEggState.ITEM, null, null, null, null));
            assertTrue(repository.transition(eggId, FireDragonEggState.ITEM,
                    FireDragonEggState.PLACED, worldId, 0.0, 64.0, 0.0));
            assertTrue(repository.transition(eggId, FireDragonEggState.PLACED,
                    FireDragonEggState.INCUBATING, worldId, 0.0, 64.0, 0.0));

            assertTrue(repository.updateIncubationProgress(eggId, 0.45));
            assertFalse(repository.updateIncubationProgress(eggId, 0.20));
            assertTrue(repository.updateIncubationProgress(eggId, 1.0));
            assertTrue(repository.transition(eggId, FireDragonEggState.INCUBATING,
                    FireDragonEggState.HATCHED, null, null, null, null));
            assertFalse(repository.transition(eggId, FireDragonEggState.INCUBATING,
                    FireDragonEggState.HATCHED, null, null, null, null));
            assertEquals(FireDragonEggState.HATCHED, repository.find(eggId).orElseThrow().state());
        }
    }

    @Test
    void incubatingEggCanBeCollectedAndKeepsItsProgressWhenReplaced() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonEggRepository repository = new FireDragonEggRepository(connection);
            UUID nestId = insertNest(connection);
            UUID eggId = UUID.randomUUID();
            UUID worldId = UUID.randomUUID();
            assertTrue(repository.createForNest(nestId, eggId));
            assertTrue(repository.transition(eggId, FireDragonEggState.IN_NEST,
                    FireDragonEggState.ITEM, null, null, null, null));
            assertTrue(repository.transition(eggId, FireDragonEggState.ITEM,
                    FireDragonEggState.PLACED, worldId, 2.0, 65.0, 2.0));
            assertTrue(repository.transition(eggId, FireDragonEggState.PLACED,
                    FireDragonEggState.INCUBATING, worldId, 2.0, 65.0, 2.0));
            assertTrue(repository.updateIncubationProgress(eggId, 0.35));

            assertTrue(repository.transition(eggId, FireDragonEggState.INCUBATING,
                    FireDragonEggState.ITEM, null, null, null, null));
            assertTrue(repository.transition(eggId, FireDragonEggState.ITEM,
                    FireDragonEggState.PLACED, worldId, 8.0, 65.0, 8.0));
            FireDragonEgg resumed = repository.find(eggId).orElseThrow();
            assertEquals(FireDragonEggState.PLACED, resumed.state());
            assertEquals(0.35, resumed.incubationProgress(), 0.000001);
        }
    }

    @Test
    void findsPlacedEggByExactBlockAndStopsFindingAfterPickup() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonEggRepository repository = new FireDragonEggRepository(connection);
            UUID nestId = insertNest(connection);
            UUID eggId = UUID.randomUUID();
            UUID worldId = UUID.randomUUID();
            assertTrue(repository.createForNest(nestId, eggId));
            assertTrue(repository.transition(eggId, FireDragonEggState.IN_NEST,
                    FireDragonEggState.ITEM, null, null, null, null));
            assertTrue(repository.transition(eggId, FireDragonEggState.ITEM,
                    FireDragonEggState.PLACED, worldId, 30.0, 72.0, -10.0));

            assertTrue(repository.findAt(worldId, 30, 72, -10).isPresent());
            assertTrue(repository.findAt(worldId, 31, 72, -10).isEmpty());
            assertTrue(repository.transition(eggId, FireDragonEggState.PLACED,
                    FireDragonEggState.ITEM, null, null, null, null));
            assertTrue(repository.findAt(worldId, 30, 72, -10).isEmpty());
        }
    }

    @Test
    void listsPlacedEggsForRecoveryAndAllowsOneTimeDestructionClaim() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonEggRepository repository = new FireDragonEggRepository(connection);
            UUID nestId = insertNest(connection);
            UUID eggId = UUID.randomUUID();
            UUID worldId = UUID.randomUUID();
            assertTrue(repository.createForNest(nestId, eggId));
            assertTrue(repository.transition(eggId, FireDragonEggState.IN_NEST,
                    FireDragonEggState.ITEM, null, null, null, null));
            assertTrue(repository.transition(eggId, FireDragonEggState.ITEM,
                    FireDragonEggState.PLACED, worldId, 4.0, 65.0, 9.0));

            assertEquals(1, repository.findPlacedEggs().size());
            assertTrue(repository.transition(eggId, FireDragonEggState.PLACED,
                    FireDragonEggState.DESTROYED, null, null, null, null));
            assertFalse(repository.transition(eggId, FireDragonEggState.PLACED,
                    FireDragonEggState.DESTROYED, null, null, null, null));
            assertTrue(repository.findPlacedEggs().isEmpty());
            assertEquals(FireDragonEggState.DESTROYED, repository.find(eggId).orElseThrow().state());
        }
    }

    @Test
    void rejectsIllegalTransitionsAndInvalidProgress() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonEggRepository repository = new FireDragonEggRepository(connection);
            UUID eggId = UUID.randomUUID();
            assertThrows(IllegalArgumentException.class, () -> repository.transition(eggId,
                    FireDragonEggState.HATCHED, FireDragonEggState.ITEM, null, null, null, null));
            assertThrows(IllegalArgumentException.class, () -> repository.updateIncubationProgress(eggId, 1.5));
            assertThrows(IllegalArgumentException.class, () -> repository.transition(eggId,
                    FireDragonEggState.ITEM, FireDragonEggState.PLACED, UUID.randomUUID(),
                    Double.NaN, 64.0, 0.0));
        }
    }
}
