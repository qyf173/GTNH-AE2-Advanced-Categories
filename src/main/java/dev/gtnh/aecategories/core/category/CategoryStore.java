package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.text.Text;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Category tree and multi-membership resolver.
 *
 * <p>This class never mutates AE2 inventories. It only evaluates ItemView
 * snapshots provided by the caller.</p>
 */
public final class CategoryStore {

    public static final String SYSTEM_ALL = "system:all";
    public static final String SYSTEM_UNCATEGORIZED = "system:uncategorized";

    private final Map<String, Category> categories = new LinkedHashMap<String, Category>();
    private final MembershipIndex<ItemKey> index = new MembershipIndex<>(categories);
    private final Map<String, List<Category>> ruleOwners = new LinkedHashMap<>();
    private long ruleRevision = -1;
    private long countRevision = -1;
    private final Map<String, Integer> countCache = new LinkedHashMap<String, Integer>();

    public CategoryStore() {
        categories.put(SYSTEM_ALL, new Category(SYSTEM_ALL, Text.tr("全部物品"), null, Integer.MIN_VALUE, true));
        categories.put(SYSTEM_UNCATEGORIZED,
                new Category(SYSTEM_UNCATEGORIZED, Text.tr("未分类"), null, Integer.MAX_VALUE, true));
    }

    /** Monotonic marker for callers that need explicit cache invalidation. */
    public long getRevision() {
        return index.revision();
    }

    /** Marks an externally applied membership change. */
    public void touch() {
        index.touch();
    }

    public Category get(String id) {
        return categories.get(id);
    }

    public List<Category> getCategories() {
        return Collections.unmodifiableList(new ArrayList<Category>(categories.values()));
    }

    public List<Category> getNormalCategories() {
        List<Category> result = new ArrayList<Category>();
        for (Category category : categories.values()) {
            if (!category.isSystem()) {
                result.add(category);
            }
        }
        return result;
    }

    public Category addCategory(String id, String name, String parentId, int order) {
        if (categories.containsKey(id)) {
            throw new IllegalArgumentException("duplicate category id: " + id);
        }
        if (parentId != null) {
            Category parent = categories.get(parentId);
            if (parent == null || parent.isSystem()) {
                throw new IllegalArgumentException("invalid parent category: " + parentId);
            }
        }
        Category category = new Category(id, name, parentId, order, false);
        category.attach(index);
        categories.put(id, category);
        index.touch();
        return category;
    }

    public void moveCategory(String id, String newParentId) {
        Category category = requireNormal(id);
        if (newParentId != null) {
            Category parent = requireNormal(newParentId);
            if (parent.getId().equals(id) || isDescendant(id, newParentId)) {
                throw new IllegalArgumentException("category cycle would be created");
            }
        }
        category.setParentIdInternal(newParentId);
        index.touch();
    }

    public void setOrder(String id, int order) {
        requireNormal(id).setOrder(order);
    }

    /**
     * Removes a category without merging its contents into any other category.
     * Children are re-parented to the removed category's parent. The removed
     * manual items and rule are returned as a snapshot so callers can archive
     * or explicitly discard them; no sibling/parent membership changes.
     */
    public RemovalResult removeCategory(String id) {
        Category category = categories.get(id);
        if (category == null) {
            return RemovalResult.notFound(id);
        }
        if (category.isSystem()) {
            return RemovalResult.system(id);
        }

        List<Category> children = getChildren(id);
        Category parent = category.getParentId() == null ? null : categories.get(category.getParentId());
        String previousParentId = category.getParentId();
        String removedName = category.getName();
        Set<ItemKey> removedManual = new LinkedHashSet<ItemKey>(category.getManualItems());
        Set<ItemKey> removedExcluded = new LinkedHashSet<ItemKey>(category.getExcludedItems());
        RuleNode removedRule = category.getRule();
        for (Category child : children) {
            child.setParentIdInternal(parent == null || parent.isSystem() ? null : parent.getId());
        }
        category.attach(null);
        category.clearContentsForRemoval();
        categories.remove(id);
        index.touch();
        return new RemovalResult(true, id, removedName, previousParentId,
                children.size(), removedManual, removedExcluded, removedRule);
    }

    /** One resolver for the live filter, list queries and membership edits. */
    public boolean accepts(String id, ItemView item) {
        if (item == null) return false;
        if (SYSTEM_ALL.equals(id)) return true;
        ItemKey key = item.getKey();
        if (SYSTEM_UNCATEGORIZED.equals(id)) {
            if (index.classified(key)) return false;
            for (Category owner : rules(SYSTEM_UNCATEGORIZED)) {
                if (!owner.isExcluded(key) && owner.getRule().matches(item)) return false;
            }
            return true;
        }
        Category category = get(id);
        return category != null && !category.isExcluded(key)
                && (category.matchesDirect(item) || containsInDescendants(category, key, item));
    }

    public boolean containsInDescendants(Category category, ItemKey key, ItemView item) {
        if (category.isExcluded(key)) return false;
        if (index.fromDescendants(category.getId(), key)) return true;
        if (item == null) return false;
        for (Category owner : rules(category.getId())) {
            Category cursor = owner;
            while (cursor != null && cursor != category && !cursor.isExcluded(key)) {
                cursor = get(cursor.getParentId());
            }
            if (cursor == category && owner.getRule().matches(item)) return true;
        }
        return false;
    }

    /** Only dynamic rules need view-based evaluation; skip unrelated branches. */
    private List<Category> rules(String id) {
        if (ruleRevision != getRevision()) {
            ruleOwners.clear();
            List<Category> all = new ArrayList<>();
            ruleOwners.put(SYSTEM_UNCATEGORIZED, all);
            for (Category owner : categories.values()) {
                if (owner.isSystem() || owner.getRule() == null) continue;
                all.add(owner);
                for (Category parent = get(owner.getParentId()); parent != null; parent = get(parent.getParentId())) {
                    ruleOwners.computeIfAbsent(parent.getId(), ignored -> new ArrayList<>()).add(owner);
                }
            }
            ruleRevision = getRevision();
        }
        return ruleOwners.getOrDefault(id, Collections.emptyList());
    }

    /** Category + all descendants, de-duplicated in caller universe order. */
    public List<ItemView> effectiveItems(String categoryId, List<ItemView> universe) {
        if (universe == null) return Collections.emptyList();
        Set<ItemKey> seen = new LinkedHashSet<>();
        List<ItemView> result = new ArrayList<>();
        for (ItemView item : universe) {
            if (accepts(categoryId, item) && seen.add(item.getKey())) result.add(item);
        }
        return result;
    }

    /** Union (any) or intersection (all) membership, always preserving parent/exclusion semantics. */
    public boolean acceptsSelection(java.util.Collection<String> ids, boolean intersection, ItemView item) {
        if (item == null) return false;
        if (ids == null || ids.isEmpty() || ids.contains(SYSTEM_ALL)) return true;
        if (intersection) {
            for (String id : ids) if (id != null && !accepts(id, item)) return false;
            return true;
        }
        for (String id : ids) if (id != null && accepts(id, item)) return true;
        return false;
    }

    public List<ItemView> effectiveItems(java.util.Collection<String> ids, boolean intersection,
            List<ItemView> universe) {
        if (universe == null) return Collections.emptyList();
        Set<ItemKey> seen = new LinkedHashSet<>();
        List<ItemView> result = new ArrayList<>();
        for (ItemView item : universe) {
            if (acceptsSelection(ids, intersection, item) && seen.add(item.getKey())) result.add(item);
        }
        return result;
    }

    public List<ItemView> unclassified(List<ItemView> universe) {
        return effectiveItems(SYSTEM_UNCATEGORIZED, universe);
    }

    /** Registered manual-key counts by identity, cached until the tree changes. */
    public int effectiveManualCount(String id) {
        if (countRevision != getRevision()) {
            countCache.clear();
            Map<String, Set<ItemKey>> sets = new LinkedHashMap<String, Set<ItemKey>>();
            for (Category category : getNormalCategories()) collectCounts(category, sets);
            for (Map.Entry<String, Set<ItemKey>> entry : sets.entrySet()) {
                countCache.put(entry.getKey(), entry.getValue().size());
            }
            Set<ItemKey> all = new LinkedHashSet<ItemKey>();
            for (Set<ItemKey> value : sets.values()) all.addAll(value);
            countCache.put(SYSTEM_ALL, all.size());
            Set<ItemKey> classified = new LinkedHashSet<ItemKey>();
            for (Category category : getNormalCategories()) classified.addAll(category.getManualItems());
            int unclassified = 0;
            for (ItemKey key : all) if (!classified.contains(key)) unclassified++;
            countCache.put(SYSTEM_UNCATEGORIZED, unclassified);
            countRevision = getRevision();
        }
        Integer value = countCache.get(id);
        return value == null ? 0 : value;
    }

    private Set<ItemKey> collectCounts(Category category, Map<String, Set<ItemKey>> cache) {
        Set<ItemKey> own = cache.get(category.getId());
        if (own != null) return own;
        Set<ItemKey> result = new LinkedHashSet<ItemKey>(category.getManualItems());
        for (Category child : getChildren(category.getId())) result.addAll(collectCounts(child, cache));
        result.removeAll(category.getExcludedItems());
        cache.put(category.getId(), result);
        return result;
    }

    public List<Category> getChildren(String parentId) {
        List<Category> result = new ArrayList<Category>();
        for (Category category : categories.values()) {
            if (!category.isSystem() && equalsNullable(category.getParentId(), parentId)) {
                result.add(category);
            }
        }
        Collections.sort(result, new Comparator<Category>() {
            @Override
            public int compare(Category a, Category b) {
                int byOrder = Integer.compare(a.getOrder(), b.getOrder());
                return byOrder != 0 ? byOrder : a.getId().compareTo(b.getId());
            }
        });
        return result;
    }

    public boolean hasCategory(String id) {
        return categories.containsKey(id);
    }

    private boolean isDescendant(String ancestorId, String candidateId) {
        Category current = categories.get(candidateId);
        while (current != null && current.getParentId() != null) {
            if (current.getParentId().equals(ancestorId)) {
                return true;
            }
            current = categories.get(current.getParentId());
        }
        return false;
    }

    private Category requireNormal(String id) {
        Category category = categories.get(id);
        if (category == null || category.isSystem()) {
            throw new IllegalArgumentException("unknown normal category: " + id);
        }
        return category;
    }

    private static boolean equalsNullable(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    /** In-memory history snapshot of the item domain, including rules and favorites. */
    public Snapshot snapshot() {
        Snapshot out = new Snapshot();
        for (Category category : categories.values()) {
            if (category.isSystem()) continue;
            GenericCategoryStore.Node<ItemKey> node = new GenericCategoryStore.Node<ItemKey>();
            node.id = category.getId();
            node.name = category.getName();
            node.parentId = category.getParentId();
            node.order = category.getOrder();
            node.favorite = category.isFavorite();
            node.favoriteOrder = category.getFavoriteOrder();
            node.icon = category.getIcon();
            node.manual = new LinkedHashSet<ItemKey>(category.getManualItems());
            node.excluded = new LinkedHashSet<ItemKey>(category.getExcludedItems());
            out.nodes.put(node.id, node);
            if (category.getRule() != null) out.rules.put(node.id, category.getRule());
        }
        return out;
    }

    public void restore(Snapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot must not be null");
        for (Category category : new ArrayList<Category>(categories.values())) {
            if (category.isSystem()) continue;
            category.attach(null);
            category.clearContentsForRemoval();
            categories.remove(category.getId());
        }
        index.touch();
        for (GenericCategoryStore.Node<ItemKey> node : snapshot.nodes.values()) {
            Category category = addCategory(node.id, node.name, null, node.order);
            category.setRule(snapshot.rules.get(node.id));
            category.setFavorite(node.favorite);
            category.setFavoriteOrder(node.favoriteOrder);
            category.setIcon(node.icon);
            for (ItemKey key : node.manual) category.addManualItem(key);
            for (ItemKey key : node.excluded) category.addExcludedItem(key);
        }
        for (GenericCategoryStore.Node<ItemKey> node : snapshot.nodes.values()) {
            Category category = categories.get(node.id);
            if (category == null) continue;
            category.setParentIdInternal(node.parentId);
            if (node.parentId != null && !categories.containsKey(node.parentId)) {
                category.setParentIdInternal(null);
            }
        }
        index.touch();
    }

    public static final class Snapshot {
        final Map<String, GenericCategoryStore.Node<ItemKey>> nodes =
                new LinkedHashMap<String, GenericCategoryStore.Node<ItemKey>>();
        final Map<String, RuleNode> rules = new LinkedHashMap<String, RuleNode>();
    }

    public static final class RemovalResult {
        public final boolean removed;
        public final String id;
        public final String removedName;
        public final String previousParentId;
        public final int reparentedChildren;
        /** Snapshot of the removed category's manual items. Never merged elsewhere. */
        public final Set<ItemKey> removedManualItems;
        /** Snapshot of the removed category's explicitly excluded items. */
        public final Set<ItemKey> removedExcludedItems;
        /** Snapshot of the removed category's rule, or null. */
        public final RuleNode removedRule;
        public final String reason;

        private RemovalResult(boolean removed, String id, String removedName, String previousParentId,
                int reparentedChildren, Set<ItemKey> removedManualItems,
                Set<ItemKey> removedExcludedItems, RuleNode removedRule) {
            this(removed, id, removedName, previousParentId, reparentedChildren,
                    removedManualItems, removedExcludedItems, removedRule, null);
        }

        private RemovalResult(boolean removed, String id, String removedName, String previousParentId,
                int reparentedChildren, Set<ItemKey> removedManualItems,
                Set<ItemKey> removedExcludedItems, RuleNode removedRule, String reason) {
            this.removed = removed;
            this.id = id;
            this.removedName = removedName;
            this.previousParentId = previousParentId;
            this.reparentedChildren = reparentedChildren;
            this.removedManualItems = Collections.unmodifiableSet(
                    new LinkedHashSet<ItemKey>(removedManualItems));
            this.removedExcludedItems = Collections.unmodifiableSet(
                    new LinkedHashSet<ItemKey>(removedExcludedItems));
            this.removedRule = removedRule;
            this.reason = reason;
        }

        static RemovalResult notFound(String id) {
            return new RemovalResult(false, id, null, null, 0,
                    Collections.<ItemKey>emptySet(), Collections.<ItemKey>emptySet(),
                    null, "not_found");
        }

        static RemovalResult system(String id) {
            return new RemovalResult(false, id, null, null, 0,
                    Collections.<ItemKey>emptySet(), Collections.<ItemKey>emptySet(),
                    null, "system_category");
        }
    }
}
