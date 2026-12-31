package dev.gtnh.aecategories.core.category;

/** Item API for one membership transaction; failed saves restore both sets. */
public final class CategoryEditTransaction {
    private final MembershipTransaction<ItemKey> transaction;

    public CategoryEditTransaction(Category category) {
        transaction = new MembershipTransaction<>(category);
    }

    public void addManual(ItemKey key) { transaction.addManual(key); }
    public void removeManual(ItemKey key) { transaction.removeManual(key); }
    public void addExcluded(ItemKey key) { transaction.setExcluded(key, true); }
    public void removeExcluded(ItemKey key) { transaction.setExcluded(key, false); }
    public boolean isChanged() { return transaction.isChanged(); }
    public String getSaveError() { return transaction.getSaveError(); }
    public boolean save(CategorySaveHandler handler) { return transaction.save(handler); }
    public void rollback() { transaction.rollback(); }
}
