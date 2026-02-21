package ru.antag0nis1.peakbans.core;

import ru.antag0nis1.peakbans.PeakBansPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PunishmentManager {

    private final PeakBansPlugin plugin;

    public PunishmentManager(PeakBansPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Асинхронно получает активное наказание для игрока
     */
    public CompletableFuture<Punishment> getActivePunishment(UUID targetUuid, PunishmentType type) {
        return CompletableFuture.supplyAsync(() -> {
            String query = "SELECT * FROM peakbans_punishments WHERE uuid = ? AND type = ? AND active = 1 ORDER BY id DESC LIMIT 1;";
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {
                
                stmt.setString(1, targetUuid.toString());
                stmt.setString(2, type.name());
                
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        Punishment punishment = new Punishment(
                                rs.getInt("id"),
                                UUID.fromString(rs.getString("uuid")),
                                PunishmentType.valueOf(rs.getString("type")),
                                rs.getString("reason"),
                                UUID.fromString(rs.getString("admin_uuid")),
                                rs.getLong("timestamp"),
                                rs.getLong("expires"),
                                rs.getBoolean("active")
                        );
                        
                        if (punishment.hasExpired()) {
                            revokePunishmentSync(punishment.getId());
                            return null;
                        }
                        
                        return punishment;
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to fetch punishment for " + targetUuid);
                e.printStackTrace();
            }
            return null;
        });
    }

    /**
     * Асинхронно сохраняет новое наказание в базу данных
     */
    public CompletableFuture<Void> savePunishment(Punishment punishment) {
        return CompletableFuture.runAsync(() -> {
            String query = "INSERT INTO peakbans_punishments (uuid, type, reason, admin_uuid, timestamp, expires, active) VALUES (?, ?, ?, ?, ?, ?, ?);";
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {
                
                stmt.setString(1, punishment.getTargetUuid().toString());
                stmt.setString(2, punishment.getType().name());
                stmt.setString(3, punishment.getReason());
                stmt.setString(4, punishment.getAdminUuid().toString());
                stmt.setLong(5, punishment.getTimestamp());
                stmt.setLong(6, punishment.getExpires());
                stmt.setBoolean(7, punishment.isActive());
                
                stmt.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to save punishment for " + punishment.getTargetUuid());
                e.printStackTrace();
            }
        });
    }

    /**
     * Синхронный отзыв наказания (используется внутри CompletableFuture)
     */
    private void revokePunishmentSync(int id) {
        String query = "UPDATE peakbans_punishments SET active = 0 WHERE id = ?;";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to revoke punishment ID: " + id);
            e.printStackTrace();
        }
    }

    /**
     * Асинхронно отзывает активное наказание по типу
     */
    public CompletableFuture<Boolean> revokeActivePunishment(UUID targetUuid, PunishmentType type) {
        return CompletableFuture.supplyAsync(() -> {
            String query = "UPDATE peakbans_punishments SET active = 0 WHERE uuid = ? AND type = ? AND active = 1;";
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {
                
                stmt.setString(1, targetUuid.toString());
                stmt.setString(2, type.name());
                
                int updated = stmt.executeUpdate();
                return updated > 0;
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to revoke " + type.name() + " for " + targetUuid);
                e.printStackTrace();
                return false;
            }
        });
    }
}
