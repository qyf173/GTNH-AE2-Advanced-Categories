package dev.gtnh.aecategories.core.category;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Result of one logical multi-category/multi-resource edit. */
public final class BatchEditResult {
    public final boolean saved;
    public final boolean rolledBack;
    public final String message;
    public final int requestedResources;
    public final int changedRelations;
    public final int skipped;
    public final int failed;
    public final Map<String, Integer> changesByCategory;

    public BatchEditResult(boolean saved, boolean rolledBack, String message, int requestedResources,
            int changedRelations, int skipped, int failed, Map<String, Integer> changesByCategory) {
        this.saved = saved;
        this.rolledBack = rolledBack;
        this.message = message;
        this.requestedResources = requestedResources;
        this.changedRelations = changedRelations;
        this.skipped = skipped;
        this.failed = failed;
        this.changesByCategory = Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(changesByCategory));
    }

    public boolean changed() { return saved && changedRelations > 0; }
}
