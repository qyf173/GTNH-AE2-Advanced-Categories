package dev.gtnh.aecategories.core.category;

/** Independent category namespaces. */
public enum CategoryDomain {
    ITEM("item"),
    FLUID("fluid"),
    ESSENTIA("essentia");

    public final String id;

    CategoryDomain(String id) {
        this.id = id;
    }

    public static CategoryDomain from(String value) {
        if (value != null) {
            for (CategoryDomain domain : values()) {
                if (domain.id.equalsIgnoreCase(value)) return domain;
            }
        }
        throw new IllegalArgumentException("unknown category domain: " + value);
    }
}
