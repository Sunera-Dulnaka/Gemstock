package com.gemstock.stone;

import java.util.Collection;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rules for stone codes: how they are cleaned up, checked, compared and suggested. */
public final class StoneCodes {

    public static final Pattern VALID = Pattern.compile("^[A-Z0-9][A-Z0-9\\-_/.#]{0,39}$");
    private static final Pattern TRAILING_NUMBER = Pattern.compile("(\\d+)$");

    private StoneCodes() {
    }

    /** Upper-cases and removes spaces, so "bs 012" and "BS012" are written the same way. */
    public static String normalize(String raw) {
        return raw == null ? "" : raw.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    /** The code with separators removed, used to match "BS012" to "BS-012". */
    public static String key(String raw) {
        return normalize(raw).replaceAll("[\\-/._]", "");
    }

    public static boolean isValid(String normalized) {
        return VALID.matcher(normalized).matches();
    }

    /** Suggests the next free code for a prefix, e.g. BS-0007 after BS-0006. */
    public static String next(String prefix, Collection<String> existing) {
        String base = normalize(prefix) + "-";
        int max = 0;
        for (String code : existing) {
            if (!code.startsWith(base)) {
                continue;
            }
            Matcher m = TRAILING_NUMBER.matcher(code.substring(base.length()));
            if (m.matches()) {
                try {
                    max = Math.max(max, Integer.parseInt(m.group(1)));
                } catch (NumberFormatException ignored) {
                    // Absurdly long numbers are skipped.
                }
            }
        }
        return base + String.format(Locale.ROOT, "%04d", max + 1);
    }
}
