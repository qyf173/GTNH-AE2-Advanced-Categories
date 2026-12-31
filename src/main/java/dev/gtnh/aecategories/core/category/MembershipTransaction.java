package dev.gtnh.aecategories.core.category;

import java.util.LinkedHashSet;
import java.util.Set;

/** Staging is visible to serialization but only a successful save advances the revision. */
final class MembershipTransaction<K extends CategoryKey> {
    private final GenericCategory<K> category;
    private final Set<K> manualBefore;
    private final Set<K> excludedBefore;
    private boolean changed;
    private boolean closed;
    private String saveError = "";

    MembershipTransaction(GenericCategory<K> category) {
        if (category == null) throw new IllegalArgumentException("category must not be null");
        this.category = category;
        manualBefore = new LinkedHashSet<>(category.getManualItems());
        excludedBefore = new LinkedHashSet<>(category.getExcludedItems());
    }

    private void checkOpen() {
        if (closed) throw new IllegalStateException("membership transaction already closed");
    }

    void addManual(K key) {
        checkOpen();
        changed |= category.setManual(key, true, true);
        changed |= category.setExcluded(key, false, true);
    }

    void removeManual(K key) {
        checkOpen();
        changed |= category.setManual(key, false, true);
    }

    void setExcluded(K key, boolean present) {
        checkOpen();
        changed |= category.setExcluded(key, present, true);
    }

    boolean isChanged() { return changed; }
    String getSaveError() { return saveError; }

    boolean save(CategorySaveHandler handler) {
        checkOpen();
        closed = true;
        boolean saved = false;
        try {
            if (handler == null) {
                saveError = "save handler is null";
            } else {
                saved = handler.save();
                if (!saved) saveError = "save handler rejected the category document";
            }
        } catch (Throwable error) {
            saveError = error.getClass().getSimpleName() + ": " + error.getMessage();
        } finally {
            if (!saved) restore();
            else if (changed) category.changed();
        }
        return saved;
    }

    void rollback() {
        if (closed) return;
        closed = true;
        restore();
    }

    private void restore() {
        category.replaceMembership(manualBefore, excludedBefore);
        changed = false;
    }
}
