package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.filter.CategoryFilterCache;
import dev.gtnh.aecategories.core.filter.CategoryFilterPredicate;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pure Java regression entry point for path exclusions, live indexes and atomic edits. */
public final class CategoryDeepMembershipTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        ItemKey first = new ItemKey("test:part", 0, "");
        ItemKey second = new ItemKey("test:part", 1, "");
        testItem(first, second);
        testGeneric(first, second);
        testGeneric(new FluidKey("water", ""), new FluidKey("water", "{T:300}"));
        testGeneric(new EssentiaKey("Aer"), new EssentiaKey("Ignis"));
        System.out.println("CategoryDeepMembershipTest PASS");
    }

    private static void testItem(ItemKey key, ItemKey other) {
        ItemView item = new ItemView(key, "Part", "test", null, null);
        ItemView item2 = new ItemView(other, "Part 2", "test", null, null);
        CategoryStore store = new CategoryStore();
        Category root = store.addCategory("root", "Root", null, 0);
        Category middle = store.addCategory("mid", "Middle", "root", 0);
        Category lower = store.addCategory("lower", "Lower", "mid", 0);
        Category leaf = store.addCategory("leaf", "Leaf", "lower", 0);
        Category side = store.addCategory("side", "Side", "root", 1);
        CategoryMembershipService service = new CategoryMembershipService(store, () -> true);
        CategoryFilterCache cache = new CategoryFilterCache();
        CategoryFilterPredicate filter = cache.get(store, "root");
        check(!filter.accepts(item), "warm empty item index");
        leaf.addManualItem(key);
        leaf.setRule(view -> view.getKey().equals(other));
        check(filter.accepts(item) && filter.accepts(item2), "live manual and rule descendants");
        lower.addExcludedItem(key);
        middle.addExcludedItem(other);
        check(!filter.accepts(item) && !filter.accepts(item2), "block different sources at different depths");
        check(cache.get(store, "root") != filter, "direct edits invalidate item cache");
        check(filter.filter(Arrays.asList(item, item2)).isEmpty(), "list agrees with predicate");
        check(!service.contains("root", item) && !service.contains("root", item2), "no hidden source");
        check(!service.removeItemFromCategory("root", key, item).changed() && !root.isExcluded(key),
                "no redundant ancestor exclusion");
        check(store.accepts("leaf", item) && store.accepts("lower", item2), "local selection ignores ancestors");
        check(store.unclassified(Arrays.asList(item, item2)).isEmpty(), "hidden child still owns keys");
        side.addManualItem(key);
        side.setRule(view -> other.equals(view.getKey()));
        check(filter.filter(Arrays.asList(item2, item, item)).equals(Arrays.asList(item2, item)),
                "other branch contributes both sources in input order");
        check(service.sourceOf("root", item2) == MembershipResult.Source.DESCENDANT, "side rule source");
        check(service.removeItemFromCategory("root", key, null).exclusionAdded, "manual descendant without view");
        check(!filter.accepts(item) && store.accepts("side", item), "parent removal preserves sibling");
        root.addManualItem(other);
        long before = store.getRevision();
        final boolean[] staged = {false};
        CategoryMembershipService failing = new CategoryMembershipService(store, () -> {
            staged[0] = filter.accepts(item) && !root.isExcluded(key);
            throw new IllegalStateException("disk full");
        });
        MembershipResult result = failing.addManualItems("root", Arrays.asList(other, key, key, null));
        check(result.saveFailed() && result.requested == 4 && result.added == 0 && result.skipped == 3
                && result.failed == 1 && result.failedItems.equals(Collections.singletonList(key.toString()))
                && result.skippedItems.size() == 3 && result.addedItems.isEmpty(), "only attempted item failed");
        check(staged[0] && !filter.accepts(item) && root.getManualItems().equals(Collections.singleton(other))
                && root.isExcluded(key) && store.getRevision() == before, "item rollback restores warm index");
        check(new CategoryMembershipService(store, null).removeItemFromCategory("root", other, item2).saveFailed()
                && root.getManualItems().contains(other) && !root.isExcluded(other)
                && store.getRevision() == before, "missing saver rolls back mixed removal");
        check(service.addManualItems("root", Arrays.asList(key, other)).added == 1
                && store.getRevision() == before + 1 && filter.accepts(item), "one commit, one revision");
        CategoryEditTransaction edit = new CategoryEditTransaction(root);
        edit.removeManual(key);
        edit.addExcluded(key);
        check(!edit.save(() -> false) && !edit.isChanged() && filter.accepts(item), "transaction restored");
    }

    private static <K extends CategoryKey> void testGeneric(K key, K other) {
        GenericCategoryStore<K> store = new GenericCategoryStore<>();
        GenericCategory<K> root = store.addCategory("root", "Root", null, 0);
        GenericCategory<K> middle = store.addCategory("mid", "Middle", "root", 0);
        GenericCategory<K> lower = store.addCategory("lower", "Lower", "mid", 0);
        GenericCategory<K> leaf = store.addCategory("leaf", "Leaf", "lower", 0);
        GenericCategory<K> side = store.addCategory("side", "Side", "root", 1);
        GenericMembershipService<K> service = new GenericMembershipService<>(store, () -> true);
        CategoryView<K> view = new CategoryView<K>() {
            public K getKey() { return key; }
            public String getDisplayName() { return key.canonical(); }
            public String getRegistryName() { return key.canonical(); }
        };
        List<CategoryView<K>> universe = Arrays.asList(view, null, view);
        String uncategorized = CategoryStore.SYSTEM_UNCATEGORIZED;
        check(store.accepts(CategoryStore.SYSTEM_ALL, key) && !store.accepts(CategoryStore.SYSTEM_ALL, null)
                && store.accepts(uncategorized, key) && !store.accepts("missing", key), "system views");
        long before = store.getRevision();
        leaf.addManualItem(key);
        check(store.getRevision() == before + 1 && store.accepts("root", key)
                && !store.accepts(uncategorized, key), "direct add refreshes both indexes");
        middle.addExcludedItem(key);
        lower.addExcludedItem(key);
        middle.removeExcludedItem(key);
        check(!store.containsInDescendants("root", key) && !store.accepts("root", key)
                && store.accepts("leaf", key) && store.unclassified(universe).isEmpty(), "deep path cut");
        check(!service.removeItemFromCategory("root", key).changed && !root.isExcluded(key), "hidden no-op");
        side.addManualItem(key);
        check(store.effectiveItems("root", universe).size() == 1, "sibling survives and deduplicates");
        root.addManualItem(key);
        before = store.getRevision();
        final boolean[] staged = {false};
        GenericMembershipService<K> failing = new GenericMembershipService<>(store, () -> {
            staged[0] = !store.accepts("root", key) && !store.containsInDescendants("root", key);
            return false;
        });
        GenericMembershipResult<K> removal = failing.removeItemFromCategory("root", key);
        check(staged[0] && !removal.changed && removal.failed == 1 && removal.skipped == 0
                && removal.failedItems.size() == 1 && removal.skippedItems.isEmpty(), "remove failure counts");
        check(store.getRevision() == before && store.containsInDescendants("root", key)
                && root.getManualItems().contains(key) && !root.isExcluded(key), "restore both sets and index");
        check(service.removeItemFromCategory("root", key).removed == 1 && root.isExcluded(key)
                && store.accepts("side", key) && !store.accepts("root", key), "commit local exclusion");
        root.addManualItem(other);
        before = store.getRevision();
        GenericMembershipService<K> throwing = new GenericMembershipService<>(store, () -> {
            throw new IllegalArgumentException("write failed");
        });
        GenericMembershipResult<K> batch = throwing.addManualItems("root", Arrays.asList(key, key, other, null));
        check(batch.requested == 4 && batch.added == 0 && batch.skipped == 3 && batch.failed == 1
                && batch.failedItems.equals(Collections.singletonList(key.canonical()))
                && batch.skippedItems.size() == 3 && batch.addedItems.isEmpty(), "generic failure counts");
        check(root.isExcluded(key) && !store.accepts("root", key) && store.getRevision() == before,
                "exception rollback restores exclusion");
        check(failing.removeManualItem("root", other).failed == 1 && root.getManualItems().contains(other),
                "manual removal rollback");
        GenericMembershipResult<K> invalid = service.removeItemFromCategory("root", null);
        check(invalid.added == 0 && invalid.skipped == 1 && invalid.skippedItems.size() == 1, "null skip");
        check(service.addManualItems("root", Arrays.asList(key, other)).added == 1
                && !root.isExcluded(key) && store.getRevision() == before + 1, "generic re-add commits once");
        root.removeManualItem(key);
        side.removeManualItem(key);
        check(!store.accepts("root", key), "no visible branch after direct removals");
        store.moveCategory("leaf", "root");
        check(store.accepts("root", key), "move bypasses exclusion");
        store.removeCategory("leaf");
        check(!store.accepts("root", key) && store.accepts(uncategorized, key), "delete refreshes both indexes");
        store.clear();
        check(store.accepts(uncategorized, other) && !store.accepts("root", other), "clear releases owners");
    }
}
