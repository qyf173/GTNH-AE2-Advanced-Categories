package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Domain-neutral category tree with inherited exclusions and multi-membership. */
public class GenericCategoryStore<K extends CategoryKey> {

    private final Map<String, GenericCategory<K>> categories = new LinkedHashMap<>();
    private final MembershipIndex<K> index = new MembershipIndex<>(categories);
    private long countRevision = -1;
    private final Map<String, Integer> countCache = new LinkedHashMap<String, Integer>();

    public GenericCategory<K> addCategory(String id, String name, String parentId, int order) {
        if (CategoryStore.SYSTEM_ALL.equals(id) || CategoryStore.SYSTEM_UNCATEGORIZED.equals(id)) {
            throw new IllegalArgumentException("reserved category id: " + id);
        }
        if (categories.containsKey(id)) throw new IllegalArgumentException("duplicate category id: " + id);
        if (parentId != null && !categories.containsKey(parentId)) {
            throw new IllegalArgumentException("parent category not found: " + parentId);
        }
        GenericCategory<K> category = new GenericCategory<>(id, name, parentId, order, false);
        category.attach(index);
        categories.put(id, category);
        touch();
        return category;
    }

    public long getRevision() { return index.revision(); }
    public void touch() { index.touch(); }

    public GenericCategory<K> get(String id) { return categories.get(id); }

    public void moveCategory(String id, String newParentId) {
        GenericCategory<K> category = categories.get(id);
        if (category == null) throw new IllegalArgumentException("category not found: " + id);
        if (newParentId != null) {
            if (newParentId.equals(id) || categories.get(newParentId) == null) {
                throw new IllegalArgumentException("invalid parent category: " + newParentId);
            }
            String cursor = newParentId;
            Set<String> visited = new LinkedHashSet<String>();
            while (cursor != null && visited.add(cursor)) {
                if (cursor.equals(id)) {
                    throw new IllegalArgumentException("category cycle would be created");
                }
                GenericCategory<K> parent = categories.get(cursor);
                cursor = parent == null ? null : parent.getParentId();
            }
        }
        category.setParentIdInternal(newParentId);
        touch();
    }

    public void renameCategory(String id, String name) {
        GenericCategory<K> category = categories.get(id);
        if (category == null) throw new IllegalArgumentException("category not found: " + id);
        category.setName(name);
    }

    public void setOrder(String id, int order) {
        GenericCategory<K> category = categories.get(id);
        if (category == null) throw new IllegalArgumentException("category not found: " + id);
        category.setOrder(order);
    }

    public List<GenericCategory<K>> getCategories() {
        return new ArrayList<GenericCategory<K>>(categories.values());
    }

    public List<GenericCategory<K>> getChildren(String parentId) {
        List<GenericCategory<K>> result = new ArrayList<GenericCategory<K>>();
        for (GenericCategory<K> category : categories.values()) {
            if (parentId == null ? category.getParentId() == null
                    : parentId.equals(category.getParentId())) {
                result.add(category);
            }
        }
        Collections.sort(result, (a, b) -> {
            int order = Integer.compare(a.getOrder(), b.getOrder());
            return order != 0 ? order : a.getId().compareTo(b.getId());
        });
        return result;
    }

    /** Average constant-time lookups after lazy indexing. System views are virtual. */
    public boolean accepts(String id, K key) {
        if (key == null) return false;
        if (CategoryStore.SYSTEM_ALL.equals(id)) return true;
        if (CategoryStore.SYSTEM_UNCATEGORIZED.equals(id)) return !index.classified(key);
        GenericCategory<K> category = categories.get(id);
        return category != null && !category.isExcluded(key)
                && (category.getManualItems().contains(key) || index.fromDescendants(id, key));
    }

    public boolean containsInDescendants(String categoryId, K key) {
        return categoryId != null && key != null && index.fromDescendants(categoryId, key);
    }

    public List<CategoryView<K>> effectiveItems(String categoryId, List<CategoryView<K>> universe) {
        if (universe == null) return Collections.emptyList();
        List<CategoryView<K>> result = new ArrayList<>();
        Set<K> seen = new LinkedHashSet<>();
        for (CategoryView<K> view : universe) {
            if (view != null && accepts(categoryId, view.getKey()) && seen.add(view.getKey())) {
                result.add(view);
            }
        }
        return result;
    }

    public boolean acceptsSelection(java.util.Collection<String> ids, boolean intersection, K key) {
        if (key == null) return false;
        if (ids == null || ids.isEmpty() || ids.contains(CategoryStore.SYSTEM_ALL)) return true;
        if (intersection) {
            for (String id : ids) if (id != null && !accepts(id, key)) return false;
            return true;
        }
        for (String id : ids) if (id != null && accepts(id, key)) return true;
        return false;
    }

    public List<CategoryView<K>> effectiveItems(java.util.Collection<String> ids, boolean intersection,
            List<CategoryView<K>> universe) {
        if (universe == null) return Collections.emptyList();
        List<CategoryView<K>> result = new ArrayList<>();
        Set<K> seen = new LinkedHashSet<>();
        for (CategoryView<K> view : universe) {
            if (view != null && acceptsSelection(ids, intersection, view.getKey()) && seen.add(view.getKey())) {
                result.add(view);
            }
        }
        return result;
    }

    public List<CategoryView<K>> unclassified(List<CategoryView<K>> universe) {
        return effectiveItems(CategoryStore.SYSTEM_UNCATEGORIZED, universe);
    }

    /** Registered manual-key counts by identity, cached until the tree changes. */
    public int effectiveManualCount(String id) {
        if (countRevision != getRevision()) {
            countCache.clear();
            Map<String, Set<K>> sets = new LinkedHashMap<String, Set<K>>();
            for (GenericCategory<K> category : categories.values()) collectCounts(category, sets);
            for (Map.Entry<String, Set<K>> entry : sets.entrySet()) countCache.put(entry.getKey(), entry.getValue().size());
            Set<K> all = new LinkedHashSet<K>();
            for (Set<K> value : sets.values()) all.addAll(value);
            countCache.put(CategoryStore.SYSTEM_ALL, all.size());
            Set<K> classified = new LinkedHashSet<K>();
            for (GenericCategory<K> category : categories.values()) classified.addAll(category.getManualItems());
            int unclassified = 0;
            for (K key : all) if (!classified.contains(key)) unclassified++;
            countCache.put(CategoryStore.SYSTEM_UNCATEGORIZED, unclassified);
            countRevision = getRevision();
        }
        Integer value = countCache.get(id);
        return value == null ? 0 : value;
    }

    private Set<K> collectCounts(GenericCategory<K> category, Map<String, Set<K>> cache) {
        Set<K> own = cache.get(category.getId());
        if (own != null) return own;
        Set<K> result = new LinkedHashSet<K>(category.getManualItems());
        for (GenericCategory<K> child : getChildren(category.getId())) result.addAll(collectCounts(child, cache));
        result.removeAll(category.getExcludedItems());
        cache.put(category.getId(), result);
        return result;
    }

    public static final class RemovalSnapshot<K extends CategoryKey> {
        public final GenericCategory<K> category;
        public final Set<K> manualItems;
        public final Set<K> excludedItems;
        public RemovalSnapshot(GenericCategory<K> category) {
            this.category = category;
            this.manualItems = new LinkedHashSet<K>(category.getManualItems());
            this.excludedItems = new LinkedHashSet<K>(category.getExcludedItems());
        }
    }

    public RemovalSnapshot<K> removeCategory(String id) {
        GenericCategory<K> category = categories.get(id);
        if (category == null) return null;
        RemovalSnapshot<K> snapshot = new RemovalSnapshot<K>(category);
        String parentId = category.getParentId();
        if (parentId != null && categories.get(parentId) == null) parentId = null;
        for (GenericCategory<K> child : categories.values()) {
            if (id.equals(child.getParentId())) child.setParentIdInternal(parentId);
        }
        category.attach(null);
        category.clearContentsForRemoval();
        categories.remove(id);
        touch();
        return snapshot;
    }

    public void clear() {
        if (categories.isEmpty()) return;
        for (GenericCategory<K> category : categories.values()) category.attach(null);
        categories.clear();
        touch();
    }

    /** In-memory history snapshot. Keys are immutable values and are referenced, not cloned. */
    public Snapshot<K> snapshot() {
        Snapshot<K> out = new Snapshot<K>();
        for (GenericCategory<K> category : categories.values()) {
            Node<K> node = new Node<K>();
            node.id = category.getId();
            node.name = category.getName();
            node.parentId = category.getParentId();
            node.order = category.getOrder();
            node.favorite = category.isFavorite();
            node.favoriteOrder = category.getFavoriteOrder();
            node.icon = category.getIcon();
            node.manual = new LinkedHashSet<K>(category.getManualItems());
            node.excluded = new LinkedHashSet<K>(category.getExcludedItems());
            out.nodes.put(node.id, node);
        }
        return out;
    }

    public void restore(Snapshot<K> snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot must not be null");
        clear();
        for (Node<K> node : snapshot.nodes.values()) {
            GenericCategory<K> category = addCategory(node.id, node.name, null, node.order);
            category.setFavorite(node.favorite);
            category.setFavoriteOrder(node.favoriteOrder);
            category.setIcon(node.icon);
            for (K key : node.manual) category.addManualItem(key);
            for (K key : node.excluded) category.addExcludedItem(key);
        }
        for (Node<K> node : snapshot.nodes.values()) {
            GenericCategory<K> category = categories.get(node.id);
            if (category == null) continue;
            category.setParentIdInternal(node.parentId);
            if (node.parentId != null && !categories.containsKey(node.parentId)) {
                category.setParentIdInternal(null);
            }
        }
        touch();
    }

    public static final class Snapshot<K extends CategoryKey> {
        final Map<String, Node<K>> nodes = new LinkedHashMap<String, Node<K>>();
    }

    static final class Node<K extends CategoryKey> {
        String id;
        String name;
        String parentId;
        int order;
        boolean favorite;
        int favoriteOrder;
        CategoryIcon icon;
        Set<K> manual = new LinkedHashSet<K>();
        Set<K> excluded = new LinkedHashSet<K>();
    }
}
