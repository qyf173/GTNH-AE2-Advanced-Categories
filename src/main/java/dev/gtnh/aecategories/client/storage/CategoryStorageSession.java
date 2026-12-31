package dev.gtnh.aecategories.client.storage;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.group.CategoryContextProvider;
import dev.gtnh.aecategories.core.group.CategoryContextProvider.Source;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.CategoryGroupManager;
import dev.gtnh.aecategories.core.group.TerminalGroupMap;
import dev.gtnh.aecategories.core.group.TerminalKey;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client-thread session. The server only receives immutable address snapshots. */
public abstract class CategoryStorageSession {
    private final Map<File, SaveDocument> unsaved = new HashMap<File, SaveDocument>();
    private SaveDocument document;
    private CategoryGroupManager groups = new CategoryGroupManager();
    private Object owner;
    private long generation;
    private Object observation = new Object();
    private String currentGroupId = groups.getDefaultGroupId();
    private String selected = CategoryStore.SYSTEM_ALL;
    private TerminalKey active;
    private Source source = Source.UNKNOWN;
    private String error;
    private String notice;

    public abstract void ensureCurrentContext();

    final long generation() { return generation; }
    final boolean owns(Object server) { return server != null && owner == server; }

    final void open(Object server, File game, String folder, File actual) {
        if (owns(server)) return;
        close();
        if (server == null) return;
        owner = server;
        generation++;
        try {
            SaveDocument next = new SaveDocument(game, folder, actual);
            SaveDocument pending = unsaved.get(next.file);
            if (pending == null) next.load();
            else {
                pending.checkBaseline();
                next = unsaved.remove(next.file);
            }
            document = next;
            groups = document.groups;
            currentGroupId = groups.getDefaultGroupId();
            notice = pending == null ? document.notice : Text.tr("已恢复本存档上次保存失败的内存数据，请重新保存。");
            error = null;
        } catch (IOException | RuntimeException failure) {
            error = Text.tr("分类存档读取失败，已禁止写入: ") + failure.getMessage();
        }
    }

    final void close() {
        if (owner == null) return;
        if (document != null && document.dirty && !commit(groups, document.terminals)) {
            unsaved.put(document.file, document);
            System.err.println("[aecategories] " + document.context + ": " + error);
        }
        owner = null;
        document = null;
        notice = null;
        groups = new CategoryGroupManager();
        currentGroupId = groups.getDefaultGroupId();
        selected = CategoryStore.SYSTEM_ALL;
        unbindTerminal();
    }

    private boolean writable() {
        ensureCurrentContext();
        if (document != null) return true;
        if (error == null) error = Text.tr("未绑定有效的单人存档，已禁止写入");
        return false;
    }

    public final CategoryStore getStore() { return getCurrentGroup().getItem(); }
    public final CategoryGroup getCurrentGroup() {
        ensureCurrentContext();
        return groups.get(currentGroupId);
    }
    public final String getCurrentGroupId() { return getCurrentGroup().getId(); }
    public final String getCurrentGroupName() { return getCurrentGroup().getName(); }
    public final List<CategoryGroup> getGroups() { ensureCurrentContext(); return groups.getGroups(); }
    public final String getContextKey() {
        ensureCurrentContext();
        return document == null ? null : document.context;
    }
    public final String getGroupContextKey() {
        String key = getContextKey();
        return (key == null ? "unloaded" : key) + ":" + generation + ":" + currentGroupId;
    }
    public final String getSelectedCategoryId() { ensureCurrentContext(); return selected; }
    public final void setSelectedCategoryId(String categoryId) {
        ensureCurrentContext();
        selected = categoryId == null ? CategoryStore.SYSTEM_ALL : categoryId;
    }
    public final String getNotice() { return notice; }
    public final String getSaveError() { return error; }
    public final String getNoticeOrError() { return error != null ? error : notice; }
    public final void clearNotice() { notice = null; }
    public final boolean isDefaultGroup(String id) {
        ensureCurrentContext();
        return groups.getDefaultGroupId().equals(id);
    }
    public final int countReferences(String id) {
        ensureCurrentContext();
        return document == null ? 0 : document.terminals.countReferences(id);
    }
    public final String getWirelessLastGroupId() {
        ensureCurrentContext();
        return document == null ? null : document.terminals.getWirelessLastGroupId();
    }

    final void bind(Source kind, TerminalKey key) {
        ensureCurrentContext();
        unbindTerminal();
        if (document == null) return;
        if (kind == Source.PHYSICAL && key != null) {
            active = key;
            source = kind;
        } else if (kind == Source.WIRELESS) source = kind;
        String remembered = source == Source.WIRELESS ? document.terminals.getWirelessLastGroupId()
                : document.terminals.get(active);
        currentGroupId = groups.get(remembered) == null ? groups.getDefaultGroupId() : remembered;
        selected = CategoryStore.SYSTEM_ALL;
    }

    public final void unbindTerminal() {
        observation = new Object();
        active = null;
        source = Source.UNKNOWN;
    }

    public final CategoryContextProvider getContext() {
        return new CategoryContextProvider(getContextKey(), source, active, currentGroupId);
    }

    public final boolean switchGroup(String id) {
        if (!writable() || groups.get(id) == null) return false;
        TerminalGroupMap next = document.terminals.copy();
        if (source == Source.PHYSICAL) next.put(active, id);
        else if (source == Source.WIRELESS) next.setWirelessLastGroupId(id);
        if (!commit(groups, next)) return false;
        currentGroupId = id;
        selected = CategoryStore.SYSTEM_ALL;
        return true;
    }

    public final boolean cycleGroup() {
        List<CategoryGroup> all = getGroups();
        if (all.size() < 2) return false;
        int index = all.indexOf(groups.get(currentGroupId));
        return switchGroup(all.get((index + 1) % all.size()).getId());
    }

    public final CategoryGroup createGroup(String name) {
        if (!writable()) return null;
        CategoryGroup group = groups.create(name);
        if (commit(groups, document.terminals)) return group;
        groups.remove(group.getId());
        return null;
    }

    /** Import a fully decoded scheme as a new group; the caller supplies a fresh id. */
    public final CategoryGroup importGroup(CategoryGroup imported) {
        if (!writable() || imported == null || groups.get(imported.getId()) != null) return null;
        CategoryGroupManager next = new CategoryGroupManager();
        next.clearForLoad();
        for (CategoryGroup group : groups.getGroups()) next.addGroup(group);
        next.addGroup(imported);
        next.setDefaultGroupId(groups.getDefaultGroupId());
        if (commit(next, document.terminals)) return imported;
        return null;
    }

    public final String uniqueGroupName(String requested) {
        String base = requested == null || requested.trim().isEmpty() ? Text.tr("导入空间") : requested.trim();
        java.util.Set<String> names = new java.util.HashSet<String>();
        for (CategoryGroup group : groups.getGroups()) names.add(group.getName());
        if (!names.contains(base)) return base;
        int index = 2;
        while (names.contains(base + " (" + index + ")")) index++;
        return base + " (" + index + ")";
    }

    public final boolean renameGroup(String id, String name) {
        if (!writable() || groups.get(id) == null || groups.getDefaultGroupId().equals(id)) return false;
        CategoryGroup group = groups.get(id);
        String old = group.getName();
        group.setName(name);
        if (commit(groups, document.terminals)) return true;
        group.setName(old);
        return false;
    }

    public final boolean removeGroup(String id) {
        if (!writable() || groups.get(id) == null || groups.getDefaultGroupId().equals(id)) return false;
        // Stage the ordered manager and both reference domains; never mutate the live view on failure.
        String fallback = groups.getDefaultGroupId();
        CategoryGroupManager next = new CategoryGroupManager();
        next.clearForLoad();
        for (CategoryGroup group : groups.getGroups()) if (!id.equals(group.getId())) next.addGroup(group);
        next.setDefaultGroupId(fallback);
        TerminalGroupMap map = document.terminals.copy();
        for (TerminalKey key : map.keys()) if (id.equals(map.get(key))) map.put(key, fallback);
        if (id.equals(map.getWirelessLastGroupId())) map.setWirelessLastGroupId(fallback);
        if (!commit(next, map)) return false;
        if (id.equals(currentGroupId)) {
            currentGroupId = fallback;
            selected = CategoryStore.SYSTEM_ALL;
        }
        return true;
    }

    public final List<TerminalKey> getPhysicalTerminalKeys() {
        ensureCurrentContext();
        return document == null ? Collections.<TerminalKey>emptyList() : document.terminals.keys();
    }

    public final Object observationToken() { return observation; }

    public final boolean removeConfirmed(Object token, List<TerminalKey> absent) {
        if (!writable() || token != observation || absent.isEmpty()) return false;
        TerminalGroupMap map = document.terminals.copy();
        boolean removed = false;
        for (TerminalKey key : absent) removed |= map.remove(key) != null;
        if (!removed || !commit(groups, map)) return false;
        if (active != null && absent.contains(active)) {
            unbindTerminal();
            currentGroupId = groups.getDefaultGroupId();
            selected = CategoryStore.SYSTEM_ALL;
        }
        return true;
    }

    public final boolean save() { return writable() && commit(groups, document.terminals); }
    public final void markDirty() { if (writable()) document.dirty = true; }

    private boolean commit(CategoryGroupManager next, TerminalGroupMap map) {
        try {
            boolean changed = document.terminals != map;
            document.write(next, map);
            groups = next;
            if (changed) observation = new Object();
            error = null;
            return true;
        } catch (IOException | RuntimeException failure) {
            error = Text.tr("分类保存失败: ") + failure.getMessage();
            return false;
        }
    }
}
