package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.fire.FireDragonEgg;
import com.abhiydv.arkmc.dragon.fire.FireDragonEggState;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Durable, idempotent hatch claims. A PENDING row is an outbox entry for world spawning. */
public final class FireDragonHatchlingRepository {
    public record PendingHatchling(UUID hatchlingId, UUID eggId, UUID worldId, double x, double y, double z) {}

    private final Connection connection;

    public FireDragonHatchlingRepository(Connection connection) {
        this.connection = connection;
    }

    /** Atomically consumes a fully incubated egg and creates one durable hatchling spawn request. */
    public boolean claimReadyEgg(UUID eggId, UUID hatchlingId) throws SQLException {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            UUID worldId;
            double x, y, z;
            try (PreparedStatement query = connection.prepareStatement("""
                    SELECT world_uuid, x, y, z FROM fire_dragon_eggs
                    WHERE egg_id=? AND state='INCUBATING' AND incubation_progress>=1.0
                    """)) {
                query.setString(1, eggId.toString());
                try (ResultSet result = query.executeQuery()) {
                    if (!result.next()) {
                        connection.rollback();
                        return false;
                    }
                    worldId = UUID.fromString(result.getString("world_uuid"));
                    x = result.getDouble("x");
                    y = result.getDouble("y");
                    z = result.getDouble("z");
                }
            }
            try (PreparedStatement update = connection.prepareStatement("""
                    UPDATE fire_dragon_eggs SET state='HATCHED', world_uuid=NULL, x=NULL, y=NULL, z=NULL,
                    updated_at=CURRENT_TIMESTAMP
                    WHERE egg_id=? AND state='INCUBATING' AND incubation_progress>=1.0
                    """)) {
                update.setString(1, eggId.toString());
                if (update.executeUpdate() != 1) {
                    connection.rollback();
                    return false;
                }
            }
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO fire_dragon_hatchlings(hatchling_id, egg_id, world_uuid, x, y, z, state)
                    VALUES (?, ?, ?, ?, ?, ?, 'PENDING')
                    """)) {
                insert.setString(1, hatchlingId.toString());
                insert.setString(2, eggId.toString());
                insert.setString(3, worldId.toString());
                insert.setDouble(4, x);
                insert.setDouble(5, y);
                insert.setDouble(6, z);
                insert.executeUpdate();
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

    public List<PendingHatchling> findPending() throws SQLException {
        List<PendingHatchling> pending = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM fire_dragon_hatchlings WHERE state='PENDING' ORDER BY hatchling_id");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                pending.add(new PendingHatchling(
                        UUID.fromString(result.getString("hatchling_id")),
                        UUID.fromString(result.getString("egg_id")),
                        UUID.fromString(result.getString("world_uuid")),
                        result.getDouble("x"), result.getDouble("y"), result.getDouble("z")));
            }
        }
        return pending;
    }

    public boolean markSpawned(UUID hatchlingId, UUID entityId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE fire_dragon_hatchlings SET state='SPAWNED', entity_uuid=?, updated_at=CURRENT_TIMESTAMP
                WHERE hatchling_id=? AND state='PENDING'
                """)) {
            statement.setString(1, entityId.toString());
            statement.setString(2, hatchlingId.toString());
            return statement.executeUpdate() == 1;
        }
    }
}
