package dev.gtnh.aecategories.core.filter;

import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.ItemView;

import java.util.List;

/** Live item filter. All membership decisions use the same path-aware store resolver. */
public final class CategoryFilterPredicate {

    private final CategoryStore store;
    private final List<String> categoryIds;
    private final boolean intersection;

    public CategoryFilterPredicate(CategoryStore store, String categoryId) {
        this(store, java.util.Collections.singletonList(categoryId), false);
    }

    public CategoryFilterPredicate(CategoryStore store, List<String> categoryIds, boolean intersection) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        this.store = store;
        this.categoryIds = categoryIds == null
                ? java.util.Collections.<String>emptyList()
                : java.util.Collections.unmodifiableList(new java.util.ArrayList<String>(categoryIds));
        this.intersection = intersection;
    }

    public String getCategoryId() { return categoryIds.isEmpty() ? CategoryStore.SYSTEM_ALL : categoryIds.get(0); }
    public List<String> getCategoryIds() { return categoryIds; }
    public boolean isIntersection() { return intersection; }
    public boolean filtersAnything() { return !isAll(); }
    public boolean isAll() { return categoryIds.isEmpty() || categoryIds.contains(CategoryStore.SYSTEM_ALL); }
    public boolean isUnclassified() {
        return categoryIds.size() == 1 && CategoryStore.SYSTEM_UNCATEGORIZED.equals(categoryIds.get(0));
    }

    public boolean accepts(ItemView item) {
        return store.acceptsSelection(categoryIds, intersection, item);
    }

    /** Non-item stacks bypass this item-only predicate. */
    public boolean acceptsNonItem() { return true; }

    public List<ItemView> filter(List<ItemView> items) {
        return store.effectiveItems(categoryIds, intersection, items);
    }
}
