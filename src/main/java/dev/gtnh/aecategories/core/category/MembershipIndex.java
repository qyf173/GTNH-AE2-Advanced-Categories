package dev.gtnh.aecategories.core.category;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Lazily indexes manual contributions, separately from a node's own manual keys. */
final class MembershipIndex<K extends CategoryKey> {
    private final Map<String, ? extends GenericCategory<K>> categories;
    private final Map<String, Set<K>> descendants = new HashMap<>();
    private final Set<K> classified = new HashSet<>();
    private boolean valid;
    private long revision;

    MembershipIndex(Map<String, ? extends GenericCategory<K>> categories) {
        this.categories = categories;
    }

    long revision() { return revision; }

    void invalidate() {
        if (valid) {
            valid = false;
            descendants.clear();
            classified.clear();
        }
    }

    void touch() {
        invalidate();
        revision++;
    }

    boolean classified(K key) {
        ensureIndexed();
        return classified.contains(key);
    }

    boolean fromDescendants(String id, K key) {
        ensureIndexed();
        Set<K> keys = descendants.get(id);
        return keys != null && keys.contains(key);
    }

    private void ensureIndexed() {
        if (valid) return;
        for (GenericCategory<K> owner : categories.values()) {
            if (owner.isSystem()) continue;
            for (K key : owner.getManualItems()) {
                if (owner.isExcluded(key)) continue;
                // An ancestor's exclusion never changes the owner's own view.
                classified.add(key);
                GenericCategory<K> parent = categories.get(owner.getParentId());
                while (parent != null && !parent.isExcluded(key)) {
                    Set<K> keys = descendants.computeIfAbsent(parent.getId(), ignored -> new HashSet<>());
                    // Another branch has already propagated this key from here up.
                    if (!keys.add(key)) break;
                    parent = categories.get(parent.getParentId());
                }
            }
        }
        valid = true;
    }
}
