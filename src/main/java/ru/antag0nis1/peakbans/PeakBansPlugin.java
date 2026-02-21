package ru.antag0nis1.peakbans;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import ru.antag0nis1.peakbans.config.ConfigManager;
import ru.antag0nis1.peakbans.core.PunishmentManager;
import ru.antag0nis1.peakbans.database.DatabaseManager;
import ru.antag0nis1.peakbans.discord.DiscordManager;
import ru.antag0nis1.peakbans.utils.ColorUtils;

public class PeakBansPlugin extends JavaPlugin {

    private static PeakBansPlugin instance;
    private DatabaseManager databaseManager;
    private ConfigManager configManager;

    @Override
    public void onEnable() {
        instance = this;
        
        long startTime = System.currentTimeMillis();

        // 1. Загрузка конфигураций
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        // 2. Инициализация базы данных
        this.databaseManager = new DatabaseManager(this);
        this.databaseManager.init();
        
        // 3. Менеджеры
        PunishmentManager punishmentManager = new PunishmentManager(this);
        ru.antag0nis1.peakbans.discord.DiscordManager discordManager = new ru.antag0nis1.peakbans.discord.DiscordManager(this);
        
        // 4. Регистрация слушателей
        Bukkit.getPluginManager().registerEvents(new ru.antag0nis1.peakbans.features.ban.BanListener(this, punishmentManager), this);
        Bukkit.getPluginManager().registerEvents(new ru.antag0nis1.peakbans.features.mute.MuteListener(this, punishmentManager), this);

        // 5. Регистрация команд
        getCommand("ban").setExecutor(new ru.antag0nis1.peakbans.features.ban.BanCommand(this, punishmentManager, discordManager));
        getCommand("tempban").setExecutor(new ru.antag0nis1.peakbans.features.ban.TempBanCommand(this, punishmentManager, discordManager));
        getCommand("unban").setExecutor(new ru.antag0nis1.peakbans.features.ban.UnbanCommand(this, punishmentManager));
        
        getCommand("mute").setExecutor(new ru.antag0nis1.peakbans.features.mute.MuteCommand(this, punishmentManager, discordManager));
        getCommand("tempmute").setExecutor(new ru.antag0nis1.peakbans.features.mute.TempMuteCommand(this, punishmentManager, discordManager));
        getCommand("unmute").setExecutor(new ru.antag0nis1.peakbans.features.mute.UnmuteCommand(this, punishmentManager));

        long loadTime = System.currentTimeMillis() - startTime;
        Bukkit.getConsoleSender().sendMessage(ColorUtils.format("<dark_gray>[<gradient:green:dark_green>PeakBans</gradient>] <gray>Плагин успешно включен за <green>" + loadTime + "ms<gray>."));
        Bukkit.getConsoleSender().sendMessage(ColorUtils.format("<dark_gray>[<gradient:green:dark_green>PeakBans</gradient>] <gray>Версия: <aqua>" + getDescription().getVersion() + "</aqua> | Автор: <gold>Antag0nis1</gold>"));
    }

    @Override
    public void onDisable() {
        Bukkit.getConsoleSender().sendMessage(ColorUtils.format("<dark_gray>[<gradient:green:dark_green>PeakBans</gradient>] <gray>Плагин выключен."));
    }

    public static PeakBansPlugin getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }
}
