package dev.gtnh.aecategories.core.group;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sparse physical-terminal and wireless memory; stores group IDs only. */
public final class TerminalGroupMap {

    private final Map<TerminalKey, String> physical = new LinkedHashMap<TerminalKey, String>();
    private String wirelessLastGroupId;

    public String get(TerminalKey key) { return physical.get(key); }

    public void put(TerminalKey key, String groupId) {
        if (key == null) return;
        if (groupId == null) physical.remove(key);
        else physical.put(key, groupId);
    }

    public String remove(TerminalKey key) { return physical.remove(key); }

    public Map<TerminalKey, String> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<TerminalKey, String>(physical));
    }

    public List<TerminalKey> keys() {
        return new ArrayList<TerminalKey>(physical.keySet());
    }

    public int countReferences(String groupId) {
        int count = 0;
        if (groupId == null) return 0;
        for (String value : physical.values()) if (groupId.equals(value)) count++;
        if (groupId.equals(wirelessLastGroupId)) count++;
        return count;
    }

    public String getWirelessLastGroupId() { return wirelessLastGroupId; }
    public void setWirelessLastGroupId(String groupId) { wirelessLastGroupId = groupId; }

    public void copyFrom(TerminalGroupMap other) {
        physical.clear();
        if (other != null) physical.putAll(other.physical);
        wirelessLastGroupId = other == null ? null : other.wirelessLastGroupId;
    }

    public TerminalGroupMap copy() {
        TerminalGroupMap result = new TerminalGroupMap();
        result.copyFrom(this);
        return result;
    }
}
