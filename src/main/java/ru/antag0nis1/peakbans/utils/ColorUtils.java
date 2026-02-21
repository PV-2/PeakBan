package ru.antag0nis1.peakbans.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

public class ColorUtils {

    /**
     * Конвертирует строку с MiniMessage тегами в Adventure Component.
     */
    public static Component format(String text) {
        if (text == null) return Component.empty();
        return MiniMessage.miniMessage().deserialize(text);
    }
    
    /**
     * На случай, если где-то нужно устаревшее форматирование для старых плагинов
     */
    public static String formatLegacy(String text) {
        if (text == null) return "";
        Component component = format(text);
        return LegacyComponentSerializer.legacySection().serialize(component);
    }

    /**
     * Быстрый парсинг плейсхолдеров
     */
    public static String replaceArgs(String text, Object... args) {
        if (args.length % 2 != 0) {
            throw new IllegalArgumentException("Arguments must be in key-value pairs (e.g., \"%player%\", \"Notch\")");
        }
        String result = text;
        for (int i = 0; i < args.length; i += 2) {
            String key = String.valueOf(args[i]);
            String value = String.valueOf(args[i + 1]);
            result = result.replace(key, value);
        }
        return result;
    }
}
