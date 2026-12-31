package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.text.Text;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Result of one manual membership edit. */
public final class MembershipResult {

    public enum Status {
        ADDED,
        REMOVED,
        ALREADY_PRESENT,
        NOT_FOUND,
        SYSTEM_CATEGORY,
        SAVE_FAILED,
        INVALID
    }

    public enum Source {
        NONE,
        MANUAL,
        RULE,
        MANUAL_AND_RULE,
        DESCENDANT
    }

    public final Status status;
    public final String categoryId;
    public final ItemKey itemKey;
    public final Source previousSource;
    public final boolean exclusionAdded;
    public final String message;

    /** Batch accounting. Single-item results leave these at 0/empty. */
    public final int requested;
    public final int added;
    public final int skipped;
    public final int failed;
    public final List<String> addedItems;
    public final List<String> skippedItems;
    public final List<String> failedItems;

    public MembershipResult(Status status, String categoryId, ItemKey itemKey,
            Source previousSource, boolean exclusionAdded, String message) {
        this(status, categoryId, itemKey, previousSource, exclusionAdded, message,
                0, 0, 0, 0, null, null, null);
    }

    public MembershipResult(Status status, String categoryId, ItemKey itemKey,
            Source previousSource, boolean exclusionAdded, String message,
            int requested, int added, int skipped, int failed,
            List<String> addedItems, List<String> skippedItems, List<String> failedItems) {
        this.status = status;
        this.categoryId = categoryId;
        this.itemKey = itemKey;
        this.previousSource = previousSource == null ? Source.NONE : previousSource;
        this.exclusionAdded = exclusionAdded;
        this.message = message == null ? "" : message;
        this.requested = requested;
        this.added = added;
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

    public String batchSummary() {
        return Text.tr("请求 ") + requested + Text.tr("，成功 ") + added + Text.tr("，跳过 ") + skipped
                + Text.tr("，失败 ") + failed;
    }

    public boolean changed() {
        return status == Status.ADDED || status == Status.REMOVED;
    }

    public boolean saveFailed() {
        return status == Status.SAVE_FAILED;
    }
}
