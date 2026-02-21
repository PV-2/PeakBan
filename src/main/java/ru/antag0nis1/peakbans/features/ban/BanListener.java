package ru.antag0nis1.peakbans.features.ban;

import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import ru.antag0nis1.peakbans.PeakBansPlugin;
import ru.antag0nis1.peakbans.core.Punishment;
import ru.antag0nis1.peakbans.core.PunishmentManager;
import ru.antag0nis1.peakbans.core.PunishmentType;
import ru.antag0nis1.peakbans.utils.ColorUtils;
import ru.antag0nis1.peakbans.utils.TimeUtils;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class BanListener implements Listener {

    private final PeakBansPlugin plugin;
    private final PunishmentManager punishmentManager;

    public BanListener(PeakBansPlugin plugin, PunishmentManager punishmentManager) {
        this.plugin = plugin;
        this.punishmentManager = punishmentManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAsyncPlayerPreLogin(AsyncPlayerPreLoginEvent event) {
        UUID uuid = event.getUniqueId();
        
        try {
            // Ожидаем результат асинхронного запроса к БД (макс. 3 секунды, чтобы не повесить вход)
            Punishment ban = punishmentManager.getActivePunishment(uuid, PunishmentType.BAN).get(3, TimeUnit.SECONDS);
            
            if (ban != null) {
                String admin = getAdminName(ban.getAdminUuid());
                String reason = ban.getReason();
                String duration = ban.getExpires() == -1 ? "Перманентно" : TimeUtils.formatTime(ban.getExpires() - System.currentTimeMillis());

                String denyMessageRaw = plugin.getConfigManager().getMessages().getString("bans.login-deny", "<red>Вы забанены!");
                String finalMessage = ColorUtils.replaceArgs(denyMessageRaw,
                        "%reason%", reason,
                        "%admin%", admin,
                        "%duration%", duration
                );

                Component denyComponent = ColorUtils.format(finalMessage);
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, denyComponent);
            }
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            plugin.getLogger().warning("Failed to fetch ban data in time for " + event.getName() + " (" + uuid + ")");
            // В случае ошибки БД пускаем или кикаем? Лучше пустить, чтобы не блокировать сервер при лагах БД,
            // но логируем предупреждение, либо кикаем с технической ошибкой.
            // Сделаем кик с технической ошибкой для надежности.
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, 
                    ColorUtils.format(plugin.getConfigManager().getMessages().getString("messages.database-error", "<red>Ошибка БД.")));
        }
    }

    private String getAdminName(UUID adminUuid) {
        if (adminUuid.toString().equals("00000000-0000-0000-0000-000000000000")) {
            return "CONSOLE";
        }
        return plugin.getServer().getOfflinePlayer(adminUuid).getName();
    }
}
