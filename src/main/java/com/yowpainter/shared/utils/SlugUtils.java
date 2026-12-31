package com.yowpainter.shared.utils;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Generation de slugs URL-safe (minuscules, sans accents, separes par des tirets).
 */
public final class SlugUtils {

    private static final int MAX_LENGTH = 180;

    private SlugUtils() {
    }

    public static String slugify(String input) {
        if (input == null) {
            return "";
        }
        String normalized = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replace('œ', 'o')
                .replace('æ', 'a')
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (normalized.length() > MAX_LENGTH) {
            normalized = normalized.substring(0, MAX_LENGTH).replaceAll("-+$", "");
        }
        return normalized;
    }

    /**
     * Retourne un slug unique en suffixant -2, -3... tant que {@code exists} renvoie true.
     */
    public static String uniqueSlug(String source, Predicate<String> exists) {
        String base = slugify(source);
        if (base.isBlank()) {
            base = "item";
        }
        String candidate = base;
        int suffix = 2;
        while (exists.test(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }
}
