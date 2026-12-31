package dev.gtnh.aecategories.client.storage;

import dev.gtnh.aecategories.core.group.TerminalKey;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** One instance per immutable session/address snapshot. Never infer absence from a missed read. */
public final class RemovalEvidence {
    public enum Reading { PRESENT, ABSENT, UNKNOWN }
    private final Map<TerminalKey, Object> first = new HashMap<TerminalKey, Object>();
    private final List<TerminalKey> confirmed = new ArrayList<TerminalKey>();

    public synchronized void sample(TerminalKey key, Object chunk, Reading reading) {
        if (chunk == null || reading != Reading.ABSENT) {
            first.remove(key);
            confirmed.remove(key);
        } else if (first.put(key, chunk) != chunk) {
            confirmed.remove(key);
        } else if (!confirmed.contains(key)) {
            confirmed.add(key);
        }
    }

    public synchronized void unload(Object chunk) {
        Iterator<Map.Entry<TerminalKey, Object>> entries = first.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<TerminalKey, Object> entry = entries.next();
            if (entry.getValue() == chunk) {
                confirmed.remove(entry.getKey());
                entries.remove();
            }
        }
    }

    public synchronized List<TerminalKey> drain() {
        if (confirmed.isEmpty()) return java.util.Collections.emptyList();
        List<TerminalKey> batch = new ArrayList<TerminalKey>(confirmed);
        for (TerminalKey key : batch) first.remove(key);
        confirmed.clear();
        return batch;
    }
}
