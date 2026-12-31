package dev.gtnh.aecategories.core.text;

import dev.gtnh.aecategories.core.group.CategoryGroupManager;
import net.minecraft.util.StatCollector;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-facing text lookup for the core data classes. Each existing Chinese
 * source string is the stable key source; language files use
 * {@code aecat.<sha1(source)>} keys. If no language table is available (unit
 * tests, early client startup), the source string is returned.
 */
public final class Text {

    private static final ConcurrentHashMap<String, String> KEYS = new ConcurrentHashMap<String, String>();

    private Text() {}

    public static String tr(String source) {
        if (source == null) return null;
        String key = key(source);
        String translated = translate(key);
        return translated == null || translated.equals(key) ? source : translated;
    }

    /** Display name for the protected default space without changing its stored name. */
    public static String groupName(String name) {
        return CategoryGroupManager.DEFAULT_NAME.equals(name) ? tr(CategoryGroupManager.DEFAULT_NAME) : name;
    }

    public static String key(String source) {
        if (source == null) return null;
        String cached = KEYS.get(source);
        if (cached != null) return cached;
        String key;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(source.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder("aecat.");
            for (byte value : hash) {
                builder.append(Character.forDigit((value >>> 4) & 0x0f, 16));
                builder.append(Character.forDigit(value & 0x0f, 16));
            }
            key = builder.toString();
        } catch (Exception unavailable) {
            key = "aecat." + Integer.toHexString(source.hashCode());
        }
        String previous = KEYS.putIfAbsent(source, key);
        return previous == null ? key : previous;
    }

    private static String translate(String key) {
        try {
            return StatCollector.translateToLocal(key);
        } catch (Throwable unavailable) {
            return null;
        }
    }
}
