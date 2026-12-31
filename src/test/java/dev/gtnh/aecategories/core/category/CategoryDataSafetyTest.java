package dev.gtnh.aecategories.core.category;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/** CAT-01 R2 deletion/move/persistence safety tests. */
public final class CategoryDataSafetyTest {

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static ItemView item(String registry, String display) {
        return new ItemView(new ItemKey(registry, 0, ""), display, "test",
                java.util.Collections.<String, String>emptyMap(),
                new LinkedHashSet<String>());
    }

    private static Set<ItemKey> keys(ItemKey... values) {
        return new LinkedHashSet<ItemKey>(Arrays.asList(values));
    }

    public static void main(String[] args) throws Exception {
        ItemKey rootItem = new ItemKey("test:root", 0, "");
        ItemKey middleItem = new ItemKey("test:middle", 0, "");
        ItemKey leafItem = new ItemKey("test:leaf", 0, "");
        ItemKey siblingItem = new ItemKey("test:sibling", 0, "");
        ItemView rootView = item("test:root", "Root");
        ItemView middleView = item("test:middle", "Middle");
        ItemView leafView = item("test:leaf", "Leaf");
        ItemView siblingView = item("test:sibling", "Sibling");

        CategoryStore store = new CategoryStore();
        Category root = store.addCategory("root", "Root", null, 0);
        root.addManualItem(rootItem);
        root.setRule(Rules.modId("root-mod"));
        Category middle = store.addCategory("middle", "Middle", "root", 1);
        middle.addManualItem(middleItem);
        middle.setRule(Rules.modId("middle-mod"));
        Category leaf = store.addCategory("leaf", "Leaf", "middle", 2);
        leaf.addManualItem(leafItem);
        Category sibling = store.addCategory("sibling", "Sibling", "root", 3);
        sibling.addManualItem(siblingItem);
        sibling.setRule(Rules.modId("sibling-mod"));
        store.addCategory("empty", "Empty", "root", 4);

        Set<ItemKey> rootManualBefore = new LinkedHashSet<ItemKey>(root.getManualItems());
        Set<ItemKey> siblingManualBefore = new LinkedHashSet<ItemKey>(sibling.getManualItems());
        RuleNode siblingRuleBefore = sibling.getRule();

        // Delete middle: leaf is promoted to root; root/sibling contents stay fixed.
        CategoryStore.RemovalResult middleRemoval = store.removeCategory("middle");
        check(middleRemoval.removed, "middle removal");
        check("middle".equals(middleRemoval.id), "middle snapshot id");
        check("Middle".equals(middleRemoval.removedName), "middle snapshot name");
        check("root".equals(middleRemoval.previousParentId), "middle snapshot parent");
        check(middleRemoval.removedManualItems.contains(middleItem), "middle manual snapshot");
        check(middleRemoval.removedRule != null, "middle rule snapshot");
        check(store.get("leaf").getParentId().equals("root"), "middle child promoted to root");
        check(root.getManualItems().equals(rootManualBefore), "root manual unchanged by delete");
        check(sibling.getManualItems().equals(siblingManualBefore), "sibling manual unchanged");
        check(sibling.getRule() == siblingRuleBefore, "sibling rule unchanged");

        // Delete leaf: no children; snapshot is complete.
        CategoryStore.RemovalResult leafRemoval = store.removeCategory("leaf");
        check(leafRemoval.removed, "leaf removal");
        check(leafRemoval.reparentedChildren == 0, "leaf has no children");
        check(leafRemoval.removedManualItems.contains(leafItem), "leaf manual snapshot");
        check(leafRemoval.removedRule == null, "leaf rule snapshot");

        // Delete root: sibling becomes root-level; root snapshot keeps its data.
        CategoryStore.RemovalResult rootRemoval = store.removeCategory("root");
        check(rootRemoval.removed, "root removal");
        check(rootRemoval.previousParentId == null, "root previous parent null");
        check(rootRemoval.removedManualItems.contains(rootItem), "root manual snapshot");
        check(rootRemoval.removedRule != null, "root rule snapshot");
        check(store.get("sibling").getParentId() == null, "root child promoted to root level");
        check(sibling.getManualItems().equals(siblingManualBefore), "sibling unchanged after root delete");
        check(sibling.getRule() == siblingRuleBefore, "sibling rule unchanged after root delete");
        check(store.get("sibling") == sibling, "sibling survives");
        check(!store.removeCategory(CategoryStore.SYSTEM_ALL).removed, "system all protected");
        check(!store.removeCategory(CategoryStore.SYSTEM_UNCATEGORIZED).removed,
                "system unclassified protected");

        // Delete -> save -> load: deleted IDs do not reappear, surviving hierarchy is correct.
        CategoryStore persisted = new CategoryStore();
        Category p = persisted.addCategory("p", "P", null, 0);
        p.addManualItem(rootItem);
        p.setRule(Rules.modId("p-mod"));
        Category c = persisted.addCategory("c", "C", "p", 1);
        c.addManualItem(middleItem);
        Category d = persisted.addCategory("d", "D", "c", 2);
        d.addManualItem(leafItem);
        Category s = persisted.addCategory("s", "S", "p", 3);
        s.addManualItem(siblingItem);
        CategoryStore.RemovalResult removedC = persisted.removeCategory("c");
        check(removedC.removed, "persist remove");
        File file = File.createTempFile("aecat-safety", ".json");
        file.delete();
        CategoryPersistence.save(file, persisted);
        CategoryPersistence.LoadResult loaded = CategoryPersistence.load(file);
        check(!loaded.recoveredFromCorruption, "post-delete JSON load");
        check(loaded.store.get("c") == null, "removed category not resurrected");
        check(loaded.store.get("d").getParentId().equals("p"), "promoted child persisted");
        check(loaded.store.get("p").getManualItems().contains(rootItem), "parent manual persisted");
        check(loaded.store.get("s").getManualItems().contains(siblingItem), "sibling manual persisted");
        check(loaded.store.get("p").getRule() != null, "parent rule persisted");
        check(!new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).contains("\"c\""),
                "removed category id not rewritten");
        file.delete();

        // Move changes only parentId; manual/rule unchanged; cycle rejected.
        CategoryStore moving = new CategoryStore();
        Category anchor = moving.addCategory("anchor", "Anchor", null, 0);
        Category moved = moving.addCategory("moved", "Moved", "anchor", 1);
        moved.addManualItem(rootItem);
        moved.setRule(Rules.modId("moved-mod"));
        Category other = moving.addCategory("other", "Other", null, 2);
        Set<ItemKey> movedManualBefore = new LinkedHashSet<ItemKey>(moved.getManualItems());
        RuleNode movedRuleBefore = moved.getRule();
        moving.moveCategory("moved", "other");
        check("other".equals(moved.getParentId()), "move changes parent");
        check(moved.getManualItems().equals(movedManualBefore), "move preserves manual");
        check(moved.getRule() == movedRuleBefore, "move preserves rule");
        boolean cycle = false;
        try {
            moving.moveCategory("other", "moved");
        } catch (IllegalArgumentException expected) {
            cycle = true;
        }
        check(cycle, "cycle rejected");
        check(anchor.getId().equals("anchor") && other.getId().equals("other"),
                "move did not delete nodes");

        System.out.println("CategoryDataSafetyTest: ALL CHECKS PASSED");
        System.out.println("delete root/middle/leaf, child promotion, sibling/rule isolation, snapshot, JSON post-delete, move/cycle: OK");
        System.out.println("rootView=" + rootView.getKey() + " middleView=" + middleView.getKey()
                + " leafView=" + leafView.getKey() + " siblingView=" + siblingView.getKey());
    }
}
