package ru.antag0nis1.peakbans.features.ban;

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

public class BanCommand implements CommandExecutor {

    private final PeakBansPlugin plugin;
    private final PunishmentManager punishmentManager;
    private final DiscordManager discordManager;

    public BanCommand(PeakBansPlugin plugin, PunishmentManager punishmentManager, DiscordManager discordManager) {
        this.plugin = plugin;
        this.punishmentManager = punishmentManager;
        this.discordManager = discordManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("peakbans.command.ban")) {
            sender.sendMessage(ColorUtils.format(plugin.getConfigManager().getMessages().getString("no-permission")));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(ColorUtils.format("<red>Использование: /ban <игрок> [причина]"));
            return true;
        }

        String targetName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);
        
        // В реальном проекте лучше использовать UserCache, но для простоты getOfflinePlayer подойдет
        // т.к. Paper в новых версиях кеширует UUID.

        String reason = "Нарушение правил";
        if (args.length > 1) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < args.length; i++) {
                sb.append(args[i]).append(" ");
            }
            reason = sb.toString().trim();
        }

        UUID adminUuid = sender instanceof Player ? ((Player) sender).getUniqueId() : UUID.fromString("00000000-0000-0000-0000-000000000000");

        final String finalReason = reason;

        // Проверяем, есть ли активный бан
        punishmentManager.getActivePunishment(target.getUniqueId(), PunishmentType.BAN).thenAccept(activeBan -> {
            if (activeBan != null) {
                sender.sendMessage(ColorUtils.format("<red>Игрок " + target.getName() + " уже заблокирован!"));
                return;
            }

            // Создаем перманентный бан
            Punishment ban = new Punishment(
                    0, 
                    target.getUniqueId(), 
                    PunishmentType.BAN, 
                    finalReason, 
                    adminUuid, 
                    System.currentTimeMillis(), 
                    -1L, // Permanent
                    true
            );

            // Сохраняем в БД
            punishmentManager.savePunishment(ban).thenRun(() -> {
                // Если игрок онлайн - кикаем
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (target.isOnline() && target.getPlayer() != null) {
                        String denyMessageRaw = plugin.getConfigManager().getMessages().getString("bans.login-deny", "<red>Вы забанены!");
                        String finalMessage = ColorUtils.replaceArgs(denyMessageRaw,
                                "%reason%", finalReason,
                                "%admin%", sender.getName(),
                                "%duration%", "Перманентно"
                        );
                        target.getPlayer().kick(ColorUtils.format(finalMessage));
                    }

                    // Бродкаст в игре
                    String broadcastRaw = plugin.getConfigManager().getMessages().getString("bans.broadcast");
                    if (broadcastRaw != null && !broadcastRaw.isEmpty()) {
                        String bMsg = ColorUtils.replaceArgs(broadcastRaw,
                                "%player%", target.getName(),
                                "%admin%", sender.getName(),
                                "%reason%", finalReason
                        );
                        Bukkit.broadcast(ColorUtils.format(bMsg));
                    }
                });

                // Отправка вебхука
                discordManager.sendWebhook("bans", target.getName(), target.getUniqueId().toString(), sender.getName(), finalReason, "Перманентно");
            });
        });

        return true;
    }
}
