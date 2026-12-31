package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Batch accounting for one domain-neutral membership edit. */
public final class GenericMembershipResult<K extends CategoryKey> {

    public final boolean changed;
    public final String message;
    public final int requested;
    public final int added;
    /** Successful removals are not additions or skips. */
    public final int removed;
    public final int skipped;
    public final int failed;
    public final List<String> addedItems;
    public final List<String> skippedItems;
    public final List<String> failedItems;

    public GenericMembershipResult(boolean changed, String message, int requested,
            int added, int skipped, int failed, List<String> addedItems,
            List<String> skippedItems, List<String> failedItems) {
        this.changed = changed;
        this.message = message == null ? "" : message;
        this.requested = requested;
        this.added = added;
        this.removed = changed && added == 0 ? 1 : 0;
        this.skipped = skipped;
        this.failed = failed;
        this.addedItems = immutable(addedItems);
        this.skippedItems = immutable(skippedItems);
        this.failedItems = immutable(failedItems);
    }

    private static List<String> immutable(List<String> values) {
        return values == null ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(values));
    }
}
