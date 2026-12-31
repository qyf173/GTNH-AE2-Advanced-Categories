package dev.gtnh.aecategories.core.category;

/** Minimal read-only view needed by the domain-neutral category engine. */
public interface CategoryView<K extends CategoryKey> {

    K getKey();

    String getDisplayName();

    String getRegistryName();
}
