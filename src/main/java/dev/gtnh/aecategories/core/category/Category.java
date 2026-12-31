package dev.gtnh.aecategories.core.category;

/**
 * Item-domain category. The tree/manual/exclusion storage and semantics live
 * in {@link GenericCategory}; this class only adds the item rule model so the
 * existing UI and JSON v2 remain compatible.
 */
public class Category extends GenericCategory<ItemKey> {

    private RuleNode rule;

    public Category(String id, String name, String parentId, int order, boolean system) {
        super(id, name, parentId, order, system);
    }

    public RuleNode getRule() {
        return rule;
    }

    public void setRule(RuleNode rule) {
        if (this.rule != rule) {
            this.rule = rule;
            changed();
        }
    }

    /**
     * Direct membership: (manual item OR rule match) AND NOT excluded.
     * Descendants are intentionally handled by CategoryStore.
     */
    @Override
    public boolean matchesDirect(CategoryView<ItemKey> item) {
        if (item == null || isExcluded(item.getKey())) {
            return false;
        }
        if (getManualItems().contains(item.getKey())) {
            return true;
        }
        return rule != null && rule.matches((ItemView) item);
    }

    @Override
    void clearContentsForRemoval() {
        super.clearContentsForRemoval();
        rule = null;
    }
}
