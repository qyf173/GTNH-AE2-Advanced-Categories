package dev.gtnh.aecategories.core.filter;

import dev.gtnh.aecategories.core.category.CategoryStore;

import java.util.Objects;

/** Direct category edits and successful transactions both update the store revision. */
public final class CategoryFilterCache {

    private CategoryStore cachedStore;
    private long cachedRevision;
    private CategoryFilterPredicate cachedPredicate;

    public synchronized CategoryFilterPredicate get(CategoryStore store, String categoryId) {
        return get(store, java.util.Collections.singletonList(categoryId), false);
    }

    public synchronized CategoryFilterPredicate get(CategoryStore store, java.util.List<String> categoryIds,
            boolean intersection) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        if (cachedPredicate == null || cachedStore != store || cachedRevision != store.getRevision()
                || cachedPredicate.isIntersection() != intersection
                || !Objects.equals(cachedPredicate.getCategoryIds(), categoryIds)) {
            cachedStore = store;
            cachedRevision = store.getRevision();
            cachedPredicate = new CategoryFilterPredicate(store, categoryIds, intersection);
        }
        return cachedPredicate;
    }

    public synchronized void invalidate() {
        cachedStore = null;
        cachedPredicate = null;
    }

    static String signature(CategoryStore store, String categoryId) {
        return store.getRevision() + ":" + categoryId;
    }
}
