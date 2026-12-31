package dev.gtnh.aecategories.core.group;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Owns groups; callers persist through the surrounding storage transaction. */
public final class CategoryGroupManager {

    public static final String DEFAULT_NAME = "默认";
    private final Map<String, CategoryGroup> groups = new LinkedHashMap<String, CategoryGroup>();
    private String defaultGroupId;

    public CategoryGroupManager() {
        ensureDefault();
    }

    public synchronized CategoryGroup ensureDefault() {
        if (defaultGroupId == null || !groups.containsKey(defaultGroupId)) {
            String id = groups.containsKey("default") ? "default" : newId();
            if (!groups.containsKey(id)) groups.put(id, new CategoryGroup(id, DEFAULT_NAME));
            defaultGroupId = id;
        }
        return groups.get(defaultGroupId);
    }

    public synchronized CategoryGroup get(String id) {
        return groups.get(id);
    }

    public synchronized CategoryGroup getDefault() {
        return ensureDefault();
    }

    public synchronized String getDefaultGroupId() {
        return ensureDefault().getId();
    }

    public synchronized void setDefaultGroupId(String id) {
        if (!groups.containsKey(id)) throw new IllegalArgumentException("group not found: " + id);
        defaultGroupId = id;
    }

    public synchronized List<CategoryGroup> getGroups() {
        return Collections.unmodifiableList(new ArrayList<CategoryGroup>(groups.values()));
    }

    /** Adds an already decoded group while preserving its id. */
    public synchronized void addGroup(CategoryGroup group) {
        if (group == null) throw new IllegalArgumentException("group must not be null");
        if (groups.containsKey(group.getId())) {
            throw new IllegalArgumentException("duplicate group id: " + group.getId());
        }
        groups.put(group.getId(), group);
    }

    public synchronized CategoryGroup create(String name) {
        String id = newId();
        CategoryGroup group = new CategoryGroup(id, name);
        groups.put(id, group);
        return group;
    }

    public synchronized boolean rename(String id, String name) {
        CategoryGroup group = groups.get(id);
        if (group == null || group.getId().equals(defaultGroupId)) return false;
        group.setName(name);
        return true;
    }

    /** Default group is protected; references must be redirected by caller first. */
    public synchronized boolean remove(String id) {
        CategoryGroup group = groups.get(id);
        if (group == null || id.equals(defaultGroupId)) return false;
        groups.remove(id);
        return true;
    }

    public synchronized void clear() {
        groups.clear();
        defaultGroupId = null;
        ensureDefault();
    }

    /** Empty loader state; the decoded file supplies the first group. */
    public synchronized void clearForLoad() {
        groups.clear();
        defaultGroupId = null;
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
