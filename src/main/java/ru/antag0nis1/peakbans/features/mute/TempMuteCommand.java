package ru.antag0nis1.peakbans.features.mute;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import ru.antag0nis1.peakbans.PeakBansPlugin;
import ru.antag0nis1.peakbans.core.Punishment;
import ru.antag0nis1.peakbans.core.PunishmentManager;
import ru.antag0nis1.peakbans.core.PunishmentType;
import ru.antag0nis1.peakbans.discord.DiscordManager;
import ru.antag0nis1.peakbans.utils.ColorUtils;
import ru.antag0nis1.peakbans.utils.TimeUtils;

import java.util.UUID;

public class TempMuteCommand implements CommandExecutor {

    private final PeakBansPlugin plugin;
    private final PunishmentManager punishmentManager;
    private final DiscordManager discordManager;

    public TempMuteCommand(PeakBansPlugin plugin, PunishmentManager punishmentManager, DiscordManager discordManager) {
        this.plugin = plugin;
        this.punishmentManager = punishmentManager;
        this.discordManager = discordManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("peakbans.command.tempmute")) {
            sender.sendMessage(ColorUtils.format(plugin.getConfigManager().getMessages().getString("no-permission")));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ColorUtils.format("<red>Использование: /tempmute <игрок> <время> [причина]"));
            return true;
        }

        String targetName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);

        long timeMillis;
        try {
            timeMillis = TimeUtils.parseTime(args[1]);
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ColorUtils.format("<red>Неверный формат времени. Пример: 1d2h30m"));
            return true;
        }

        String reason = "Нарушение правил чата";
        if (args.length > 2) {
            StringBuilder sb = new StringBuilder();
            for (int i = 2; i < args.length; i++) {
                sb.append(args[i]).append(" ");
            }
            reason = sb.toString().trim();
        }

        UUID adminUuid = sender instanceof Player ? ((Player) sender).getUniqueId() : UUID.fromString("00000000-0000-0000-0000-000000000000");
        final String finalReason = reason;
        final long expires = System.currentTimeMillis() + timeMillis;
        final String formattedDuration = TimeUtils.formatTime(timeMillis);

        punishmentManager.getActivePunishment(target.getUniqueId(), PunishmentType.MUTE).thenAccept(activeMute -> {
            if (activeMute != null) {
                sender.sendMessage(ColorUtils.format("<red>Игрок " + target.getName() + " уже имеет активный мут!"));
                return;
            }

            Punishment mute = new Punishment(
                    0, 
                    target.getUniqueId(), 
                    PunishmentType.MUTE, 
                    finalReason, 
                    adminUuid, 
                    System.currentTimeMillis(), 
                    expires,
                    true
            );

            punishmentManager.savePunishment(mute).thenRun(() -> {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    String broadcastRaw = plugin.getConfigManager().getMessages().getString("mutes.broadcast");
                    if (broadcastRaw != null && !broadcastRaw.isEmpty()) {
                        String bMsg = ColorUtils.replaceArgs(broadcastRaw,
                                "%player%", target.getName(),
                                "%admin%", sender.getName(),
                                "%reason%", finalReason + " (Срок: " + formattedDuration + ")"
                        );
                        Bukkit.broadcast(ColorUtils.format(bMsg));
                    }
                });

                discordManager.sendWebhook("mutes", target.getName(), target.getUniqueId().toString(), sender.getName(), finalReason, formattedDuration);
            });
        });

        return true;
    }
}
