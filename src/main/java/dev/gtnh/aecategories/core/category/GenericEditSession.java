package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One-save membership edits and in-memory undo/redo for a generic domain.
 */
public final class GenericEditSession<K extends CategoryKey> {

    private final GenericCategoryStore<K> store;
    private final CategorySaveHandler saveHandler;
    private final EditHistory<GenericCategoryStore.Snapshot<K>> history;

    public GenericEditSession(GenericCategoryStore<K> store, CategorySaveHandler saveHandler) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        this.store = store;
        this.saveHandler = saveHandler;
        this.history = new EditHistory<GenericCategoryStore.Snapshot<K>>(
                new EditHistory.Snapshotter<GenericCategoryStore.Snapshot<K>>() {
                    @Override public GenericCategoryStore.Snapshot<K> capture() {
                        return GenericEditSession.this.store.snapshot();
                    }
                    @Override public void restore(GenericCategoryStore.Snapshot<K> snapshot) {
                        GenericEditSession.this.store.restore(snapshot);
                    }
                    @Override public boolean save() {
                        return GenericEditSession.this.save();
                    }
                });
    }

    private boolean save() {
        if (saveHandler == null) return false;
        try { return saveHandler.save(); } catch (Throwable ignored) { return false; }
    }

    public boolean canUndo() { return history.canUndo(); }
    public boolean canRedo() { return history.canRedo(); }
    public int undoCount() { return history.undoCount(); }
    public int redoCount() { return history.redoCount(); }
    public boolean undo() { return history.undo(); }
    public boolean redo() { return history.redo(); }
    public void clearHistory() { history.clear(); }

    public GenericCategoryStore.Snapshot<K> capture() { return store.snapshot(); }
    public void restore(GenericCategoryStore.Snapshot<K> snapshot) { store.restore(snapshot); }
    public void recordEdit(GenericCategoryStore.Snapshot<K> before) { history.record(before, store.snapshot()); }

    public BatchEditResult addToCategories(Collection<K> keys, Collection<String> categoryIds) {
        List<K> unique = unique(keys);
        BatchEditResult result = transaction(unique, categoryIds, true, null);
        return result;
    }

    public BatchEditResult removeFromCategories(Collection<K> keys, Collection<String> categoryIds) {
        return transaction(unique(keys), categoryIds, false, null);
    }

    public BatchEditResult removeFromAllCategories(Collection<K> keys) {
        List<String> targets = new ArrayList<String>();
        for (GenericCategory<K> category : store.getCategories()) targets.add(category.getId());
        return removeFromCategories(keys, targets);
    }

    /** Adds to every target and removes from source as one transaction. */
    public BatchEditResult moveFromCategory(String sourceId, Collection<K> keys, Collection<String> targetIds) {
        List<K> unique = unique(keys);
        List<String> targets = new ArrayList<String>();
        if (targetIds != null) targets.addAll(targetIds);
        targets.remove(sourceId);
        return transaction(unique, targets, true, sourceId);
    }

    private BatchEditResult transaction(List<K> keys, Collection<String> rawTargets, boolean add, String sourceId) {
        Set<String> targetSet = new LinkedHashSet<String>();
        if (rawTargets != null) for (String id : rawTargets) if (id != null) targetSet.add(id);
        GenericCategoryStore.Snapshot<K> before = store.snapshot();
        Map<String, Set<K>> inherited = new LinkedHashMap<String, Set<K>>();
        if (!add || sourceId != null) {
            Set<String> checkIds = new LinkedHashSet<String>(targetSet);
            if (sourceId != null) checkIds.add(sourceId);
            for (String checkId : checkIds) {
                GenericCategory<K> check = store.get(checkId);
                if (check == null) continue;
                Set<K> keysForCategory = new LinkedHashSet<K>();
                for (K key : keys) if (store.containsInDescendants(checkId, key)) keysForCategory.add(key);
                inherited.put(checkId, keysForCategory);
            }
        }
        int changed = 0;
        int skipped = 0;
        int failed = 0;
        Map<String, Integer> byCategory = new LinkedHashMap<String, Integer>();
        if (keys.isEmpty() || targetSet.isEmpty()) {
            return new BatchEditResult(false, false, "no selected resources or target categories", keys.size(), 0,
                    0, 0, byCategory);
        }
        for (String targetId : targetSet) {
            GenericCategory<K> target = store.get(targetId);
            if (target == null) {
                failed++;
                continue;
            }
            int changes = 0;
            if (add) {
                for (K key : keys) {
                    if (target.getManualItems().contains(key) && !target.isExcluded(key)) {
                        skipped++;
                        continue;
                    }
                    target.addManualItem(key);
                    target.removeExcludedItem(key);
                    changes++;
                }
            } else {
                Set<K> descendants = inherited.get(targetId);
                for (K key : keys) {
                    if (removeMembership(targetId, target, key,
                            descendants != null && descendants.contains(key))) changes++;
                    else skipped++;
                }
            }
            if (changes > 0) byCategory.put(targetId, changes);
            changed += changes;
        }
        if (sourceId != null) {
            GenericCategory<K> source = store.get(sourceId);
            if (source == null) failed++;
            else {
                int changes = 0;
                Set<K> descendants = inherited.get(sourceId);
                for (K key : keys) {
                    if (removeMembership(sourceId, source, key,
                            descendants != null && descendants.contains(key))) changes++;
                    else skipped++;
                }
                if (changes > 0) byCategory.put(sourceId, changes);
                changed += changes;
            }
        }
        if (changed == 0) {
            store.restore(before);
            return new BatchEditResult(false, false, "no changes", keys.size(), 0, skipped, failed, byCategory);
        }
        if (!save()) {
            store.restore(before);
            return new BatchEditResult(false, true, "save failed and rolled back", keys.size(), 0, skipped, failed,
                    byCategory);
        }
        store.touch();
        history.record(before, store.snapshot());
        return new BatchEditResult(true, false, "saved " + changed + " relation changes", keys.size(), changed,
                skipped, failed, byCategory);
    }

    private boolean removeMembership(String categoryId, GenericCategory<K> category, K key, boolean descendant) {
        if (category == null || key == null) return false;
        boolean manual = category.getManualItems().contains(key);
        boolean excluded = category.isExcluded(key);
        if (!manual && !descendant) return false;
        if (excluded && !manual) return false;
        boolean changed = false;
        if (manual) changed |= category.removeManualItem(key);
        if (descendant && !excluded) {
            category.addExcludedItem(key);
            changed = true;
        }
        return changed;
    }

    private static <K extends CategoryKey> List<K> unique(Collection<K> keys) {
        List<K> result = new ArrayList<K>();
        if (keys == null) return result;
        Set<K> seen = new LinkedHashSet<K>();
        for (K key : keys) if (key != null && seen.add(key)) result.add(key);
        return result;
    }
}
