package dev.gtnh.aecategories.core.filter;

import dev.gtnh.aecategories.core.category.Category;
import dev.gtnh.aecategories.core.category.CategoryPersistence;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.ItemKey;
import dev.gtnh.aecategories.core.category.ItemView;
import dev.gtnh.aecategories.core.category.Rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** CAT-03A-1 pure filter tests: no Minecraft, AE2, GUI or reflection. */
public final class CategoryFilterSmokeTest {

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static ItemView item(String registry, int meta, String nbt, String display, String mod) {
        return new ItemView(new ItemKey(registry, meta, nbt), display, mod,
                nbtFields(nbt), new LinkedHashSet<String>());
    }

    private static Map<String, String> nbtFields(String nbt) {
        Map<String, String> result = new java.util.LinkedHashMap<String, String>();
        if ("a".equals(nbt)) {
            result.put("tag.a", "1");
        } else if ("b".equals(nbt)) {
            result.put("tag.b", "2");
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        ItemView stone = item("minecraft:stone", 0, "", "Stone", "minecraft");
        ItemView stoneMeta1 = item("minecraft:stone", 1, "", "Granite", "minecraft");
        ItemView nbtA = item("test:nbt", 0, "a", "NBT A", "test");
        ItemView nbtB = item("test:nbt", 0, "b", "NBT B", "test");
        ItemView plate = item("gregtech:plateTitanium", 0, "", "Titanium Plate", "gregtech");
        ItemView dirt = item("minecraft:dirt", 0, "", "Dirt", "minecraft");
        List<ItemView> universe = Arrays.asList(stone, stoneMeta1, nbtA, nbtB, plate, dirt);

        CategoryStore store = new CategoryStore();
        Category root = store.addCategory("root", "Root", null, 0);
        root.addManualItem(stone.getKey());
        Category child = store.addCategory("child", "Child", "root", 1);
        child.addManualItem(stone.getKey()); // multi-membership
        Category grand = store.addCategory("grand", "Grand", "child", 2);
        grand.addManualItem(nbtA.getKey());
        Category other = store.addCategory("other", "Other", null, 3);
        other.addManualItem(stone.getKey());
        Category mix = store.addCategory("mix", "Mix", null, 4);
        mix.addManualItem(plate.getKey());
        mix.setRule(Rules.modId("gregtech"));
        Category empty = store.addCategory("empty", "Empty", null, 5);
        Category emptyRule = store.addCategory("empty-rule", "Empty rule", null, 6);

        CategoryFilterPredicate all = new CategoryFilterPredicate(store, CategoryStore.SYSTEM_ALL);
        check(all.isAll(), "All mode");
        check(!all.filtersAnything(), "All must not filter");
        check(all.filter(universe).size() == universe.size(), "All keeps universe");
        check(all.filter(Arrays.asList(stone, stone)).size() == 1, "duplicate keys deduped");
        check(all.acceptsNonItem(), "non-item passes through");

        CategoryFilterPredicate rootFilter =
                new CategoryFilterPredicate(store, "root");
        check(rootFilter.accepts(stone), "root manual");
        check(rootFilter.accepts(nbtA), "root descendant");
        check(!rootFilter.accepts(nbtB), "different NBT is not merged");
        check(!rootFilter.accepts(stoneMeta1), "different metadata is not merged");
        check(rootFilter.filter(universe).size() == 2, "root union dedupe (stone,NBT A)");
        check(rootFilter.filter(Arrays.asList(stone, stone)).size() == 1,
                "multiple category membership does not duplicate");

        CategoryFilterPredicate mixFilter = new CategoryFilterPredicate(store, "mix");
        check(mixFilter.accepts(plate), "manual + rule union");
        check(mixFilter.accepts(plate) && mixFilter.accepts(plate), "rule stable");
        check(!mixFilter.accepts(dirt), "manual/rule union excludes unrelated");

        CategoryFilterPredicate unclassified =
                new CategoryFilterPredicate(store, CategoryStore.SYSTEM_UNCATEGORIZED);
        check(unclassified.accepts(dirt), "unclassified dirt");
        check(unclassified.accepts(nbtB), "unclassified NBT B");
        check(!unclassified.accepts(stone), "classified stone not unclassified");
        check(!unclassified.accepts(plate), "classified plate not unclassified");
        check(unclassified.acceptsNonItem(), "non-item unaffected by unclassified");

        CategoryFilterPredicate emptyFilter =
                new CategoryFilterPredicate(store, empty.getId());
        check(emptyFilter.filter(universe).isEmpty(), "empty category");
        CategoryFilterPredicate emptyRuleFilter =
                new CategoryFilterPredicate(store, emptyRule.getId());
        check(emptyRuleFilter.filter(universe).isEmpty(), "empty rule");

        // Native search is already applied; classification only takes the intersection.
        List<ItemView> searchResult = Arrays.asList(stone, dirt, nbtA);
        List<ItemView> combined = rootFilter.filter(searchResult);
        check(combined.size() == 2 && combined.contains(stone) && combined.contains(nbtA),
                "search intersection");

        // Non-item stacks bypass the item predicate explicitly.
        check(mixFilter.acceptsNonItem(), "non-item is not misclassified");

        // Cache is invalidated by manual/rule/tree/name/delete/current category changes.
        CategoryFilterCache cache = new CategoryFilterCache();
        CategoryFilterPredicate cachedRoot = cache.get(store, "root");
        root.addManualItem(dirt.getKey());
        CategoryFilterPredicate afterManual = cache.get(store, "root");
        check(afterManual != cachedRoot, "manual change invalidates cache");
        check(afterManual.accepts(dirt), "manual change applied");

        root.setName("Root renamed");
        CategoryFilterPredicate afterRename = cache.get(store, "root");
        check(afterRename != afterManual, "rename invalidates cache");

        store.moveCategory("root", "other");
        CategoryFilterPredicate afterMove = cache.get(store, "root");
        check(afterMove != afterRename, "move invalidates cache");

        other.setRule(Rules.modId("not-gregtech"));
        CategoryFilterPredicate afterRule = cache.get(store, "other");
        check(afterRule != afterMove, "rule change invalidates cache");
        check(!afterRule.accepts(plate), "rule change applied");

        store.removeCategory("child");
        CategoryFilterPredicate afterDelete = cache.get(store, "root");
        check(afterDelete != afterRule, "delete invalidates cache");
        check(afterDelete.accepts(nbtA),
                "deleted child promoted grandchild to root; promoted content remains");
        CategoryFilterPredicate deleted = cache.get(store, "child");
        check(deleted.filter(universe).isEmpty(), "deleted category has no stale result");

        // JSON persistence must continue to work; the filter never writes JSON.
        String json = CategoryPersistence.toJson(store);
        check(json.contains("\"root\""), "category JSON unchanged");
        check(CategoryPersistence.fromJson(json).get("root") != null, "category JSON roundtrip");

        System.out.println("CategoryFilterSmokeTest: ALL CHECKS PASSED");
        System.out.println("all/unclassified/normal/parent/union/dedupe/metadata/NBT/search/empty/cache/delete/non-item: OK");
    }
}
