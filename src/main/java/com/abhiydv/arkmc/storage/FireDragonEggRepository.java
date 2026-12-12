package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.fire.FireDragonEgg;
import com.abhiydv.arkmc.dragon.fire.FireDragonEggState;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/** Transactional SQLite lifecycle storage for unique Fire Dragon eggs. */
public final class FireDragonEggRepository {
    private final Connection connection;

    public FireDragonEggRepository(Connection connection) {
        this.connection = connection;
    }

    /**
     * Creates exactly one egg for a nest and links both records in one transaction.
     * A nest whose egg_id is already populated cannot produce another egg.
     */
    public boolean createForNest(UUID nestId, UUID eggId) throws SQLException {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            UUID worldId;
            double x;
            double y;
            double z;
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT world_uuid, x, y, z, egg_id FROM fire_dragon_nests WHERE nest_id=?")) {
                query.setString(1, nestId.toString());
                try (ResultSet result = query.executeQuery()) {
                    if (!result.next() || result.getString("egg_id") != null) {
                        connection.rollback();
                        return false;
                    }
                    worldId = UUID.fromString(result.getString("world_uuid"));
                    x = result.getDouble("x");
                    y = result.getDouble("y");
                    z = result.getDouble("z");
                }
            }
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO fire_dragon_eggs(egg_id, nest_id, world_uuid, x, y, z, state, incubation_progress)
                    VALUES (?, ?, ?, ?, ?, ?, 'IN_NEST', 0.0)
                    """)) {
                insert.setString(1, eggId.toString());
                insert.setString(2, nestId.toString());
                insert.setString(3, worldId.toString());
                insert.setDouble(4, x);
                insert.setDouble(5, y);
                insert.setDouble(6, z);
                insert.executeUpdate();
            }
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE fire_dragon_nests SET egg_id=? WHERE nest_id=? AND egg_id IS NULL")) {
                update.setString(1, eggId.toString());
                update.setString(2, nestId.toString());
                if (update.executeUpdate() != 1) {
                    connection.rollback();
                    return false;
                }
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

    /** Finds a live egg occupying an exact block coordinate. */
    public Optional<FireDragonEgg> findAt(UUID worldId, int blockX, int blockY, int blockZ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT * FROM fire_dragon_eggs
                WHERE world_uuid=? AND x=? AND y=? AND z=? AND state IN ('PLACED','INCUBATING')
                """)) {
            statement.setString(1, worldId.toString());
            statement.setInt(2, blockX);
            statement.setInt(3, blockY);
            statement.setInt(4, blockZ);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readEgg(result)) : Optional.empty();
            }
        }
    }

    /** Lists eggs whose authoritative state says they occupy a world block. */
    public java.util.List<FireDragonEgg> findPlacedEggs() throws SQLException {
        java.util.List<FireDragonEgg> eggs = new java.util.ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM fire_dragon_eggs WHERE state IN ('PLACED','INCUBATING') ORDER BY egg_id");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) eggs.add(readEgg(result));
        }
        return eggs;
    }

    public Optional<FireDragonEgg> find(UUID eggId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM fire_dragon_eggs WHERE egg_id=?")) {
            statement.setString(1, eggId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readEgg(result)) : Optional.empty();
            }
        }
    }

    /**
     * Compare-and-set lifecycle transition. Only the declared forward transitions are accepted.
     * ITEM has no world location; PLACED and INCUBATING require one.
     */
    public boolean transition(UUID eggId, FireDragonEggState expected, FireDragonEggState target,
                              UUID worldId, Double x, Double y, Double z) throws SQLException {
        if (!isAllowedTransition(expected, target)) {
            throw new IllegalArgumentException("Invalid egg transition: " + expected + " -> " + target);
        }
        FireDragonEgg validated = new FireDragonEgg(eggId, UUID.randomUUID(), worldId, target, 0.0, x, y, z);
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE fire_dragon_eggs
                SET state=?, world_uuid=?, x=?, y=?, z=?
                WHERE egg_id=? AND state=?
                """)) {
            statement.setString(1, target.name());
            statement.setString(2, validated.worldId() == null ? null : validated.worldId().toString());
            if (validated.x() == null) {
                statement.setNull(3, java.sql.Types.REAL);
                statement.setNull(4, java.sql.Types.REAL);
                statement.setNull(5, java.sql.Types.REAL);
            } else {
                statement.setDouble(3, validated.x());
                statement.setDouble(4, validated.y());
                statement.setDouble(5, validated.z());
            }
            statement.setString(6, eggId.toString());
            statement.setString(7, expected.name());
            return statement.executeUpdate() == 1;
        }
    }

    /** Monotonic progress update. Returns false if the egg is not incubating or progress is stale. */
    public boolean updateIncubationProgress(UUID eggId, double progress) throws SQLException {
        if (!Double.isFinite(progress) || progress < 0.0 || progress > 1.0) {
            throw new IllegalArgumentException("Incubation progress must be between 0 and 1");
        }
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE fire_dragon_eggs SET incubation_progress=?
                WHERE egg_id=? AND state='INCUBATING' AND incubation_progress<=?
                """)) {
            statement.setDouble(1, progress);
            statement.setString(2, eggId.toString());
            statement.setDouble(3, progress);
            return statement.executeUpdate() == 1;
        }
    }

    private boolean isAllowedTransition(FireDragonEggState expected, FireDragonEggState target) {
        return (expected == FireDragonEggState.IN_NEST && target == FireDragonEggState.ITEM)
                || (expected == FireDragonEggState.ITEM && target == FireDragonEggState.PLACED)
                || (expected == FireDragonEggState.PLACED && target == FireDragonEggState.ITEM)
                || (expected == FireDragonEggState.INCUBATING && target == FireDragonEggState.ITEM)
                || (expected == FireDragonEggState.PLACED && target == FireDragonEggState.INCUBATING)
                || (expected == FireDragonEggState.INCUBATING && target == FireDragonEggState.HATCHED)
                || ((expected == FireDragonEggState.IN_NEST || expected == FireDragonEggState.ITEM
                || expected == FireDragonEggState.PLACED || expected == FireDragonEggState.INCUBATING)
                && target == FireDragonEggState.DESTROYED);
    }

    private FireDragonEgg readEgg(ResultSet result) throws SQLException {
        String world = result.getString("world_uuid");
        double xValue = result.getDouble("x");
        Double x = result.wasNull() ? null : xValue;
        double yValue = result.getDouble("y");
        Double y = result.wasNull() ? null : yValue;
        double zValue = result.getDouble("z");
        Double z = result.wasNull() ? null : zValue;
        return new FireDragonEgg(
                UUID.fromString(result.getString("egg_id")),
                UUID.fromString(result.getString("nest_id")),
                world == null ? null : UUID.fromString(world),
                FireDragonEggState.valueOf(result.getString("state")),
                result.getDouble("incubation_progress"), x, y, z
        );
    }
}
