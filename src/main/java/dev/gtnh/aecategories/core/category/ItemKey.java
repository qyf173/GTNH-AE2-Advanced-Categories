package dev.gtnh.aecategories.core.category;

import java.util.Locale;

/**
 * Stable item identity for category membership.
 *
 * <p>Registry name + metadata + exact NBT fingerprint. Display names and
 * numeric item IDs are never used as identity.</p>
 */
public final class ItemKey implements CategoryKey {

    private final String registryName;
    private final int metadata;
    private final String nbtFingerprint;

    public ItemKey(String registryName, int metadata, String nbtFingerprint) {
        if (registryName == null || registryName.trim().isEmpty()) {
            throw new IllegalArgumentException("registryName must not be empty");
        }
        this.registryName = registryName.toLowerCase(Locale.ROOT);
        this.metadata = metadata;
        this.nbtFingerprint = nbtFingerprint == null ? "" : nbtFingerprint;
    }

    public String getRegistryName() {
        return registryName;
    }

    public int getMetadata() {
        return metadata;
    }

    public String getNbtFingerprint() {
        return nbtFingerprint;
    }

    @Override
    public String domain() {
        return "item";
    }

    @Override
    public String canonical() {
        return "item:" + registryName + "@" + metadata + "#" + nbtFingerprint;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ItemKey)) {
            return false;
        }
        ItemKey key = (ItemKey) other;
        return metadata == key.metadata
                && registryName.equals(key.registryName)
                && nbtFingerprint.equals(key.nbtFingerprint);
    }

    @Override
    public int hashCode() {
        int result = registryName.hashCode();
        result = 31 * result + metadata;
        result = 31 * result + nbtFingerprint.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return registryName + "@" + metadata + (nbtFingerprint.isEmpty() ? "" : "{" + nbtFingerprint + "}");
    }
}
