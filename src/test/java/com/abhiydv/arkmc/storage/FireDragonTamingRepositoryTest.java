package com.abhiydv.arkmc.storage;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FireDragonTamingRepositoryTest {
    private Connection database() throws Exception {
        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE fire_dragon_taming (
                        dragon_id TEXT PRIMARY KEY,
                        torpor REAL NOT NULL CHECK(torpor >= 0.0),
                        taming_progress REAL NOT NULL CHECK(taming_progress >= 0.0 AND taming_progress <= 1.0),
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }
        return connection;
    }

    @Test void persistsAndUpdatesTorporAndTamingProgress() throws Exception {
        try (Connection connection = database()) {
            FireDragonTamingRepository repository = new FireDragonTamingRepository(connection);
            UUID dragonId = UUID.randomUUID();
            repository.save(dragonId, new FireDragonTamingRepository.Progress(100.0, 0.2));
            assertEquals(new FireDragonTamingRepository.Progress(100.0, 0.2), repository.find(dragonId));
            repository.save(dragonId, new FireDragonTamingRepository.Progress(75.0, 0.8));
            assertEquals(new FireDragonTamingRepository.Progress(75.0, 0.8), repository.find(dragonId));
            assertTrue(repository.delete(dragonId) == false || repository.find(dragonId) == null);
        }
    }

    @Test void rejectsInvalidPersistentProgress() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> new FireDragonTamingRepository.Progress(-1.0, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new FireDragonTamingRepository.Progress(1.0, 1.1));
        try (Connection connection = database()) {
            FireDragonTamingRepository repository = new FireDragonTamingRepository(connection);
            assertThrows(IllegalArgumentException.class,
                    () -> repository.save(UUID.randomUUID(), new FireDragonTamingRepository.Progress(1.0, -0.1)));
        }
    }
}
