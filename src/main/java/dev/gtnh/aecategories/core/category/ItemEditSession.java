package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One-save item membership edits with undo/redo. */
public final class ItemEditSession {

    private final CategoryStore store;
    private final CategorySaveHandler saveHandler;
    private final EditHistory<CategoryStore.Snapshot> history;

    public ItemEditSession(CategoryStore store, CategorySaveHandler saveHandler) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        this.store = store;
        this.saveHandler = saveHandler;
        this.history = new EditHistory<CategoryStore.Snapshot>(new EditHistory.Snapshotter<CategoryStore.Snapshot>() {
            @Override public CategoryStore.Snapshot capture() { return ItemEditSession.this.store.snapshot(); }
            @Override public void restore(CategoryStore.Snapshot snapshot) {
                ItemEditSession.this.store.restore(snapshot);
            }
            @Override public boolean save() { return ItemEditSession.this.save(); }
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

    public CategoryStore.Snapshot capture() { return store.snapshot(); }
    public void restore(CategoryStore.Snapshot snapshot) { store.restore(snapshot); }
    public void recordEdit(CategoryStore.Snapshot before) { history.record(before, store.snapshot()); }

    public BatchEditResult addToCategories(Collection<ItemKey> keys, Collection<String> categoryIds) {
        return transaction(unique(keys), categoryIds, true, null);
    }

    public BatchEditResult removeFromCategories(Collection<ItemKey> keys, Collection<String> categoryIds) {
        return transaction(unique(keys), categoryIds, false, null);
    }

    public BatchEditResult removeFromAllCategories(Collection<ItemKey> keys) {
        List<String> targets = new ArrayList<String>();
        for (Category category : store.getNormalCategories()) targets.add(category.getId());
        return removeFromCategories(keys, targets);
    }

    public BatchEditResult moveFromCategory(String sourceId, Collection<ItemKey> keys, Collection<String> targetIds) {
        List<String> targets = new ArrayList<String>();
        if (targetIds != null) targets.addAll(targetIds);
        targets.remove(sourceId);
        return transaction(unique(keys), targets, true, sourceId);
    }

    private BatchEditResult transaction(List<ItemKey> keys, Collection<String> rawTargets, boolean add, String sourceId) {
        Set<String> targetSet = new LinkedHashSet<String>();
        if (rawTargets != null) for (String id : rawTargets) if (id != null) targetSet.add(id);
        CategoryStore.Snapshot before = store.snapshot();
        Map<String, Set<ItemKey>> inherited = new LinkedHashMap<String, Set<ItemKey>>();
        if (!add || sourceId != null) {
            Set<String> checkIds = new LinkedHashSet<String>(targetSet);
            if (sourceId != null) checkIds.add(sourceId);
            for (String checkId : checkIds) {
                Category check = store.get(checkId);
                if (check == null || check.isSystem()) continue;
                Set<ItemKey> keysForCategory = new LinkedHashSet<ItemKey>();
                for (ItemKey key : keys) {
                    if (store.containsInDescendants(check, key, null)) keysForCategory.add(key);
                }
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
            Category target = store.get(targetId);
            if (target == null || target.isSystem()) {
                failed++;
                continue;
            }
            int changes = 0;
            if (add) {
                for (ItemKey key : keys) {
                    if (target.getManualItems().contains(key) && !target.isExcluded(key)) {
                        skipped++;
                        continue;
                    }
                    target.addManualItem(key);
                    target.removeExcludedItem(key);
                    changes++;
                }
            } else {
                Set<ItemKey> descendants = inherited.get(targetId);
                for (ItemKey key : keys) {
                    if (removeMembership(targetId, target, key,
                            descendants != null && descendants.contains(key))) changes++;
                    else skipped++;
                }
            }
            if (changes > 0) byCategory.put(targetId, changes);
            changed += changes;
        }
        if (sourceId != null) {
            Category source = store.get(sourceId);
            if (source == null || source.isSystem()) failed++;
            else {
                int changes = 0;
                Set<ItemKey> descendants = inherited.get(sourceId);
                for (ItemKey key : keys) {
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

    private boolean removeMembership(String categoryId, Category category, ItemKey key, boolean descendant) {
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

    private static List<ItemKey> unique(Collection<ItemKey> keys) {
        List<ItemKey> result = new ArrayList<ItemKey>();
        if (keys == null) return result;
        Set<ItemKey> seen = new LinkedHashSet<ItemKey>();
        for (ItemKey key : keys) if (key != null && seen.add(key)) result.add(key);
        return result;
    }
}
