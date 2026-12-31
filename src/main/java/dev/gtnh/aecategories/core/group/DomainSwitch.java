package dev.gtnh.aecategories.core.group;

import dev.gtnh.aecategories.core.category.CategoryDomain;

/** AE2 has independent enable bits, not a radio group. Never rewrite those bits. */
public final class DomainSwitch {
    private static final CategoryDomain[] TYPES = CategoryDomain.values();
    private int previous = -1;
    private CategoryDomain current = CategoryDomain.ITEM;

    public static int bit(CategoryDomain d) { return d == null ? 0 : 1 << d.ordinal(); }

    public CategoryDomain update(int enabled) {
        int added = previous < 0 ? 0 : enabled & ~previous;
        previous = enabled;
        if (Integer.bitCount(added) == 1) current = first(added);
        else if (enabled != 0 && (enabled & bit(current)) == 0) current = first(enabled);
        // With every button off AE2 displays no stock. Keep the last editable tree.
        return current;
    }

    private CategoryDomain first(int mask) {
        for (CategoryDomain type : TYPES) if ((mask & bit(type)) != 0) return type;
        return current;
    }
}
