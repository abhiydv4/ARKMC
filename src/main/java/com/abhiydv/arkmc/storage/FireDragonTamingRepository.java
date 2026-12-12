package com.abhiydv.arkmc.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** Durable torpor and taming progress for Fire Dragon prototypes. */
public final class FireDragonTamingRepository {
    public record Progress(double torpor, double tamingProgress) {
        public Progress {
            if (!Double.isFinite(torpor) || torpor < 0.0 || !Double.isFinite(tamingProgress)
                    || tamingProgress < 0.0 || tamingProgress > 1.0) {
                throw new IllegalArgumentException("Invalid taming progress");
            }
        }
    }

    private final Connection connection;
    public FireDragonTamingRepository(Connection connection) { this.connection = connection; }

    public void save(UUID dragonId, Progress progress) throws SQLException {
        String sql = """
                INSERT INTO fire_dragon_taming(dragon_id,torpor,taming_progress,updated_at)
                VALUES(?,?,?,CURRENT_TIMESTAMP)
                ON CONFLICT(dragon_id) DO UPDATE SET
                    torpor=excluded.torpor,taming_progress=excluded.taming_progress,
                    updated_at=CURRENT_TIMESTAMP
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, dragonId.toString());
            statement.setDouble(2, progress.torpor());
            statement.setDouble(3, progress.tamingProgress());
            statement.executeUpdate();
        }
    }

    public Progress find(UUID dragonId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT torpor,taming_progress FROM fire_dragon_taming WHERE dragon_id=?")) {
            statement.setString(1, dragonId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? new Progress(result.getDouble(1), result.getDouble(2)) : null;
            }
        }
    }

    public void delete(UUID dragonId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM fire_dragon_taming WHERE dragon_id=?")) {
            statement.setString(1, dragonId.toString());
            statement.executeUpdate();
        }
    }
}
