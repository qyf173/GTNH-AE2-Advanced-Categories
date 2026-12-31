package dev.gtnh.aecategories.core.category;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Read-only item data used by the rule engine.
 *
 * <p>This class is deliberately independent of Minecraft so rules and
 * persistence can be unit-tested without a game runtime.</p>
 */
public final class ItemView implements CategoryView<ItemKey> {

    private final ItemKey key;
    private final String displayName;
    private final String modId;
    private final Map<String, String> nbtFields;
    private final Set<String> oreDictionary;

    public ItemView(ItemKey key, String displayName, String modId,
            Map<String, String> nbtFields, Set<String> oreDictionary) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
        this.key = key;
        this.displayName = displayName == null ? "" : displayName;
        this.modId = modId == null ? "" : modId;
        this.nbtFields = nbtFields == null
                ? Collections.<String, String>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<String, String>(nbtFields));
        this.oreDictionary = oreDictionary == null
                ? Collections.<String>emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<String>(oreDictionary));
    }

    public ItemKey getKey() {
        return key;
    }

    public String getRegistryName() {
        return key.getRegistryName();
    }

    public int getMetadata() {
        return key.getMetadata();
    }

    public String getNbtFingerprint() {
        return key.getNbtFingerprint();
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getModId() {
        return modId;
    }

    public Map<String, String> getNbtFields() {
        return nbtFields;
    }

    public Set<String> getOreDictionary() {
        return oreDictionary;
    }
}
