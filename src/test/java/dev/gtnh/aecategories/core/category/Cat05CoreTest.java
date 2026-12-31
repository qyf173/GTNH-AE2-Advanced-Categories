package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** CAT-05 core regression: multi-filter, one-save batch, history, favorites and lookup. */
public final class Cat05CoreTest {

    private static int checks;

    public static void main(String[] args) {
        check(selectionUnionIntersection(), "selection union/intersection/dedupe");
        check(multiTargetAndMove(), "multi-target add/move");
        check(batchRemoveSavesOnce(), "500-member batch remove saves once");
        check(saveFailureRollback(), "save failure and exception rollback");
        check(historyRedoLimit(), "undo/redo and history limit");
        check(categoryDeleteRestore(), "category delete full restore");
        check(favoritesPersistence(), "favorite persistence");
        check(reverseLookup(), "reverse membership status");
        check(countsAndExclusions(), "effective counts and exclusions");
        check(domainIsolation(), "domain/session isolation");
        System.out.println("Cat05CoreTest PASS: " + checks + " checks");
    }

    private static boolean selectionUnionIntersection() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        Category b = store.addCategory("b", "B", null, 1);
        Category child = store.addCategory("child", "Child", "a", 0);
        ItemKey k1 = key(1), k2 = key(2), k3 = key(3), k4 = key(4);
        a.addManualItem(k1); a.addManualItem(k2); a.addExcludedItem(k3);
        b.addManualItem(k2); b.addManualItem(k3);
        child.addManualItem(k4);
        List<ItemView> universe = views(k1, k2, k3, k4, k1);
        List<ItemView> union = store.effectiveItems(Arrays.asList("a", "b"), false, universe);
        List<ItemView> intersection = store.effectiveItems(Arrays.asList("a", "b"), true, universe);
        Set<ItemKey> unionKeys = keys(union);
        Set<ItemKey> intersectionKeys = keys(intersection);
        return unionKeys.size() == 4 && unionKeys.containsAll(Arrays.asList(k1, k2, k3, k4))
                && intersectionKeys.size() == 1 && intersectionKeys.contains(k2)
                && store.effectiveManualCount("a") == 3;
    }

    private static boolean multiTargetAndMove() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        Category b = store.addCategory("b", "B", null, 1);
        Category c = store.addCategory("c", "C", null, 2);
        ItemKey k = key(10);
        a.addManualItem(k);
        int[] saves = new int[]{0};
        ItemEditSession session = new ItemEditSession(store, () -> { saves[0]++; return true; });
        BatchEditResult add = session.addToCategories(Collections.singletonList(k),
                Arrays.asList("b", "c", "b"));
        BatchEditResult move = session.moveFromCategory("a", Collections.singletonList(k),
                Arrays.asList("b", "c"));
        return add.changed() && add.changesByCategory.size() == 2 && move.changed()
                && !a.getManualItems().contains(k) && b.getManualItems().contains(k)
                && c.getManualItems().contains(k) && saves[0] == 2;
    }

    private static boolean batchRemoveSavesOnce() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        List<ItemKey> keys = new ArrayList<ItemKey>();
        for (int i = 0; i < 500; i++) {
            ItemKey key = key(i);
            keys.add(key);
            a.addManualItem(key);
        }
        int[] saves = new int[]{0};
        ItemEditSession session = new ItemEditSession(store, () -> { saves[0]++; return true; });
        BatchEditResult result = session.removeFromCategories(keys, Collections.singletonList("a"));
        return result.changed() && saves[0] == 1 && a.getManualItems().isEmpty()
                && result.requestedResources == 500 && result.changedRelations == 500;
    }

    private static boolean saveFailureRollback() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        ItemKey key = key(20);
        a.addManualItem(key);
        ItemEditSession fail = new ItemEditSession(store, () -> false);
        BatchEditResult result = fail.removeFromCategories(Collections.singletonList(key),
                Collections.singletonList("a"));
        boolean rollback = !result.saved && result.rolledBack
                && store.get("a").getManualItems().contains(key);
        ItemEditSession exception = new ItemEditSession(store, () -> { throw new RuntimeException("boom"); });
        BatchEditResult result2 = exception.removeFromCategories(Collections.singletonList(key),
                Collections.singletonList("a"));
        return rollback && !result2.saved && result2.rolledBack
                && store.get("a").getManualItems().contains(key) && !fail.canUndo();
    }

    private static boolean historyRedoLimit() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        Category b = store.addCategory("b", "B", null, 1);
        int[] saves = new int[]{0};
        ItemEditSession session = new ItemEditSession(store, () -> { saves[0]++; return true; });
        for (int i = 0; i < 12; i++) {
            ItemKey key = key(100 + i);
            session.addToCategories(Collections.singletonList(key), Collections.singletonList("b"));
        }
        if (session.undoCount() != 10) return false;
        if (!session.undo() || !session.canRedo()) return false;
        ItemKey first = key(111);
        boolean redo = session.redo();
        session.addToCategories(Collections.singletonList(key(999)), Collections.singletonList("a"));
        return redo && !session.canRedo();
    }

    private static boolean categoryDeleteRestore() {
        CategoryStore store = new CategoryStore();
        Category parent = store.addCategory("p", "P", null, 0);
        Category category = store.addCategory("c", "C", "p", 3);
        category.setFavorite(true);
        category.setFavoriteOrder(2);
        category.addManualItem(key(1));
        category.addExcludedItem(key(2));
        category.setRule(Rules.displayContains("x"));
        int[] saves = new int[]{0};
        ItemEditSession session = new ItemEditSession(store, () -> { saves[0]++; return true; });
        CategoryStore.Snapshot before = session.capture();
        store.removeCategory("c");
        session.recordEdit(before);
        boolean undone = session.undo();
        Category restored = store.get("c");
        return undone && restored != null && "p".equals(restored.getParentId()) && restored.getOrder() == 3
                && restored.isFavorite() && restored.getFavoriteOrder() == 2
                && restored.getManualItems().contains(key(1)) && restored.getExcludedItems().contains(key(2))
                && restored.getRule() != null && saves[0] == 1;
    }

    private static boolean favoritesPersistence() {
        CategoryStore store = new CategoryStore();
        Category c = store.addCategory("c", "C", null, 0);
        c.setFavorite(true); c.setFavoriteOrder(7);
        CategoryStore loaded = CategoryPersistence.fromJson(CategoryPersistence.toJson(store));
        Category back = loaded.get("c");
        if (back == null || !back.isFavorite() || back.getFavoriteOrder() != 7) return false;
        GenericCategoryStore<FluidKey> fluid = new GenericCategoryStore<FluidKey>();
        GenericCategory<FluidKey> f = fluid.addCategory("f", "F", null, 0);
        f.setFavorite(true); f.setFavoriteOrder(3);
        String json = CategoryProfileData.storeToJson(CategoryDomain.FLUID, fluid).toString();
        GenericCategoryStore<FluidKey> loadedFluid = new GenericCategoryStore<FluidKey>();
        CategoryProfileData.readStore(new com.google.gson.JsonParser().parse(json).getAsJsonObject(),
                CategoryDomain.FLUID, loadedFluid);
        return loadedFluid.get("f").isFavorite() && loadedFluid.get("f").getFavoriteOrder() == 3;
    }

    private static boolean reverseLookup() {
        CategoryStore store = new CategoryStore();
        Category parent = store.addCategory("p", "P", null, 0);
        Category child = store.addCategory("c", "C", "p", 0);
        ItemKey key = key(30);
        child.addManualItem(key);
        Map<String, ReverseMembership.Status> before = ReverseMembership.itemStatuses(store, key);
        parent.addExcludedItem(key);
        Map<String, ReverseMembership.Status> after = ReverseMembership.itemStatuses(store, key);
        return before.get("p") == ReverseMembership.Status.INHERITED
                && before.get("c") == ReverseMembership.Status.DIRECT
                && after.get("p") == ReverseMembership.Status.EXCLUDED
                && after.get("c") == ReverseMembership.Status.DIRECT;
    }

    private static boolean countsAndExclusions() {
        CategoryStore store = new CategoryStore();
        Category parent = store.addCategory("p", "P", null, 0);
        Category child = store.addCategory("c", "C", "p", 0);
        parent.addManualItem(key(1)); child.addManualItem(key(2));
        if (store.effectiveManualCount("p") != 2) return false;
        parent.addExcludedItem(key(2));
        return store.effectiveManualCount("p") == 1
                && store.effectiveManualCount("c") == 1;
    }

    private static boolean domainIsolation() {
        GenericCategoryStore<FluidKey> fluid = new GenericCategoryStore<FluidKey>();
        GenericCategoryStore<EssentiaKey> essentia = new GenericCategoryStore<EssentiaKey>();
        fluid.addCategory("f", "F", null, 0);
        essentia.addCategory("e", "E", null, 0);
        FluidKey fk = new FluidKey("water", "");
        EssentiaKey ek = new EssentiaKey("aer");
        int[] fs = new int[]{0};
        int[] es = new int[]{0};
        GenericEditSession<FluidKey> fSession = new GenericEditSession<FluidKey>(fluid, () -> { fs[0]++; return true; });
        GenericEditSession<EssentiaKey> eSession = new GenericEditSession<EssentiaKey>(essentia, () -> { es[0]++; return true; });
        fSession.addToCategories(Collections.singletonList(fk), Collections.singletonList("f"));
        eSession.addToCategories(Collections.singletonList(ek), Collections.singletonList("e"));
        return fluid.get("f").getManualItems().contains(fk)
                && !fluid.get("f").getManualItems().contains(ek)
                && essentia.get("e").getManualItems().contains(ek)
                && fSession.canUndo() && eSession.canUndo() && fs[0] == 1 && es[0] == 1;
    }

    private static ItemKey key(int i) {
        return new ItemKey("test:item", i, "");
    }

    private static List<ItemView> views(ItemKey... keys) {
        List<ItemView> result = new ArrayList<ItemView>();
        for (ItemKey key : keys) {
            result.add(new ItemView(key, key.getRegistryName() + "@" + key.getMetadata(), "test",
                    Collections.<String, String>emptyMap(), Collections.<String>emptySet()));
        }
        return result;
    }

    private static Set<ItemKey> keys(List<ItemView> views) {
        Set<ItemKey> result = new LinkedHashSet<ItemKey>();
        for (ItemView view : views) result.add(view.getKey());
        return result;
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError("FAIL: " + name);
        checks++;
        System.out.println("PASS: " + name);
    }
}
