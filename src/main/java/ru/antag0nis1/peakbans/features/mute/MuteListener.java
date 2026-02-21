package ru.antag0nis1.peakbans.features.mute;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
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

public class MuteListener implements Listener {

    private final PeakBansPlugin plugin;
    private final PunishmentManager punishmentManager;

    public MuteListener(PeakBansPlugin plugin, PunishmentManager punishmentManager) {
        this.plugin = plugin;
        this.punishmentManager = punishmentManager;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();

        try {
            // Ожидаем результат асинхронного запроса к БД
            Punishment mute = punishmentManager.getActivePunishment(uuid, PunishmentType.MUTE).get(2, TimeUnit.SECONDS);

            if (mute != null) {
                event.setCancelled(true);

                String duration = mute.getExpires() == -1 ? "Перманентно" : TimeUtils.formatTime(mute.getExpires() - System.currentTimeMillis());

                String denyMessageRaw = plugin.getConfigManager().getMessages().getString("mutes.chat-deny", "<red>Вы замучены!");
                String finalMessage = ColorUtils.replaceArgs(denyMessageRaw,
                        "%reason%", mute.getReason(),
                        "%duration%", duration
                );

                event.getPlayer().sendMessage(ColorUtils.format(finalMessage));
            }
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            plugin.getLogger().warning("Failed to fetch mute data for " + event.getPlayer().getName() + " (" + uuid + ")");
        }
    }
}
