package dev.gtnh.aecategories.core.category;

/**
 * Domain-qualified identity for a category member.
 *
 * <p>The domain prefix is part of the canonical identity. An item, fluid and
 * essentia with the same readable registry name must never compare equal.</p>
 */
public interface CategoryKey {

    /** Stable domain id: item, fluid or essentia. */
    String domain();

    /** Domain-local stable identity; never includes display names or amounts. */
    String canonical();
}
