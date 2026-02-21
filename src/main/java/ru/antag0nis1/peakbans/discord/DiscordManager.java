package ru.antag0nis1.peakbans.discord;

import org.bukkit.Bukkit;
import ru.antag0nis1.peakbans.PeakBansPlugin;

import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public class DiscordManager {

    private final PeakBansPlugin plugin;
    private final String webhookUrl;
    private final boolean enabled;
    private String jsonTemplate;

    public DiscordManager(PeakBansPlugin plugin) {
        this.plugin = plugin;
        this.enabled = plugin.getConfigManager().getConfig().getBoolean("discord.enabled", false);
        this.webhookUrl = plugin.getConfigManager().getConfig().getString("discord.webhook-url", "");
        
        loadJsonTemplate();
    }

    private void loadJsonTemplate() {
        if (!enabled) return;
        
        try {
            Path path = plugin.getDataFolder().toPath().resolve("discord.json");
            if (Files.exists(path)) {
                this.jsonTemplate = Files.readString(path, StandardCharsets.UTF_8);
            } else {
                plugin.getLogger().warning("discord.json not found!");
                this.jsonTemplate = "{}";
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to load discord.json!");
            e.printStackTrace();
            this.jsonTemplate = "{}";
        }
    }

    /**
     * Асинхронно отправляет Webhook в Discord
     */
    public void sendWebhook(String typeKey, String playerName, String playerUuid, String adminName, String reason, String duration) {
        if (!enabled || webhookUrl.isEmpty() || jsonTemplate.isEmpty()) return;

        CompletableFuture.runAsync(() -> {
            try {
                // Извлекаем только нужный блок (bans, mutes) из общего JSON.
                // Для простоты мы сделаем примитивный JSON-парсер/реплейсер или воспользуемся Gson.
                // Т.к. Spigot/Paper имеет встроенный Gson:
                com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(jsonTemplate).getAsJsonObject();
                if (!root.has(typeKey)) return;
                
                com.google.gson.JsonObject payload = root.getAsJsonObject(typeKey);
                
                // Заменяем плейсхолдеры в сыром JSON
                String finalJson = payload.toString()
                        .replace("%player%", escapeJson(playerName))
                        .replace("%player_uuid%", playerUuid)
                        .replace("%admin%", escapeJson(adminName))
                        .replace("%reason%", escapeJson(reason))
                        .replace("%duration%", escapeJson(duration))
                        .replace("%timestamp%", java.time.Instant.now().toString());

                // Отправка POST запроса
                URL url = new URL(webhookUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.addRequestProperty("Content-Type", "application/json");
                connection.addRequestProperty("User-Agent", "PeakBans");
                connection.setDoOutput(true);
                connection.setRequestMethod("POST");

                try (OutputStream stream = connection.getOutputStream()) {
                    stream.write(finalJson.getBytes(StandardCharsets.UTF_8));
                    stream.flush();
                }

                int responseCode = connection.getResponseCode();
                if (responseCode < 200 || responseCode >= 300) {
                    plugin.getLogger().warning("Discord Webhook responded with code: " + responseCode);
                }
                
                connection.disconnect();

            } catch (Exception e) {
                plugin.getLogger().severe("Failed to send Discord Webhook!");
                e.printStackTrace();
            }
        });
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\b", "\\b")
                   .replace("\f", "\\f")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
