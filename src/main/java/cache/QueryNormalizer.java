package cache;

import java.util.Locale;

/**
 * Makes cache keys independent of letter case and extra spaces,
 * so "  Naming   Rules " and "naming rules" hit the same cache entry.
 */
final class QueryNormalizer {

    private QueryNormalizer() {
    }

    static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}