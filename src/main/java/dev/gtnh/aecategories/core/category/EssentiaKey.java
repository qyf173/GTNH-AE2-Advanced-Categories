package dev.gtnh.aecategories.core.category;

import java.util.Locale;

/** Stable Thaumcraft aspect identity. Aspect amount is not part of the key. */
public final class EssentiaKey implements CategoryKey {

    private final String aspectTag;

    public EssentiaKey(String aspectTag) {
        if (aspectTag == null || aspectTag.trim().isEmpty()) {
            throw new IllegalArgumentException("aspectTag must not be empty");
        }
        this.aspectTag = aspectTag.trim().toLowerCase(Locale.ROOT);
    }

    public String getAspectTag() {
        return aspectTag;
    }

    @Override
    public String domain() {
        return "essentia";
    }

    @Override
    public String canonical() {
        return "essentia:" + aspectTag;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EssentiaKey
                && aspectTag.equals(((EssentiaKey) other).aspectTag);
    }

    @Override
    public int hashCode() {
        return aspectTag.hashCode();
    }

    @Override
    public String toString() {
        return canonical();
    }
}
