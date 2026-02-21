package ru.antag0nis1.peakbans.database;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private final JavaPlugin plugin;
    private final String url;

    public DatabaseManager(JavaPlugin plugin) {
        this.plugin = plugin;
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        
        File databaseFile = new File(dataFolder, "database.db");
        this.url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
    }

    public void init() {
        try {
            // Загружаем драйвер SQLite
            Class.forName("org.sqlite.JDBC");
            
            // Создаем таблицы
            try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
                String createPunishmentsTable = "CREATE TABLE IF NOT EXISTS peakbans_punishments ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + "uuid VARCHAR(36) NOT NULL,"
                        + "type VARCHAR(16) NOT NULL,"
                        + "reason TEXT NOT NULL,"
                        + "admin_uuid VARCHAR(36) NOT NULL,"
                        + "timestamp BIGINT NOT NULL,"
                        + "expires BIGINT NOT NULL," // -1 for permanent
                        + "active BOOLEAN NOT NULL DEFAULT 1"
                        + ");";
                stmt.execute(createPunishmentsTable);

                String createMarksTable = "CREATE TABLE IF NOT EXISTS peakbans_marks ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + "uuid VARCHAR(36) NOT NULL,"
                        + "mark_text TEXT NOT NULL,"
                        + "admin_uuid VARCHAR(36) NOT NULL,"
                        + "timestamp BIGINT NOT NULL"
                        + ");";
                stmt.execute(createMarksTable);
                
                plugin.getLogger().info("SQLite Database initialized successfully.");
            }
        } catch (ClassNotFoundException | SQLException e) {
            plugin.getLogger().severe("Failed to initialize SQLite database!");
            e.printStackTrace();
        }
    }

    /**
     * Возвращает новое подключение к БД.
     * Обязательно использовать внутри блока try-with-resources.
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }
}
