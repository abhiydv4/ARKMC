package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.fire.FireDragonNest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** SQLite persistence and spacing enforcement for Fire Dragon nests. */
public final class FireDragonNestRepository {
    private final Connection connection;

    public FireDragonNestRepository(Connection connection) {
        this.connection = connection;
    }

    /**
     * Inserts a nest only when no nest in the same world is closer than minSpacing.
     * The spacing check and insert share one transaction.
     */
    public boolean createIfSpaced(FireDragonNest nest, double minSpacing) throws SQLException {
        if (!Double.isFinite(minSpacing) || minSpacing < 0.0) {
            throw new IllegalArgumentException("Minimum nest spacing must be finite and non-negative");
        }
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            if (findNearestDistanceInTransaction(nest.worldId(), nest.x(), nest.y(), nest.z()) < minSpacing) {
                connection.rollback();
                return false;
            }
            String sql = """
                    INSERT INTO fire_dragon_nests(nest_id, world_uuid, x, y, z, protection_radius, egg_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, nest.nestId().toString());
                statement.setString(2, nest.worldId().toString());
                statement.setDouble(3, nest.x());
                statement.setDouble(4, nest.y());
                statement.setDouble(5, nest.z());
                statement.setDouble(6, nest.protectionRadius());
                statement.setString(7, nest.eggId() == null ? null : nest.eggId().toString());
                statement.executeUpdate();
            }
            connection.commit();
            return true;
        } catch (SQLException | RuntimeException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    public Optional<FireDragonNest> find(UUID nestId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM fire_dragon_nests WHERE nest_id=?")) {
            statement.setString(1, nestId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readNest(result)) : Optional.empty();
            }
        }
    }

    public List<FireDragonNest> findAll() throws SQLException {
        List<FireDragonNest> nests = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM fire_dragon_nests ORDER BY created_at, nest_id");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) nests.add(readNest(result));
        }
        return List.copyOf(nests);
    }

    public double nearestDistance(UUID worldId, double x, double y, double z) throws SQLException {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Query coordinates must be finite");
        }
        return findNearestDistanceInTransaction(worldId, x, y, z);
    }

    public int countInWorld(UUID worldId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM fire_dragon_nests WHERE world_uuid=?")) {
            statement.setString(1, worldId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        }
    }

    public boolean delete(UUID nestId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM fire_dragon_nests WHERE nest_id=?")) {
            statement.setString(1, nestId.toString());
            return statement.executeUpdate() == 1;
        }
    }

    private double findNearestDistanceInTransaction(UUID worldId, double x, double y, double z) throws SQLException {
        double nearestSquared = Double.POSITIVE_INFINITY;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT x, y, z FROM fire_dragon_nests WHERE world_uuid=?")) {
            statement.setString(1, worldId.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    double dx = result.getDouble(1) - x;
                    double dy = result.getDouble(2) - y;
                    double dz = result.getDouble(3) - z;
                    nearestSquared = Math.min(nearestSquared, dx * dx + dy * dy + dz * dz);
                }
            }
        }
        return Math.sqrt(nearestSquared);
    }

    private FireDragonNest readNest(ResultSet result) throws SQLException {
        String egg = result.getString("egg_id");
        return new FireDragonNest(
                UUID.fromString(result.getString("nest_id")),
                UUID.fromString(result.getString("world_uuid")),
                result.getDouble("x"), result.getDouble("y"), result.getDouble("z"),
                result.getDouble("protection_radius"),
                egg == null ? null : UUID.fromString(egg)
        );
    }
}
