package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.core.category.BatchEditResult;
import dev.gtnh.aecategories.core.category.Category;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.FluidKey;
import dev.gtnh.aecategories.core.category.GenericCategory;
import codechicken.nei.ItemList;
import dev.gtnh.aecategories.core.category.ItemKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Small host contract shared by the ordinary category terminal and the native
 * crafting-terminal overlay. All modal category screens use this contract so
 * their management, lookup and attribute operations are not duplicated.
 */
public interface CategoryTerminalHost {

    CategoryPanel getCategoryPanel();

    CategoryDomain getCategoryDomain();

    /**
     * The domain of the editor currently being opened. While the dedicated
     * manager is open, its tab owns the domain; the parent terminal may still
     * be showing a different domain in the background.
     */
    default CategoryDomain getEditorDomain() {
        CategoryPanel panel = this.getCategoryPanel();
        if (panel != null && panel.isOpen()) return panel.getDomain();
        return this.getCategoryDomain();
    }

    Minecraft getMinecraftClient();

    /** Screen to return to when a modal category screen closes. */
    GuiScreen getHostScreen();

    void displayHostScreen(GuiScreen screen);

    List<ItemStack> snapshotTerminalStacks();

    /**
     * Sample choices are intentionally independent of the current terminal
     * network, matching the fluid attribute editor, which offers all fluids.
     */
    default List<ItemStack> snapshotSampleStacks() {
        List<ItemStack> result = new ArrayList<ItemStack>();
        try {
            if (ItemList.loadFinished && ItemList.items != null) {
                for (ItemStack stack : ItemList.items) {
                    if (stack != null) result.add(stack.copy());
                }
            }
        } catch (Throwable ignored) {
            // Leave the picker empty rather than breaking the editor.
        }
        return result;
    }

    void setCategoryFeedback(String message, boolean error);

    /** Recompute the native ItemRepo filter after a category mutation. */
    void refreshCategoryFilter();

    default void openResourceLookup(CategoryDomain lookupDomain, CategoryKey key, String label) {
        openResourceLookup(lookupDomain, key, label, getHostScreen());
    }

    default void openResourceLookup(CategoryDomain lookupDomain, CategoryKey key, String label, GuiScreen returnScreen) {
        if (key == null) return;
        this.getCategoryPanel().setDomain(lookupDomain);
        this.displayHostScreen(new GuiResourceLookupScreen(
                returnScreen == null ? getHostScreen() : returnScreen,
                this.getCategoryPanel(), lookupDomain, key, label));
    }

    default void openResourceLookup(CategoryDomain lookupDomain, List<CategoryKey> keys, List<String> labels,
            GuiScreen returnScreen) {
        if (keys == null || keys.isEmpty()) return;
        this.getCategoryPanel().setDomain(lookupDomain);
        this.displayHostScreen(new GuiResourceLookupScreen(
                returnScreen == null ? getHostScreen() : returnScreen,
                this.getCategoryPanel(), lookupDomain, keys, labels));
    }

    default void openGroupSelector(GuiScreen returnScreen) {
        this.displayHostScreen(new GuiGroupSelectScreen(
                returnScreen == null ? getHostScreen() : returnScreen));
    }

    default void openAttributeEditor(String categoryId) {
        openAttributeEditor(categoryId, getHostScreen());
    }

    default void openAttributeEditor(String categoryId, GuiScreen returnScreen) {
        CategoryDomain domain = this.getEditorDomain();
        if (domain != CategoryDomain.ITEM && domain != CategoryDomain.FLUID) return;
        GenericCategory<?> node = this.getCategoryPanel().getNode(categoryId);
        if (node == null || node.isSystem()) return;
        if (domain == CategoryDomain.FLUID) {
            this.displayHostScreen(new GuiFluidAttributeScreen(this,
                    returnScreen == null ? getHostScreen() : returnScreen, categoryId, node.getName()));
            return;
        }
        this.displayHostScreen(new GuiAttributeFilterScreen(this,
                returnScreen == null ? getHostScreen() : returnScreen, categoryId, node.getName(),
                null, null, this.snapshotSampleStacks()));
    }

    default void openAttributeBatchEditor(String categoryId, GuiScreen returnScreen) {
        CategoryDomain domain = this.getEditorDomain();
        if (domain != CategoryDomain.ITEM && domain != CategoryDomain.FLUID) return;
        GenericCategory<?> node = this.getCategoryPanel().getNode(categoryId);
        if (node == null || node.isSystem()) return;
        if (domain == CategoryDomain.FLUID) {
            GuiFluidAttributeScreen screen = new GuiFluidAttributeScreen(this,
                    returnScreen == null ? getHostScreen() : returnScreen, categoryId, node.getName());
            screen.setBatchSelect(true);
            this.displayHostScreen(screen);
            return;
        }
        GuiAttributeFilterScreen screen = new GuiAttributeFilterScreen(this,
                returnScreen == null ? getHostScreen() : returnScreen, categoryId, node.getName(),
                null, null, this.snapshotSampleStacks());
        screen.setBatchSelect(true);
        this.displayHostScreen(screen);
    }

    default int selectFluidAttributeBatch(String categoryId, Collection<FluidKey> keys,
            Map<FluidKey, String> labels) {
        if (this.getEditorDomain() != CategoryDomain.FLUID) return 0;
        int added = this.getCategoryPanel().selectFluidAttributeBatch(categoryId, keys, labels);
        this.setCategoryFeedback(added > 0
                ? Text.tr("\u5df2\u6309\u6d41\u4f53\u5c5e\u6027\u9009\u62e9 ") + added + Text.tr(" \u4e2a\u6210\u5458\uff0c\u53ef\u7ee7\u7eed\u6279\u91cf\u64cd\u4f5c")
                : Text.tr("\u6ca1\u6709\u5f53\u524d\u5206\u7c7b\u4e2d\u7684\u5339\u914d\u6210\u5458"), added == 0);
        return added;
    }

    default int addAttributeBatchSelection(String categoryId, Collection<ItemKey> keys, Map<ItemKey, String> labels) {
        if (this.getEditorDomain() != CategoryDomain.ITEM) return 0;
        int added = this.getCategoryPanel().selectAttributeBatch(categoryId, keys, labels);
        this.setCategoryFeedback(added > 0
                ? Text.tr("\u5df2\u5c06 ") + added + Text.tr(" \u4e2a\u5339\u914d\u6210\u5458\u52a0\u5165\u6279\u91cf\u9009\u62e9")
                : Text.tr("\u6ca1\u6709\u5339\u914d\u5f53\u524d\u5206\u7c7b\u7684\u6210\u5458"), added == 0);
        return added;
    }

    default BatchEditResult applyAttributeSnapshotResult(String categoryId, Collection<ItemKey> keys) {
        return applyAttributeSnapshotResult(categoryId, keys, null);
    }

    default BatchEditResult applyAttributeSnapshotResult(String categoryId, Collection<ItemKey> keys,
            Map<ItemKey, String> labels) {
        if (labels != null) {
            for (Map.Entry<ItemKey, String> entry : labels.entrySet()) {
                this.getCategoryPanel().rememberLabel(entry.getKey(), entry.getValue());
            }
        }
        Category category = this.getCategoryPanel().getStore().get(categoryId);
        if (category == null || category.isSystem()) {
            this.setCategoryFeedback(Text.tr("\u76ee\u6807\u5206\u7c7b\u65e0\u6548"), true);
            return null;
        }
        try {
            BatchEditResult result = this.getCategoryPanel().addMembers(categoryId, keys);
            this.setCategoryFeedback(result.message, !result.changed());
            if (result.changed()) this.refreshCategoryFilter();
            return result;
        } catch (Throwable error) {
            this.setCategoryFeedback(Text.tr("\u5c5e\u6027\u6dfb\u52a0\u5931\u8d25: ") + error.getClass().getSimpleName(), true);
            return null;
        }
    }

    default void beginAddItemMode(String categoryId) {
        this.setCategoryFeedback(Text.tr("\u5f53\u524d\u7ec8\u7aef\u6682\u672a\u63a5\u5165\u6dfb\u52a0\u6a21\u5f0f"), true);
    }

    default void beginNeiHoverMode(String categoryId) {
        this.setCategoryFeedback(Text.tr("\u5f53\u524d\u7ec8\u7aef\u6682\u672a\u63a5\u5165 NEI \u60ac\u505c\u6a21\u5f0f"), true);
    }

    default void openCategoryManager() {
        this.displayHostScreen(new GuiCategoryManagerScreen(this, this.getCategoryPanel(), this.getHostScreen()));
    }
}
