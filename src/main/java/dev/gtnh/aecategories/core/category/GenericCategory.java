package dev.gtnh.aecategories.core.category;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Domain-neutral category node used by Item, Fluid and Essentia stores. */
public class GenericCategory<K extends CategoryKey> {

    private final String id;
    private final boolean system;
    private String name;
    private String parentId;
    private int order;
    private boolean favorite;
    private int favoriteOrder;
    private CategoryIcon icon;
    private final Set<K> manualItems = new LinkedHashSet<K>();
    private final Set<K> excludedItems = new LinkedHashSet<K>();
    private MembershipIndex<K> index;

    void attach(MembershipIndex<K> index) { this.index = index; }

    void changed() {
        if (index != null) index.touch();
    }

    private boolean membershipChanged(boolean modified, boolean staged) {
        if (modified && index != null) {
            if (staged) index.invalidate();
            else index.touch();
        }
        return modified;
    }

    public GenericCategory(String id, String name, String parentId, int order, boolean system) {
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("id must not be empty");
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("name must not be empty");
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.order = order;
        this.system = system;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String value) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("name must not be empty");
        if (!name.equals(value)) {
            name = value;
            changed();
        }
    }
    public String getParentId() { return parentId; }
    public int getOrder() { return order; }
    public void setOrder(int value) {
        if (order != value) {
            order = value;
            changed();
        }
    }
    public boolean isFavorite() { return favorite; }
    public int getFavoriteOrder() { return favoriteOrder; }
    public void setFavorite(boolean value) {
        if (favorite != value) {
            favorite = value;
            changed();
        }
    }
    public void setFavoriteOrder(int value) {
        if (favoriteOrder != value) {
            favoriteOrder = value;
            changed();
        }
    }
    public CategoryIcon getIcon() { return icon; }
    public void setIcon(CategoryIcon value) {
        if (value != null && value.equals(icon)) return;
        if (value == null && icon == null) return;
        icon = value;
        changed();
    }
    public boolean isSystem() { return system; }

    private final Set<K> manualView = Collections.unmodifiableSet(manualItems);
    private final Set<K> excludedView = Collections.unmodifiableSet(excludedItems);
    public Set<K> getManualItems() { return manualView; }
    public Set<K> getExcludedItems() { return excludedView; }

    public void addManualItem(K key) { setManual(key, true, false); }
    public boolean removeManualItem(K key) { return setManual(key, false, false); }
    public void addExcludedItem(K key) { setExcluded(key, true, false); }
    public boolean removeExcludedItem(K key) { return setExcluded(key, false, false); }

    boolean setManual(K key, boolean present, boolean staged) {
        if (present && key == null) throw new IllegalArgumentException("key must not be null");
        return membershipChanged(present ? manualItems.add(key) : manualItems.remove(key), staged);
    }

    boolean setExcluded(K key, boolean present, boolean staged) {
        if (present && key == null) throw new IllegalArgumentException("key must not be null");
        return membershipChanged(present ? excludedItems.add(key) : excludedItems.remove(key), staged);
    }
    public boolean isExcluded(K key) { return key != null && excludedItems.contains(key); }

    /** Direct membership only; descendants are handled by the store. */
    public boolean matchesDirect(CategoryView<K> view) {
        if (view == null || excludedItems.contains(view.getKey())) return false;
        return manualItems.contains(view.getKey());
    }

    void setParentIdInternal(String value) { parentId = value; }

    void replaceMembership(Set<K> manual, Set<K> excluded) {
        manualItems.clear();
        manualItems.addAll(manual);
        excludedItems.clear();
        excludedItems.addAll(excluded);
        if (index != null) index.invalidate();
    }

    void clearContentsForRemoval() {
        manualItems.clear();
        excludedItems.clear();
    }
}
