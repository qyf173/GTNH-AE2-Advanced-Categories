package dev.gtnh.aecategories.core.category;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Java 8 smoke tests for CAT-01. No JUnit/Minecraft required. */
public final class CategoryEngineSmokeTest {

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static ItemView item(String registry, int meta, String nbt, String display,
            String mod, String... ores) {
        return new ItemView(new ItemKey(registry, meta, nbt), display, mod,
                nbtFields(nbt), new LinkedHashSet<String>(Arrays.asList(ores)));
    }

    private static Map<String, String> nbtFields(String nbt) {
        Map<String, String> result = new java.util.LinkedHashMap<String, String>();
        if ("a".equals(nbt)) {
            result.put("tag.a", "1");
        } else if ("b".equals(nbt)) {
            result.put("tag.a", "2");
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        ItemView stone = item("minecraft:stone", 0, "", "Stone", "minecraft");
        ItemView plate = item("gregtech:plateTitanium", 0, "", "Titanium Plate", "gregtech",
                "plateTitanium");
        ItemView dust = item("gregtech:dustTitanium", 0, "", "Titanium Dust", "gregtech",
                "dustTitanium");
        ItemView nbtA = item("test:nbt", 0, "a", "NBT A", "test");
        ItemView nbtB = item("test:nbt", 0, "b", "NBT B", "test");
        ItemView dirt = item("minecraft:dirt", 0, "", "Dirt", "minecraft");
        List<ItemView> universe = Arrays.asList(stone, plate, dust, nbtA, nbtB, dirt);

        CategoryStore store = new CategoryStore();
        check(store.getNormalCategories().isEmpty(), "no preset normal categories");
        Category base = store.addCategory("base", "基础", null, 1);
        base.addManualItem(stone.getKey());
        base.addManualItem(plate.getKey());
        Category industrial = store.addCategory("industrial", "工业", null, 2);
        industrial.setRule(Rules.modId("gregtech"));
        Category titanium = store.addCategory("titanium", "钛", null, 3);
        titanium.setRule(Rules.and(
                Rules.displayContains("Titanium"),
                Rules.not(Rules.displayContains("Dust"))));
        Category nbtCat = store.addCategory("nbt", "NBT", null, 4);
        nbtCat.addManualItem(nbtA.getKey());
        Category parent = store.addCategory("parent", "父级", null, 0);
        store.moveCategory("nbt", "parent");

        check(base.matchesDirect(stone), "manual membership");
        check(industrial.matchesDirect(plate), "rule membership");
        check(!titanium.matchesDirect(dust), "NOT rule");
        check(titanium.matchesDirect(plate), "AND rule");

        // One item can be in multiple categories.
        check(base.matchesDirect(plate) && industrial.matchesDirect(plate),
                "multi-category membership");

        // Parent union + de-duplication.
        store.moveCategory("base", "parent");
        store.moveCategory("industrial", "parent");
        List<ItemView> parentItems = store.effectiveItems("parent", universe);
        check(parentItems.size() == 4, "parent union should be stone/plate/dust/nbtA");
        check(count(parentItems, stone) == 1, "duplicate item must be removed");
        check(count(parentItems, plate) == 1, "cross-branch item must count once");

        // NBT identity and exact match.
        check(!nbtA.getKey().equals(nbtB.getKey()), "different NBT must be distinct");
        nbtCat.setRule(Rules.nbtField("tag.a", "1"));
        check(nbtCat.matchesDirect(nbtA), "partial NBT match A");
        check(!nbtCat.matchesDirect(nbtB), "partial NBT match B");
        nbtCat.setRule(Rules.nbtExact("a"));
        check(nbtCat.matchesDirect(nbtA), "exact NBT match A");
        check(!nbtCat.matchesDirect(nbtB), "exact NBT match B");

        // Unclassified is the complement of all normal category direct members.
        List<ItemView> unclassified = store.effectiveItems(CategoryStore.SYSTEM_UNCATEGORIZED, universe);
        check(count(unclassified, dirt) == 1, "dirt should be unclassified");
        check(count(unclassified, stone) == 0, "stone is classified");

        // Arbitrary depth tree, free names, and cross-branch leaf membership.
        CategoryStore deepStore = new CategoryStore();
        Category deepRoot = deepStore.addCategory("deep-root", "随便起名", null, 0);
        Category deepA = deepStore.addCategory("deep-a", "同名也可以", "deep-root", 1);
        Category deepB = deepStore.addCategory("deep-b", "同名也可以", "deep-a", 2);
        Category deepC = deepStore.addCategory("deep-c", "任意层级", "deep-b", 3);
        deepC.addManualItem(nbtB.getKey());
        check(deepStore.effectiveItems("deep-root", universe).size() == 1,
                "deep tree parent union");
        check(deepStore.getChildren("deep-a").get(0).getId().equals("deep-b"),
                "arbitrary depth parent link");
        check(deepRoot.getId().equals("deep-root"), "free category name");
        check(deepStore.getNormalCategories().size() == 4, "deep tree node count");

        // Move only changes parent; contents of the moved and sibling nodes do not change.
        RuleNode industrialRule = industrial.getRule();
        Set<ItemKey> baseManualBefore = new java.util.LinkedHashSet<ItemKey>(base.getManualItems());
        deepStore.moveCategory("deep-b", "deep-root");
        check(deepStore.get("deep-c").getParentId().equals("deep-b"),
                "move keeps descendants attached");
        check(deepStore.get("deep-b").getRule() == null,
                "move keeps moved rule state");
        check(base.getManualItems().equals(baseManualBefore), "move does not alter manual contents");
        check(industrial.getRule() == industrialRule, "move does not alter other rule");

        // Empty category.
        Category empty = store.addCategory("empty", "空", null, 9);
        check(store.effectiveItems(empty.getId(), universe).isEmpty(), "empty category");

        // JSON round trip.
        String json = CategoryPersistence.toJson(store);
        CategoryStore loaded = CategoryPersistence.fromJson(json);
        check(loaded.get("base") != null, "json category id");
        check(loaded.get("base").getManualItems().contains(stone.getKey()), "json manual item");
        check(loaded.get("titanium").getRule().matches(plate), "json rule");
        check(loaded.get("titanium").getRule().matches(plate), "json nested rule");

        // File save/load and corrupt recovery.
        File temp = File.createTempFile("aecategories-test", ".json");
        temp.delete();
        CategoryPersistence.save(temp, store);
        CategoryPersistence.LoadResult loadedFile = CategoryPersistence.load(temp);
        check(!loadedFile.recoveredFromCorruption, "valid file load");
        check(loadedFile.store.get("parent") != null, "file category");
        Files.write(temp.toPath(), "{not valid json".getBytes(StandardCharsets.UTF_8));
        CategoryPersistence.LoadResult corrupt = CategoryPersistence.load(temp);
        check(corrupt.recoveredFromCorruption, "corrupt file recovery");
        check(corrupt.store.get("base") == null, "corrupt file returns empty store");
        check(corrupt.quarantinedFile != null && corrupt.quarantinedFile.exists(),
                "corrupt file quarantine");

        // Remove/reparent and system protection.
        Category removable = store.addCategory("removable", "可删", "parent", 10);
        removable.addManualItem(dirt.getKey());
        Category child = store.addCategory("child", "子", "removable", 11);
        Set<ItemKey> parentManualBeforeDelete = new java.util.LinkedHashSet<ItemKey>(
                store.get("parent").getManualItems());
        CategoryStore.RemovalResult removal = store.removeCategory("removable");
        check(removal.removed, "normal category removed");
        check(removal.reparentedChildren == 1, "child reparented");
        check(store.get("child").getParentId().equals("parent"), "child parent");
        check(removal.removedManualItems.contains(dirt.getKey()),
                "removed manual items returned, not merged");
        check(!store.get("parent").getManualItems().contains(dirt.getKey()),
                "delete must not silently change parent membership");
        check(store.get("parent").getManualItems().equals(parentManualBeforeDelete),
                "delete leaves parent membership intact");
        check(!store.removeCategory(CategoryStore.SYSTEM_ALL).removed, "system category protected");
        check(store.get("child") != null, "child survives");

        // Cycle protection.
        boolean cycleRejected = false;
        try {
            store.moveCategory("parent", "child");
        } catch (IllegalArgumentException expected) {
            cycleRejected = true;
        }
        check(cycleRejected, "cycle rejected");

        // Rules: OR and metadata / ore dictionary.
        check(Rules.or(Rules.modId("minecraft"), Rules.modId("gregtech")).matches(stone),
                "OR rule");
        check(Rules.metadata(0).matches(stone), "metadata");
        check(Rules.oreDictionary("plateTitanium").matches(plate), "ore dictionary");
        check(Rules.registryContains("plate").matches(plate), "registry contains");
        check(Rules.registryExact("minecraft:stone").matches(stone), "registry exact");

        System.out.println("CategoryEngineSmokeTest: ALL CHECKS PASSED");
        System.out.println("multi-category, NBT, AND/OR/NOT, parent union, unclassified, JSON, corrupt recovery, removal, cycle: OK");
        temp.delete();
    }

    private static int count(List<ItemView> items, ItemView target) {
        int count = 0;
        for (ItemView item : items) {
            if (item.getKey().equals(target.getKey())) {
                count++;
            }
        }
        return count;
    }
}
