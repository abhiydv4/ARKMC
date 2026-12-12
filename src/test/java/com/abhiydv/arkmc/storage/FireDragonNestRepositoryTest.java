package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.fire.FireDragonNest;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonNestRepositoryTest {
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
        }
        return connection;
    }

    @Test
    void persistsAndReloadsNestAndEggIdentity() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonNestRepository repository = new FireDragonNestRepository(connection);
            UUID nestId = UUID.randomUUID();
            UUID worldId = UUID.randomUUID();
            UUID eggId = UUID.randomUUID();
            FireDragonNest nest = new FireDragonNest(nestId, worldId, 10.5, 70, -20.5, 24, eggId);

            assertTrue(repository.createIfSpaced(nest, 256));
            FireDragonNest loaded = repository.find(nestId).orElseThrow();

            assertEquals(nest, loaded);
            assertEquals(1, repository.countInWorld(worldId));
            assertEquals(0, repository.countInWorld(UUID.randomUUID()));
        }
    }

    @Test
    void rejectsNestInsideMinimumSpacingButAllowsOtherWorld() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonNestRepository repository = new FireDragonNestRepository(connection);
            UUID world = UUID.randomUUID();
            FireDragonNest first = new FireDragonNest(UUID.randomUUID(), world, 0, 64, 0, 24, null);
            FireDragonNest tooClose = new FireDragonNest(UUID.randomUUID(), world, 100, 64, 0, 24, null);
            FireDragonNest otherWorld = new FireDragonNest(UUID.randomUUID(), UUID.randomUUID(), 10, 64, 0, 24, null);

            assertTrue(repository.createIfSpaced(first, 256));
            assertFalse(repository.createIfSpaced(tooClose, 256));
            assertTrue(repository.createIfSpaced(otherWorld, 256));
            assertEquals(100.0, repository.nearestDistance(world, 100, 64, 0), 0.0001);
        }
    }

    @Test
    void supportsDeletionAndReportsNoExistingNestAsInfiniteDistance() throws Exception {
        try (Connection connection = createDatabase()) {
            FireDragonNestRepository repository = new FireDragonNestRepository(connection);
            UUID world = UUID.randomUUID();
            FireDragonNest nest = new FireDragonNest(UUID.randomUUID(), world, 1, 2, 3, 24, null);

            assertEquals(Double.POSITIVE_INFINITY, repository.nearestDistance(world, 0, 0, 0));
            assertTrue(repository.createIfSpaced(nest, 256));
            assertTrue(repository.delete(nest.nestId()));
            assertFalse(repository.delete(nest.nestId()));
            assertEquals(0, repository.countInWorld(world));
        }
    }

    @Test
    void validatesNestCoordinatesAndSpacing() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> new FireDragonNest(UUID.randomUUID(), UUID.randomUUID(), Double.NaN, 0, 0, 24, null));
        assertThrows(IllegalArgumentException.class,
                () -> new FireDragonNest(UUID.randomUUID(), UUID.randomUUID(), 0, 0, 0, 0, null));
        try (Connection connection = createDatabase()) {
            FireDragonNestRepository repository = new FireDragonNestRepository(connection);
            assertThrows(IllegalArgumentException.class, () -> repository.createIfSpaced(
                    new FireDragonNest(UUID.randomUUID(), UUID.randomUUID(), 0, 0, 0, 24, null), -1));
        }
    }
}
