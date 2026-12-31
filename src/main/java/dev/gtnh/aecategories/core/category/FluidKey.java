package dev.gtnh.aecategories.core.category;

import java.util.Locale;

/** Stable network-fluid identity. Amount is deliberately not part of the key. */
public final class FluidKey implements CategoryKey {

    private final String fluidName;
    private final String nbtFingerprint;

    public FluidKey(String fluidName, String nbtFingerprint) {
        if (fluidName == null || fluidName.trim().isEmpty()) {
            throw new IllegalArgumentException("fluidName must not be empty");
        }
        this.fluidName = fluidName.trim().toLowerCase(Locale.ROOT);
        this.nbtFingerprint = nbtFingerprint == null ? "" : nbtFingerprint;
    }

    public String getFluidName() {
        return fluidName;
    }

    public String getNbtFingerprint() {
        return nbtFingerprint;
    }

    @Override
    public String domain() {
        return "fluid";
    }

    @Override
    public String canonical() {
        return "fluid:" + fluidName + "#" + nbtFingerprint;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof FluidKey)) return false;
        FluidKey key = (FluidKey) other;
        return fluidName.equals(key.fluidName)
                && nbtFingerprint.equals(key.nbtFingerprint);
    }

    @Override
    public int hashCode() {
        return 31 * fluidName.hashCode() + nbtFingerprint.hashCode();
    }

    @Override
    public String toString() {
        return canonical();
    }
}
