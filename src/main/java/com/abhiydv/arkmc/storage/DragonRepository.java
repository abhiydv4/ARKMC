package com.abhiydv.arkmc.storage;

import com.abhiydv.arkmc.dragon.DragonBehavior;
import com.abhiydv.arkmc.dragon.DragonIdentity;
import com.abhiydv.arkmc.dragon.DragonSpecies;
import com.abhiydv.arkmc.dragon.DragonTameState;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** SQLite persistence for stable dragon identity and the exactly-once death claim. */
public final class DragonRepository {
    private final Connection connection;

    public DragonRepository(Connection connection) {
        this.connection = connection;
    }

    public void save(DragonIdentity dragon) throws SQLException {
        String sql = """
                INSERT INTO dragons (
                    dragon_id, species, world_uuid, x, y, z, owner_uuid, custom_name,
                    level, health, max_health, tame_state, behaviour, data_json, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '{}', CURRENT_TIMESTAMP)
                ON CONFLICT(dragon_id) DO UPDATE SET
                    species=excluded.species, world_uuid=excluded.world_uuid,
                    x=excluded.x, y=excluded.y, z=excluded.z,
                    owner_uuid=excluded.owner_uuid, custom_name=excluded.custom_name,
                    level=excluded.level, health=excluded.health, max_health=excluded.max_health,
                    tame_state=excluded.tame_state, behaviour=excluded.behaviour,
                    updated_at=CURRENT_TIMESTAMP
                WHERE dragons.tame_state <> 'DEAD'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, dragon.dragonId().toString());
            statement.setString(2, dragon.species().id());
            statement.setString(3, dragon.worldId().toString());
            statement.setDouble(4, dragon.x());
            statement.setDouble(5, dragon.y());
            statement.setDouble(6, dragon.z());
            statement.setString(7, dragon.ownerId() == null ? null : dragon.ownerId().toString());
            statement.setString(8, dragon.customName());
            statement.setInt(9, dragon.level());
            statement.setDouble(10, dragon.health());
            statement.setDouble(11, dragon.maxHealth());
            statement.setString(12, dragon.tameState().name());
            statement.setString(13, dragon.behavior().name());
            statement.executeUpdate();
        }
    }


    public DragonIdentity findById(UUID dragonId) throws SQLException {
        String sql = "SELECT * FROM dragons WHERE dragon_id=?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, dragonId.toString());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                String owner = result.getString("owner_uuid");
                return new DragonIdentity(
                        UUID.fromString(result.getString("dragon_id")),
                        DragonSpecies.fromId(result.getString("species")),
                        UUID.fromString(result.getString("world_uuid")),
                        result.getDouble("x"), result.getDouble("y"), result.getDouble("z"),
                        owner == null ? null : UUID.fromString(owner),
                        result.getString("custom_name"),
                        result.getInt("level"),
                        result.getDouble("health"),
                        result.getDouble("max_health"),
                        DragonTameState.valueOf(result.getString("tame_state")),
                        DragonBehavior.valueOf(result.getString("behaviour"))
                );
            }
        }
    }

    public List<DragonIdentity> findActive() throws SQLException {
        List<DragonIdentity> dragons = new ArrayList<>();
        String sql = "SELECT * FROM dragons WHERE tame_state <> 'DEAD'";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                String owner = result.getString("owner_uuid");
                String name = result.getString("custom_name");
                dragons.add(new DragonIdentity(
                        UUID.fromString(result.getString("dragon_id")),
                        DragonSpecies.fromId(result.getString("species")),
                        UUID.fromString(result.getString("world_uuid")),
                        result.getDouble("x"), result.getDouble("y"), result.getDouble("z"),
                        owner == null ? null : UUID.fromString(owner),
                        name,
                        result.getInt("level"),
                        result.getDouble("health"),
                        result.getDouble("max_health"),
                        DragonTameState.valueOf(result.getString("tame_state")),
                        DragonBehavior.valueOf(result.getString("behaviour"))
                ));
            }
        }
        return List.copyOf(dragons);
    }

    /**
     * Atomically marks a dragon dead and reserves its one permitted loot generation.
     * Returns false if another death callback already claimed it.
     */
    public boolean claimDeathAndDrops(UUID dragonId) throws SQLException {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            int changed;
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE dragons SET tame_state='DEAD', updated_at=CURRENT_TIMESTAMP " +
                            "WHERE dragon_id=? AND tame_state <> 'DEAD'")) {
                update.setString(1, dragonId.toString());
                changed = update.executeUpdate();
            }
            if (changed != 1) {
                connection.rollback();
                return false;
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT OR IGNORE INTO dragon_death_claims(dragon_id) VALUES (?)")) {
                insert.setString(1, dragonId.toString());
                if (insert.executeUpdate() != 1) {
                    connection.rollback();
                    return false;
                }
            }
            connection.commit();
            return true;
        } catch (SQLException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }
}
