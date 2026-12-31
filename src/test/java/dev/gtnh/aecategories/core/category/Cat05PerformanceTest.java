package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** CAT-05 scale probe with the requested 60k / 500 / 8 / 100k / 5k shape. */
public final class Cat05PerformanceTest {

    public static void main(String[] args) {
        long start = System.nanoTime();
        long beforeUsed = usedMemory();
        CategoryStore store = new CategoryStore();
        List<Category> categories = new ArrayList<Category>();
        for (int i = 0; i < 500; i++) {
            String id = "c" + i;
            String parent = i == 0 ? null : "c" + ((i - 1) / 2);
            Category category = store.addCategory(id, "Category " + i, parent, i % 5);
            categories.add(category);
        }
        int relations = 0;
        for (int i = 0; i < 100000; i++) {
            ItemKey key = key(i % 60000);
            categories.get(i % 500).addManualItem(key);
            relations++;
        }
        Category batchCategory = store.addCategory("batch", "Batch", null, 0);
        List<ItemKey> batchKeys = new ArrayList<ItemKey>();
        for (int i = 0; i < 5000; i++) {
            ItemKey key = key(100000 + i);
            batchCategory.addManualItem(key);
            batchKeys.add(key);
        }
        List<ItemView> universe = new ArrayList<ItemView>();
        for (int i = 0; i < 60000; i++) universe.add(view(key(i)));

        long filterStart = System.nanoTime();
        List<ItemView> union = store.effectiveItems(java.util.Arrays.asList("c0", "c1", "c2"), false, universe);
        List<ItemView> intersection = store.effectiveItems(java.util.Arrays.asList("c0", "c1"), true, universe);
        long filterMs = (System.nanoTime() - filterStart) / 1000000L;

        int[] saves = new int[]{0};
        ItemEditSession session = new ItemEditSession(store, () -> { saves[0]++; return true; });
        long batchStart = System.nanoTime();
        BatchEditResult result = session.removeFromCategories(batchKeys, Collections.singletonList("batch"));
        long batchMs = (System.nanoTime() - batchStart) / 1000000L;

        long totalMs = (System.nanoTime() - start) / 1000000L;
        long afterUsed = usedMemory();
        System.out.println("CAT05_PERF candidates=60000 categories=500 depth<=8 relations=" + relations
                + " batch=5000");
        System.out.println("CAT05_PERF filter_union=" + union.size() + " filter_intersection="
                + intersection.size() + " filter_ms=" + filterMs);
        System.out.println("CAT05_PERF batch_saves=" + saves[0] + " changed_relations=" + result.changedRelations
                + " batch_ms=" + batchMs + " total_ms=" + totalMs);
        System.out.println("CAT05_PERF heap_delta_bytes=" + (afterUsed - beforeUsed)
                + " used_bytes=" + afterUsed);
        if (saves[0] != 1) throw new AssertionError("batch save count must be one");
        if (result.changedRelations != 5000) throw new AssertionError("batch relation count");
        if (union.size() == 0) throw new AssertionError("union unexpectedly empty");
    }

    private static long usedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private static ItemKey key(int i) {
        return new ItemKey("perf:item", i, "");
    }

    private static ItemView view(ItemKey key) {
        return new ItemView(key, "Perf " + key.getMetadata(), "perf",
                Collections.<String, String>emptyMap(), Collections.<String>emptySet());
    }
}
