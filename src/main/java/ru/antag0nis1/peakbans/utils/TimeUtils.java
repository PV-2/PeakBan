package ru.antag0nis1.peakbans.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TimeUtils {

    /**
     * Парсит строку вида "1d2h30m" в миллисекунды.
     * Поддерживаемые форматы: s (секунды), m (минуты), h (часы), d (дни), w (недели), mo (месяцы), y (годы).
     *
     * @param timeString Строка со временем
     * @return миллисекунды (long)
     * @throws IllegalArgumentException если формат неверный
     */
    public static long parseTime(String timeString) {
        if (timeString == null || timeString.isEmpty()) {
            return 0L;
        }

        long totalMilliseconds = 0;
        Pattern pattern = Pattern.compile("(\\d+)([a-zA-Z]+)");
        Matcher matcher = pattern.matcher(timeString);

        boolean found = false;
        while (matcher.find()) {
            found = true;
            long value = Long.parseLong(matcher.group(1));
            String unit = matcher.group(2).toLowerCase();

            switch (unit) {
                case "s":
                case "sec":
                    totalMilliseconds += value * 1000L;
                    break;
                case "m":
                case "min":
                    totalMilliseconds += value * 60L * 1000L;
                    break;
                case "h":
                case "hour":
                    totalMilliseconds += value * 60L * 60L * 1000L;
                    break;
                case "d":
                case "day":
                    totalMilliseconds += value * 24L * 60L * 60L * 1000L;
                    break;
                case "w":
                case "week":
                    totalMilliseconds += value * 7L * 24L * 60L * 60L * 1000L;
                    break;
                case "mo":
                case "month":
                    totalMilliseconds += value * 30L * 24L * 60L * 60L * 1000L;
                    break;
                case "y":
                case "year":
                    totalMilliseconds += value * 365L * 24L * 60L * 60L * 1000L;
                    break;
                default:
                    throw new IllegalArgumentException("Unknown time unit: " + unit);
            }
        }

        if (!found) {
            throw new IllegalArgumentException("Invalid time format: " + timeString);
        }

        return totalMilliseconds;
    }

    /**
     * Форматирует миллисекунды в красивую строку "1 день 2 часа".
     *
     * @param timeMillis миллисекунды
     * @return отформатированная строка
     */
    public static String formatTime(long timeMillis) {
        if (timeMillis <= 0) return "Перманентно";

        long seconds = timeMillis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) return days + " д. " + (hours % 24) + " ч.";
        if (hours > 0) return hours + " ч. " + (minutes % 60) + " м.";
        if (minutes > 0) return minutes + " м. " + (seconds % 60) + " с.";
        return seconds + " с.";
    }
}
