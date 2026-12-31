package dev.gtnh.aecategories.core.attribute;

/** A property exposed by one domain's provider. */
public final class PropertyDefinition {
    public final String key;
    public final String label;
    public final boolean numeric;

    public PropertyDefinition(String key, String label, boolean numeric) {
        this.key = key;
        this.label = label;
        this.numeric = numeric;
    }
}
