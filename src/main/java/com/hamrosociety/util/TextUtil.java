package com.hamrosociety.util;

import java.util.Locale;

public final class TextUtil {

    private TextUtil() {
    }

    /** Trims the text. Empty text becomes null. */
    public static String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    /** "ram" -> "%ram%" for a LIKE search with ESCAPE '!'. Empty search becomes null (no filter). */
    public static String searchPattern(String search) {
        String value = clean(search);
        if (value == null) {
            return null;
        }
        String escaped = value.toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    public static String shorten(String text, int maxLength) {
        return text == null || text.length() <= maxLength ? text : text.substring(0, maxLength - 3) + "...";
    }
}
