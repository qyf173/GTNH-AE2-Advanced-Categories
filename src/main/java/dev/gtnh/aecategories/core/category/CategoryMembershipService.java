package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.text.Text;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Manual category membership edits with save-before-commit semantics.
 *
 * <p>No AE2 inventory, container, slot or network object is touched. The
 * service only edits Category.manualItems / Category.excludedItems and asks the
 * caller's persistence callback to commit the whole category document.</p>
 */
public final class CategoryMembershipService {

    private final CategoryStore store;
    private final CategorySaveHandler saveHandler;

    public CategoryMembershipService(CategoryStore store, CategorySaveHandler saveHandler) {
        if (store == null) {
            throw new IllegalArgumentException("store must not be null");
        }
        this.store = store;
        this.saveHandler = saveHandler;
    }

    /** Adds a manual item and clears an existing exclusion. */
    public MembershipResult addManualItem(String categoryId, ItemKey key) {
        if (key == null) {
            return invalid(categoryId, null, "item key is null");
        }
        Category category = store.get(categoryId);
        MembershipResult invalid = validateCategory(categoryId, category, key);
        if (invalid != null) {
            return invalid;
        }
        boolean alreadyManual = category.getManualItems().contains(key);
        boolean excluded = category.isExcluded(key);
        if (alreadyManual && !excluded) {
            return new MembershipResult(MembershipResult.Status.ALREADY_PRESENT,
                    categoryId, key, MembershipResult.Source.MANUAL, false,
                    "item is already in this category");
        }

        CategoryEditTransaction transaction = new CategoryEditTransaction(category);
        transaction.addManual(key);
        if (!transaction.save(saveHandler)) {
            return saveFailed(categoryId, key, MembershipResult.Source.NONE,
                    transaction.getSaveError());
        }
        return new MembershipResult(MembershipResult.Status.ADDED, categoryId, key,
                MembershipResult.Source.NONE, false, "item added");
    }

    /**
     * Materializes a one-time condition result into manualItems. All keys are
     * committed by one transaction and one save; no dynamic RuleNode is made.
     */
    public MembershipResult addManualItems(String categoryId, Collection<ItemKey> keys) {
        Category category = store.get(categoryId);
        if (category == null || category.isSystem()) {
            String reason = category == null ? "category not found" : "system categories are not editable";
            List<String> skipped = new ArrayList<>();
            if (keys != null) {
                for (ItemKey key : keys) skipped.add(reason + ": " + key);
            }
            return new MembershipResult(category == null ? MembershipResult.Status.INVALID
                    : MembershipResult.Status.SYSTEM_CATEGORY, categoryId, null,
                    MembershipResult.Source.NONE, false, reason, skipped.size(), 0, skipped.size(), 0,
                    null, skipped, null);
        }
        if (keys == null || keys.isEmpty()) {
            return invalid(categoryId, null, "no matching items");
        }
        final int requested = keys.size();
        Set<ItemKey> unique = new LinkedHashSet<ItemKey>();
        List<String> skippedItems = new ArrayList<String>();
        for (ItemKey key : keys) {
            if (key == null) {
                skippedItems.add("null item key");
            } else if (!unique.add(key)) {
                // Preserve the duplicate in the report instead of silently
                // discarding it. ItemKey is the canonical identity used by the
                // category document.
                skippedItems.add("duplicate " + key);
            }
        }
        if (unique.isEmpty()) {
            return new MembershipResult(MembershipResult.Status.INVALID,
                    categoryId, null, MembershipResult.Source.NONE, false,
                    "no matching items",
                    requested, 0, skippedItems.size(), 0,
                    null, skippedItems, null);
        }
        List<ItemKey> addedKeys = new ArrayList<ItemKey>();
        for (ItemKey key : unique) {
            boolean present = category.getManualItems().contains(key);
            boolean excluded = category.isExcluded(key);
            if (present && !excluded) {
                skippedItems.add("already present " + key);
            } else {
                addedKeys.add(key);
            }
        }
        List<String> addedItems = labels(addedKeys);
        if (addedKeys.isEmpty()) {
            return new MembershipResult(MembershipResult.Status.ALREADY_PRESENT,
                    categoryId, null, MembershipResult.Source.MANUAL, false,
                    batchMessage(requested, 0, skippedItems.size(), 0, skippedItems),
                    requested, 0, skippedItems.size(), 0,
                    null, skippedItems, null);
        }

        CategoryEditTransaction transaction = new CategoryEditTransaction(category);
        for (ItemKey key : addedKeys) {
            transaction.addManual(key);
        }
        if (!transaction.save(saveHandler)) {
            List<String> failed = addedItems;
            return new MembershipResult(MembershipResult.Status.SAVE_FAILED,
                    categoryId, null, MembershipResult.Source.NONE, false,
                    batchMessage(requested, 0, skippedItems.size(), failed.size(),
                            skippedItems) + "; save rolled back: "
                            + transaction.getSaveError(),
                    requested, 0, skippedItems.size(), failed.size(),
                    null, skippedItems, failed);
        }
        return new MembershipResult(MembershipResult.Status.ADDED, categoryId, null,
                MembershipResult.Source.NONE, false,
                batchMessage(requested, addedItems.size(), skippedItems.size(), 0,
                        skippedItems),
                requested, addedItems.size(), skippedItems.size(), 0,
                addedItems, skippedItems, null);
    }

    private static List<String> labels(Collection<ItemKey> keys) {
        List<String> result = new ArrayList<String>();
        for (ItemKey key : keys) {
            if (key != null) {
                result.add(key.toString());
            }
        }
        return result;
    }

    private static String batchMessage(int requested, int added, int skipped, int failed,
            List<String> skippedItems) {
        StringBuilder text = new StringBuilder();
        text.append(Text.tr("批量加入：请求 ")).append(requested)
                .append(Text.tr("，成功 ")).append(added)
                .append(Text.tr("，跳过 ")).append(skipped)
                .append(Text.tr("，失败 ")).append(failed);
        if (!skippedItems.isEmpty()) {
            text.append(Text.tr("；跳过项: "));
            int limit = Math.min(3, skippedItems.size());
            for (int i = 0; i < limit; i++) {
                if (i > 0) {
                    text.append(", ");
                }
                text.append(skippedItems.get(i));
            }
            if (skippedItems.size() > limit) {
                text.append(Text.tr(" 等 ")).append(skippedItems.size()).append(Text.tr(" 项"));
            }
        }
        return text.toString();
    }

    /**
     * Removes an item from this category only. If the item is also supplied by
     * a rule or a descendant, an exclusion is recorded so the category stays
     * clean without modifying the rule or child category.
     */
    public MembershipResult removeItemFromCategory(String categoryId, ItemKey key, ItemView view) {
        if (key == null) {
            return invalid(categoryId, null, "item key is null");
        }
        Category category = store.get(categoryId);
        MembershipResult invalid = validateCategory(categoryId, category, key);
        if (invalid != null) {
            return invalid;
        }
        if (category.isExcluded(key)) {
            return new MembershipResult(MembershipResult.Status.NOT_FOUND,
                    categoryId, key, MembershipResult.Source.NONE, false,
                    "item is already excluded from this category");
        }

        if (view != null && !key.equals(view.getKey())) {
            return invalid(categoryId, key, "item view does not match key");
        }
        boolean manual = category.getManualItems().contains(key);
        boolean rule = category.getRule() != null && view != null && category.getRule().matches(view);
        boolean descendant = store.containsInDescendants(category, key, view);
        if (!manual && !rule && !descendant) {
            return new MembershipResult(MembershipResult.Status.NOT_FOUND,
                    categoryId, key, MembershipResult.Source.NONE, false,
                    "item is not in this category");
        }

        MembershipResult.Source source = source(manual, rule, descendant);
        boolean needsExclusion = rule || descendant;
        CategoryEditTransaction transaction = new CategoryEditTransaction(category);
        transaction.removeManual(key);
        if (needsExclusion) {
            transaction.addExcluded(key);
        }
        if (!transaction.save(saveHandler)) {
            return saveFailed(categoryId, key, source, transaction.getSaveError());
        }
        return new MembershipResult(MembershipResult.Status.REMOVED, categoryId, key,
                source, needsExclusion, needsExclusion
                        ? "item removed and excluded from this category"
                        : "manual item removed");
    }

    public MembershipResult.Source sourceOf(String categoryId, ItemView view) {
        Category category = store.get(categoryId);
        if (category == null || category.isSystem() || view == null) {
            return MembershipResult.Source.NONE;
        }
        ItemKey key = view.getKey();
        if (category.isExcluded(key)) {
            return MembershipResult.Source.NONE;
        }
        boolean manual = category.getManualItems().contains(key);
        boolean rule = category.getRule() != null && category.getRule().matches(view);
        boolean descendant = store.containsInDescendants(category, key, view);
        return source(manual, rule, descendant);
    }

    public boolean contains(String categoryId, ItemView view) {
        return sourceOf(categoryId, view) != MembershipResult.Source.NONE;
    }

    private MembershipResult validateCategory(String categoryId, Category category, ItemKey key) {
        if (category == null) {
            return new MembershipResult(MembershipResult.Status.NOT_FOUND,
                    categoryId, key, MembershipResult.Source.NONE, false,
                    "category not found");
        }
        if (category.isSystem()) {
            return new MembershipResult(MembershipResult.Status.SYSTEM_CATEGORY,
                    categoryId, key, MembershipResult.Source.NONE, false,
                    "system categories are not editable");
        }
        return null;
    }

    private static MembershipResult.Source source(boolean manual, boolean rule, boolean descendant) {
        if (manual && rule) {
            return MembershipResult.Source.MANUAL_AND_RULE;
        }
        if (manual) {
            return MembershipResult.Source.MANUAL;
        }
        if (rule) {
            return MembershipResult.Source.RULE;
        }
        if (descendant) {
            return MembershipResult.Source.DESCENDANT;
        }
        return MembershipResult.Source.NONE;
    }

    private static MembershipResult invalid(String categoryId, ItemKey key, String message) {
        return new MembershipResult(MembershipResult.Status.INVALID,
                categoryId, key, MembershipResult.Source.NONE, false, message);
    }

    private static MembershipResult saveFailed(String categoryId, ItemKey key,
            MembershipResult.Source source, String error) {
        String detail = error == null || error.isEmpty() ? "unknown save error" : error;
        return new MembershipResult(MembershipResult.Status.SAVE_FAILED,
                categoryId, key, source, false,
                "category save failed; in-memory change rolled back: " + detail);
    }
}
