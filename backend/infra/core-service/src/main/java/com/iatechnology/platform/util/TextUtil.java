package com.iatechnology.platform.util;

import java.text.Normalizer;
import java.util.Locale;

/** Small text helpers (pure JDK). */
public final class TextUtil {

    private TextUtil() {}

    /** Lower-case, accents removed, every non-alphanumeric run replaced by one space. For matching only. */
    public static String fold(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    /** Trims; returns null for null/blank so empty form fields do not become "" in unique columns. */
    public static String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    public static Integer parseYear(String s) {
        String t = blankToNull(s);
        if (t == null) return null;
        try {
            int y = Integer.parseInt(t.trim());
            return (y >= 1900 && y <= 2100) ? y : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static boolean isYes(String s) {
        String f = fold(s);
        return f.equals("oui") || f.equals("true") || f.equals("1") || f.equals("yes") || f.equals("o");
    }

    public static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
