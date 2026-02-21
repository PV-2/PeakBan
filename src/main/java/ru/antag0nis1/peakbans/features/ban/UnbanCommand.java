package ru.antag0nis1.peakbans.features.ban;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import ru.antag0nis1.peakbans.PeakBansPlugin;
import ru.antag0nis1.peakbans.core.PunishmentManager;
import ru.antag0nis1.peakbans.core.PunishmentType;
import ru.antag0nis1.peakbans.utils.ColorUtils;

public class UnbanCommand implements CommandExecutor {

    private final PeakBansPlugin plugin;
    private final PunishmentManager punishmentManager;

    public UnbanCommand(PeakBansPlugin plugin, PunishmentManager punishmentManager) {
        this.plugin = plugin;
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("peakbans.command.unban")) {
            sender.sendMessage(ColorUtils.format(plugin.getConfigManager().getMessages().getString("no-permission")));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(ColorUtils.format("<red>Использование: /unban <игрок>"));
            return true;
        }

        String targetName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);

        punishmentManager.revokeActivePunishment(target.getUniqueId(), PunishmentType.BAN).thenAccept(success -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (success) {
                    sender.sendMessage(ColorUtils.format("<green>Игрок " + target.getName() + " был успешно разбанен!"));
                } else {
                    sender.sendMessage(ColorUtils.format("<red>Игрок " + target.getName() + " не забнен или бан уже истек."));
                }
            });
        });

        return true;
    }
}
