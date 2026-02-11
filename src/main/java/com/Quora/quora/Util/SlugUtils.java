package com.Quora.quora.Util;

import java.text.Normalizer;
import java.util.regex.Pattern;

public class SlugUtils {

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    public static String toSlug(String input) {
        if (input == null) {
            throw new IllegalArgumentException("Input cannot be null");
        }

        // 1. Remove leading/trailing whitespace
        String trimmed = input.trim();

        // 2. Normalize: Convert "café" to "cafe" (Remove accents)
        String normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD);

        // 3. Remove non-alphanumeric characters (except hyphens)
        String slug = normalized.replaceAll("[^\\p{ASCII}]", ""); // Remove non-ascii

        // 4. Replace ALL spaces (single or multiple) with a single hyphen
        slug = WHITESPACE.matcher(slug).replaceAll("-");

        // 5. Remove special chars and lowercase
        slug = NONLATIN.matcher(slug).replaceAll("");
        slug = slug.toLowerCase();

        // 6. Fix edge case: "Java   Programming" -> "java---programming" -> "java-programming"
        // Replace multiple hyphens with one
        return slug.replaceAll("-+", "-");
    }
}
