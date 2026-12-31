package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Save-before-commit membership edits for a single domain. */
public final class GenericMembershipService<K extends CategoryKey> {

    private final GenericCategoryStore<K> store;
    private final CategorySaveHandler saveHandler;

    public GenericMembershipService(GenericCategoryStore<K> store, CategorySaveHandler saveHandler) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        this.store = store;
        this.saveHandler = saveHandler;
    }

    /** Adds keys and clears an existing local exclusion for each added key. */
    public GenericMembershipResult<K> addManualItems(String categoryId, Collection<K> keys) {
        GenericCategory<K> category = store.get(categoryId);
        if (keys == null || keys.isEmpty()) {
            return new GenericMembershipResult<>(false, "no matching items", 0, 0, 0, 0, null, null, null);
        }
        int requested = keys.size();
        Set<K> unique = new LinkedHashSet<>();
        List<String> skipped = new ArrayList<>();
        List<K> candidates = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (K key : keys) {
            if (key == null) skipped.add("null key");
            else if (category == null) skipped.add("category not found: " + key.canonical());
            else if (!unique.add(key)) skipped.add("duplicate " + key.canonical());
            else if (category.getManualItems().contains(key) && !category.isExcluded(key)) {
                skipped.add("already present " + key.canonical());
            } else {
                candidates.add(key);
                labels.add(key.canonical());
            }
        }
        if (candidates.isEmpty()) {
            return new GenericMembershipResult<>(false, message(requested, 0, skipped, 0),
                    requested, 0, skipped.size(), 0, null, skipped, null);
        }
        MembershipTransaction<K> edit = new MembershipTransaction<>(category);
        for (K key : candidates) edit.addManual(key);
        if (!edit.save(saveHandler)) {
            return new GenericMembershipResult<>(false, message(requested, 0, skipped, labels.size())
                    + "; save failed and rolled back: " + edit.getSaveError(),
                    requested, 0, skipped.size(), labels.size(), null, skipped, labels);
        }
        return new GenericMembershipResult<>(true, message(requested, labels.size(), skipped, 0),
                requested, labels.size(), skipped.size(), 0, labels, skipped, null);
    }

    /** Removes a direct manual key only; descendants are not touched. */
    public GenericMembershipResult<K> removeManualItem(String categoryId, K key) {
        return remove(categoryId, key, true);
    }

    /** Remove local membership and block only currently visible descendant contributions. */
    public GenericMembershipResult<K> removeItemFromCategory(String categoryId, K key) {
        return remove(categoryId, key, false);
    }

    private GenericMembershipResult<K> remove(String id, K key, boolean manualOnly) {
        GenericCategory<K> category = store.get(id);
        if (category == null) return skip("category not found", key);
        if (key == null) return skip("key is null", null);
        if (!manualOnly && category.isExcluded(key)) return skip("already excluded", key);
        boolean descendant = !manualOnly && store.containsInDescendants(id, key);
        if (!category.getManualItems().contains(key) && !descendant) {
            return skip(manualOnly ? "not manual" : "not in category", key);
        }
        MembershipTransaction<K> edit = new MembershipTransaction<>(category);
        edit.removeManual(key);
        if (descendant) edit.setExcluded(key, true);
        if (!edit.save(saveHandler)) {
            return new GenericMembershipResult<>(false, "save failed and rolled back: " + edit.getSaveError(),
                    1, 0, 0, 1, null, null, Collections.singletonList(key.canonical()));
        }
        return new GenericMembershipResult<>(true, descendant ? "removed and excluded" : "manual item removed",
                1, 0, 0, 0, null, null, null);
    }

    private GenericMembershipResult<K> skip(String reason, K key) {
        String label = key == null ? reason : reason + ": " + key.canonical();
        return new GenericMembershipResult<>(false, reason, 1, 0, 1, 0,
                null, Collections.singletonList(label), null);
    }

    private static String message(int requested, int added, List<String> skipped, int failed) {
        StringBuilder text = new StringBuilder("requested ").append(requested)
                .append(", added ").append(added).append(", skipped ").append(skipped.size())
                .append(", failed ").append(failed);
        if (!skipped.isEmpty()) {
            text.append("; skipped: ");
            for (int i = 0; i < Math.min(3, skipped.size()); i++) {
                if (i > 0) text.append(", ");
                text.append(skipped.get(i));
            }
        }
        return text.toString();
    }
}
