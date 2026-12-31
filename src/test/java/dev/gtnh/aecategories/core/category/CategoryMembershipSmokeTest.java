package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.filter.CategoryFilterCache;
import dev.gtnh.aecategories.core.filter.CategoryFilterPredicate;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** CAT-03B-1 data-layer tests: manual membership, exclusions, v2 JSON, save rollback. */
public final class CategoryMembershipSmokeTest {

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static ItemView view(String registry, int metadata, String nbt) {
        return new ItemView(new ItemKey(registry, metadata, nbt), registry, "test",
                Collections.<String, String>emptyMap(), Collections.<String>emptySet());
    }

    private static final class SaveState implements CategorySaveHandler {
        boolean allow = true;
        int calls;

        @Override
        public boolean save() {
            calls++;
            return allow;
        }
    }

    public static void main(String[] args) throws Exception {
        ItemView stone = view("minecraft:stone", 0, "");
        ItemView granite = view("minecraft:stone", 1, "");
        ItemView nbtA = view("test:nbt", 0, "a");
        ItemView nbtB = view("test:nbt", 0, "b");
        ItemView dirt = view("minecraft:dirt", 0, "");
        ItemView bulkItem = view("test:bulk", 0, "");
        ItemView bulkItem2 = view("test:bulk2", 0, "");
        List<ItemView> universe = Arrays.asList(stone, granite, nbtA, nbtB, dirt);

        SaveState saves = new SaveState();
        CategoryStore store = new CategoryStore();
        CategoryMembershipService service = new CategoryMembershipService(store, saves);
        Category cat = store.addCategory("cat", "Cat", null, 1);

        // 1. Add and 2. duplicate add.
        MembershipResult add = service.addManualItem("cat", stone.getKey());
        check(add.status == MembershipResult.Status.ADDED, "add manual item");
        check(cat.getManualItems().contains(stone.getKey()), "manual set contains item");
        check(saves.calls == 1, "successful add saved once");
        MembershipResult duplicate = service.addManualItem("cat", stone.getKey());
        check(duplicate.status == MembershipResult.Status.ALREADY_PRESENT,
                "duplicate add is not a second write");
        check(saves.calls == 1, "duplicate add does not save");
        check(cat.getManualItems().size() == 1, "duplicate does not duplicate");

        // 2b. One-time condition materialization: one transaction/save, no rule.
        Category bulk = store.addCategory("bulk", "Bulk", null, 20);
        int savesBeforeBulk = saves.calls;
        MembershipResult bulkResult = service.addManualItems("bulk",
                Arrays.asList(bulkItem.getKey(), bulkItem2.getKey()));
        check(bulkResult.status == MembershipResult.Status.ADDED, "bulk one-time add");
        check(bulkResult.requested == 2 && bulkResult.added == 2
                && bulkResult.skipped == 0 && bulkResult.failed == 0,
                "bulk result exposes requested/added/skipped/failed");
        check(bulk.getManualItems().contains(bulkItem.getKey())
                && bulk.getManualItems().contains(bulkItem2.getKey()), "bulk keys materialized");
        check(bulk.getRule() == null, "one-time condition must not create a rule");
        check(saves.calls == savesBeforeBulk + 1, "bulk add saves once");
        MembershipResult bulkAgain = service.addManualItems("bulk",
                Arrays.asList(bulkItem.getKey(), bulkItem2.getKey()));
        check(bulkAgain.status == MembershipResult.Status.ALREADY_PRESENT,
                "duplicate bulk add");
        check(bulkAgain.requested == 2 && bulkAgain.added == 0
                && bulkAgain.skipped == 2 && bulkAgain.failed == 0,
                "already-present keys are reported, not silently dropped");
        check(saves.calls == savesBeforeBulk + 1, "duplicate bulk does not save");

        // Duplicate identity inside one request must be reported as skipped.
        Category duplicateBatch = store.addCategory("duplicate-batch", "Duplicate", null, 21);
        MembershipResult duplicateKeys = service.addManualItems("duplicate-batch",
                Arrays.asList(bulkItem.getKey(), bulkItem.getKey()));
        check(duplicateKeys.status == MembershipResult.Status.ADDED
                && duplicateKeys.requested == 2 && duplicateKeys.added == 1
                && duplicateKeys.skipped == 1 && duplicateKeys.failed == 0,
                "duplicate ItemKey is counted and reported");
        check(duplicateKeys.skippedItems.size() == 1, "duplicate key has a concrete report entry");

        // 3. Multiple categories.
        Category second = store.addCategory("second", "Second", null, 2);
        check(service.addManualItem("second", stone.getKey()).status
                == MembershipResult.Status.ADDED, "same key in a second category");
        check(second.getManualItems().contains(stone.getKey()), "second manual set");
        check(cat.getManualItems().contains(stone.getKey()), "first membership survives");

        // 4. Remove a purely manual item.
        MembershipResult removeManual = service.removeItemFromCategory("cat", stone.getKey(), stone);
        check(removeManual.status == MembershipResult.Status.REMOVED, "remove pure manual");
        check(!cat.getManualItems().contains(stone.getKey()), "manual removed");
        check(!cat.isExcluded(stone.getKey()), "pure manual removal needs no exclusion");
        check(second.getManualItems().contains(stone.getKey()), "other category untouched");

        // 5. Rule-only removal writes an exclusion.
        Category ruleCat = store.addCategory("rule", "Rule", null, 3);
        ruleCat.setRule(Rules.registryExact("minecraft:stone"));
        MembershipResult removeRule = service.removeItemFromCategory("rule", stone.getKey(), stone);
        check(removeRule.status == MembershipResult.Status.REMOVED, "remove rule match");
        check(removeRule.previousSource == MembershipResult.Source.RULE, "rule source");
        check(ruleCat.isExcluded(stone.getKey()), "rule removal exclusion");
        check(!ruleCat.matchesDirect(stone), "rule exclusion blocks direct match");
        check(service.sourceOf("rule", stone) == MembershipResult.Source.NONE,
                "excluded rule item has no membership source");

        // 6. Manual + rule removal.
        Category mixed = store.addCategory("mixed", "Mixed", null, 4);
        mixed.addManualItem(stone.getKey());
        mixed.setRule(Rules.registryExact("minecraft:stone"));
        MembershipResult removeMixed = service.removeItemFromCategory("mixed", stone.getKey(), stone);
        check(removeMixed.status == MembershipResult.Status.REMOVED, "remove mixed");
        check(removeMixed.previousSource == MembershipResult.Source.MANUAL_AND_RULE,
                "mixed source");
        check(!mixed.getManualItems().contains(stone.getKey())
                && mixed.isExcluded(stone.getKey()), "mixed manual removed and excluded");

        // 7/8. Parent exclusion hides a child item but does not edit the child.
        Category parent = store.addCategory("parent", "Parent", null, 5);
        Category child = store.addCategory("child", "Child", "parent", 1);
        child.addManualItem(granite.getKey());
        check(service.sourceOf("parent", granite) == MembershipResult.Source.DESCENDANT,
                "parent source is descendant before removal");
        check(service.sourceOf("child", granite) == MembershipResult.Source.MANUAL,
                "child source is manual");
        MembershipResult removeFromParent =
                service.removeItemFromCategory("parent", granite.getKey(), granite);
        check(removeFromParent.status == MembershipResult.Status.REMOVED, "parent remove descendant");
        check(removeFromParent.previousSource == MembershipResult.Source.DESCENDANT,
                "descendant source");
        check(parent.isExcluded(granite.getKey()), "parent exclusion recorded");
        check(child.getManualItems().contains(granite.getKey()), "child manual untouched");
        CategoryFilterPredicate parentFilter = new CategoryFilterPredicate(store, "parent");
        CategoryFilterPredicate childFilter = new CategoryFilterPredicate(store, "child");
        check(!parentFilter.accepts(granite), "parent filter hides excluded descendant");
        check(childFilter.accepts(granite), "child filter keeps its own item");
        check(store.effectiveItems("parent", universe).size() == 0,
                "parent effective items exclude descendant");

        // 9. Re-add clears exclusion.
        MembershipResult readd = service.addManualItem("parent", granite.getKey());
        check(readd.status == MembershipResult.Status.ADDED, "re-add excluded item");
        check(!parent.isExcluded(granite.getKey()), "re-add clears exclusion");
        check(parentFilter.accepts(granite), "re-add visible");

        // 10/11. Metadata and NBT remain distinct.
        check(service.addManualItem("cat", granite.getKey()).status
                == MembershipResult.Status.ADDED, "add metadata variant");
        check(cat.matchesDirect(granite), "metadata variant direct");
        check(!cat.matchesDirect(stone), "stone no longer in cat");
        check(service.addManualItem("cat", nbtA.getKey()).status
                == MembershipResult.Status.ADDED, "add NBT A");
        check(cat.matchesDirect(nbtA), "NBT A direct");
        check(!cat.matchesDirect(nbtB), "NBT B distinct");

        // 12. Unclassified semantics. Remove the earlier multi-category manual
        // membership so stone is represented only by the excluded rule.
        service.removeItemFromCategory("second", stone.getKey(), stone);
        CategoryFilterPredicate unclassified =
                new CategoryFilterPredicate(store, CategoryStore.SYSTEM_UNCATEGORIZED);
        check(unclassified.accepts(stone), "rule-excluded stone is unclassified");
        check(unclassified.accepts(dirt), "unrelated dirt is unclassified");
        check(!unclassified.accepts(granite), "parent-excluded but child-owned item is classified");
        check(!unclassified.accepts(nbtA), "manual NBT A is classified");

        // 13. JSON v1 migration.
        String v1 = "{\"version\":1,\"categories\":[{\"id\":\"legacy\",\"name\":\"Legacy\","
                + "\"order\":1,\"manual\":[{\"registry\":\"minecraft:stone\",\"metadata\":0,\"nbt\":\"\"}],"
                + "\"rule\":{\"type\":\"leaf\",\"leafType\":\"REGISTRY_EXACT\",\"text\":\"minecraft:stone\"}}]}";
        CategoryStore migrated = CategoryPersistence.fromJson(v1);
        check(migrated.get("legacy") != null, "v1 category loaded");
        check(migrated.get("legacy").getManualItems().contains(stone.getKey()), "v1 manual preserved");
        check(migrated.get("legacy").getRule() != null, "v1 rule preserved");
        check(migrated.get("legacy").getExcludedItems().isEmpty(), "v1 gets empty exclusions");
        String migratedJson = CategoryPersistence.toJson(migrated);
        check(migratedJson.contains("\"version\":2"), "saving migrates to v2");
        check(migratedJson.contains("\"excluded\":[]"), "v2 writes excluded array");

        // 14. v2 round trip with exclusions.
        CategoryStore v2Store = new CategoryStore();
        Category v2Cat = v2Store.addCategory("v2", "V2", null, 0);
        v2Cat.addManualItem(stone.getKey());
        v2Cat.addExcludedItem(dirt.getKey());
        String v2 = CategoryPersistence.toJson(v2Store);
        CategoryStore loadedV2 = CategoryPersistence.fromJson(v2);
        check(loadedV2.get("v2").getManualItems().contains(stone.getKey()), "v2 manual roundtrip");
        check(loadedV2.get("v2").getExcludedItems().contains(dirt.getKey()), "v2 excluded roundtrip");
        check(loadedV2.get("v2").isExcluded(dirt.getKey()), "v2 exclusion identity");

        // 15. RemovalResult snapshot contains exclusions.
        Category removable = store.addCategory("removable", "Removable", null, 10);
        removable.addManualItem(dirt.getKey());
        removable.addExcludedItem(granite.getKey());
        CategoryStore.RemovalResult removal = store.removeCategory("removable");
        check(removal.removed, "removable category removed");
        check(removal.removedManualItems.contains(dirt.getKey()), "removal manual snapshot");
        check(removal.removedExcludedItems.contains(granite.getKey()), "removal excluded snapshot");

        // 16. Save failure restores memory and does not bump revision.
        SaveState failing = new SaveState();
        failing.allow = false;
        CategoryStore failureStore = new CategoryStore();
        Category failureCat = failureStore.addCategory("failure", "Failure", null, 0);
        CategoryMembershipService failureService =
                new CategoryMembershipService(failureStore, failing);
        long revisionBefore = failureStore.getRevision();
        Set<ItemKey> manualBefore = new LinkedHashSet<ItemKey>(failureCat.getManualItems());
        MembershipResult failed = failureService.addManualItem("failure", stone.getKey());
        check(failed.status == MembershipResult.Status.SAVE_FAILED, "save failure status");
        check(failureCat.getManualItems().equals(manualBefore), "save failure rolls back manual");
        check(failureStore.getRevision() == revisionBefore, "save failure does not bump revision");
        check(failed.message.contains("rejected"), "save failure is not silent");

        SaveState failRemove = new SaveState();
        failRemove.allow = false;
        CategoryStore failRemoveStore = new CategoryStore();
        Category failRemoveCat = failRemoveStore.addCategory("fail-remove", "Fail Remove", null, 0);
        failRemoveCat.setRule(Rules.registryExact("minecraft:stone"));
        CategoryMembershipService failRemoveService =
                new CategoryMembershipService(failRemoveStore, failRemove);
        long failRemoveRevision = failRemoveStore.getRevision();
        MembershipResult failedRemove =
                failRemoveService.removeItemFromCategory("fail-remove", stone.getKey(), stone);
        check(failedRemove.status == MembershipResult.Status.SAVE_FAILED,
                "remove save failure status");
        check(!failRemoveCat.isExcluded(stone.getKey())
                && failRemoveCat.matchesDirect(stone), "remove save failure rolls back exclusion");
        check(failRemoveStore.getRevision() == failRemoveRevision,
                "remove save failure revision unchanged");

        // 17. Cache invalidation after service edits.
        CategoryFilterCache cache = new CategoryFilterCache();
        CategoryFilterPredicate before = cache.get(store, "cat");
        service.addManualItem("cat", nbtB.getKey());
        CategoryFilterPredicate afterAdd = cache.get(store, "cat");
        check(afterAdd != before, "manual edit invalidates cache");
        check(afterAdd.accepts(nbtB), "cache sees new manual item");
        service.removeItemFromCategory("cat", nbtB.getKey(), nbtB);
        CategoryFilterPredicate afterRemove = cache.get(store, "cat");
        check(afterRemove != afterAdd, "exclusion invalidates cache");
        check(!afterRemove.accepts(nbtB), "cache sees exclusion");

        // 18. Deleted category leaves no stale predicate or exclusion.
        String deletedJson = CategoryPersistence.toJson(store);
        CategoryFilterPredicate deleted = cache.get(store, "removable");
        check(!store.removeCategory("removable").removed, "already deleted category");
        check(!deleted.accepts(dirt), "deleted category snapshot rejects items");
        check(CategoryPersistence.fromJson(deletedJson).get("removable") == null,
                "deleted category absent from JSON");

        // File save/load of exclusions.
        File file = File.createTempFile("aecat-membership", ".json");
        file.delete();
        CategoryPersistence.save(file, store);
        CategoryPersistence.LoadResult loadedFile = CategoryPersistence.load(file);
        check(!loadedFile.recoveredFromCorruption, "membership file load");
        check(loadedFile.store.get("parent").isExcluded(granite.getKey()) == false,
                "re-added parent exclusion cleared in file");
        check(loadedFile.store.get("rule").isExcluded(stone.getKey()), "rule exclusion persisted");
        file.delete();

        System.out.println("CategoryMembershipSmokeTest: ALL CHECKS PASSED");
        System.out.println("add/duplicate/multi/remove/manual/rule/mixed/parent/readd/"
                + "metadata/NBT/unclassified/v1/v2/removal/save-failure/cache/delete: OK");
    }
}
