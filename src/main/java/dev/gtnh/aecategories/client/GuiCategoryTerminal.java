/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  appeng.api.storage.ITerminalHost
 *  appeng.api.storage.data.IAEItemStack
 *  appeng.api.storage.data.IAEStack
 *  appeng.client.gui.implementations.GuiMEMonitorable
 *  appeng.client.gui.slots.VirtualMEMonitorableSlot
 *  appeng.client.gui.slots.VirtualMEPinSlot
 *  appeng.client.gui.slots.VirtualMESlot
 *  appeng.client.gui.widgets.GuiScrollbar
 *  appeng.client.me.ItemRepo
 *  appeng.container.implementations.ContainerMEMonitorable
 *  appeng.container.slot.SlotRestrictedInput
 *  codechicken.nei.VisiblityData
 *  codechicken.nei.guihook.GuiContainerManager
 *  cpw.mods.fml.relauncher.Side
 *  cpw.mods.fml.relauncher.SideOnly
 *  net.minecraft.client.gui.GuiButton
 *  net.minecraft.client.gui.GuiScreen
 *  net.minecraft.client.gui.inventory.GuiContainer
 *  net.minecraft.entity.player.InventoryPlayer
 *  net.minecraft.inventory.Slot
 *  net.minecraft.item.ItemStack
 *  org.lwjgl.opengl.GL11
 */
package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.client.gui.implementations.GuiMEMonitorable;
import appeng.client.gui.slots.VirtualMEMonitorableSlot;
import appeng.client.gui.slots.VirtualMEPinSlot;
import appeng.client.gui.slots.VirtualMESlot;
import appeng.client.gui.widgets.GuiScrollbar;
import appeng.client.me.ItemRepo;
import appeng.api.storage.data.AEStackTypeRegistry;
import appeng.api.storage.data.IAEStackType;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryIcon;
import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.GenericCategory;
import dev.gtnh.aecategories.core.category.GenericMembershipResult;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.DomainSwitch;
import dev.gtnh.aecategories.core.group.DomainMembership;
import appeng.container.implementations.ContainerMEMonitorable;
import appeng.container.slot.SlotRestrictedInput;
import codechicken.nei.VisiblityData;
import codechicken.nei.guihook.GuiContainerManager;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.gtnh.aecategories.client.CategoryPanel;
import dev.gtnh.aecategories.client.GuiAttributeFilterScreen;
import dev.gtnh.aecategories.client.GuiCategoryManagerScreen;
import dev.gtnh.aecategories.client.filter.CategoryFilterHooks;
import dev.gtnh.aecategories.client.filter.CategoryViewFilter;
import dev.gtnh.aecategories.client.layout.NeiPanelBounds;
import dev.gtnh.aecategories.client.layout.TerminalCoordinateMap;
import dev.gtnh.aecategories.client.layout.TerminalLayout;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.BatchEditResult;
import dev.gtnh.aecategories.core.category.Category;
import dev.gtnh.aecategories.core.category.CategoryMembershipService;
import dev.gtnh.aecategories.core.category.CategorySaveHandler;
import dev.gtnh.aecategories.core.category.ItemKey;
import dev.gtnh.aecategories.core.category.ItemView;
import dev.gtnh.aecategories.core.category.MembershipResult;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import dev.gtnh.aecategories.core.filter.CategoryFilterCache;
import dev.gtnh.aecategories.core.filter.CategoryFilterPredicate;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

@SideOnly(value=Side.CLIENT)
public final class GuiCategoryTerminal
extends GuiMEMonitorable implements CategoryTerminalHost {
    private static final int NAV_WIDE = 140;
    private static final int NAV_COLLAPSED = 48;
    private static final int LEFT_CONTROL_WIDTH = 36;
    private static final int OUTER_GAPS = 16;
    private static final int NEI_COLLAPSED_GAPS = 8;
    private static NavPreference navPreference = NavPreference.FULL;
    private static final Field NATIVE_PER_ROW_FIELD = GuiCategoryTerminal.findNativePerRowField();
    private static final Field NATIVE_NEEDS_VIEW_UPDATE_FIELD = GuiCategoryTerminal.findNativeNeedsViewUpdateField();
    private final Map<Slot, SlotPosition> originalSlotPositions = new IdentityHashMap<Slot, SlotPosition>();
    private final int nativeBaseOffsetRepoX;
    private final int nativeBaseOffsetRepoY;
    private boolean expanded;
    private int navWidth;
    private TerminalLayout.Rect navigationRect;
    private String layoutNotice;
    private long layoutNoticeUntil;
    private int nativeBodyOffsetX;
    private boolean hasViewCells;
    private int viewCellBaseX;
    private int viewCellBaseY;
    private Slot[] viewCellSlots = new Slot[0];
    private final CategoryPanel categoryPanel;
    private final CategoryFilterCache categoryFilterCache = new CategoryFilterCache();
    private ItemRepo nativeCategoryRepo;
    private CategoryFilterPredicate appliedCategoryFilter;
    private final DomainSwitch domainSwitch = new DomainSwitch();
    private CategoryDomain domain = CategoryDomain.ITEM;
    private CategoryGroup filteredSpace;
    private List<String> filteredIds = java.util.Collections.singletonList(CategoryStore.SYSTEM_ALL);
    private boolean filteredIntersection;
    private long filteredRevision;
    private int enabledMask = -1;
    private boolean adding;
    private CategoryGroup addSpace;
    private final Map<IAEStack<?>, CategoryKey> nativeKeys = new IdentityHashMap<>();
    private boolean drawerOpen;
    private boolean hideNeiBookmarks;
    private boolean openingCategoryScreen;
    private int navTreeScroll;
    private boolean iconMode;
    private String iconModeCategoryId;
    private String iconModeCategoryName;
    private String addModeCategoryId;
    private String addModeCategoryName;
    private String neiHoverCategoryId;
    private String neiHoverCategoryName;
    private String addModeFeedback;
    private boolean addModeFeedbackError;
    private long addModeFeedbackUntil;

    public GuiCategoryTerminal(InventoryPlayer inventoryPlayer, ITerminalHost host, ContainerMEMonitorable container) {
        super(inventoryPlayer, host, container);
        CategoryClientStorage.get().bindTerminal(host);
        this.categoryPanel = new CategoryPanel(CategoryClientStorage.get(), new CategoryPanel.UniverseProvider(){

            @Override
            public List<ItemView> get() {
                return GuiCategoryTerminal.this.snapshotCategoryUniverse();
            }
        });
        this.nativeBaseOffsetRepoX = this.offsetRepoX;
        this.nativeBaseOffsetRepoY = this.offsetRepoY;
        for (Object value : container.inventorySlots) {
            if (!(value instanceof Slot)) continue;
            Slot slot = (Slot)value;
            this.originalSlotPositions.put(slot, new SlotPosition(slot));
        }
        this.installCategoryFilter();
    }

    @Override
    public CategoryPanel getCategoryPanel() {
        return this.categoryPanel;
    }

    @Override
    public CategoryDomain getCategoryDomain() {
        return this.domain;
    }

    @Override
    public net.minecraft.client.Minecraft getMinecraftClient() {
        return this.mc;
    }

    @Override
    public net.minecraft.client.gui.GuiScreen getHostScreen() {
        return this;
    }

    @Override
    public void displayHostScreen(net.minecraft.client.gui.GuiScreen screen) {
        this.mc.displayGuiScreen(screen);
    }

    @Override
    public void setCategoryFeedback(String message, boolean error) {
        this.setAddModeFeedback(message, error);
    }

    @Override
    public void refreshCategoryFilter() {
        this.syncCategoryFilter();
    }

    private void installCategoryFilter() {
        try {
            this.nativeCategoryRepo = CategoryFilterHooks.getRepo(this);
            if (this.nativeCategoryRepo == null) {
                GuiCategoryTerminal.logLayout("category filter unavailable: native repo field not accessible");
                return;
            }
            if (!CategoryViewFilter.isAvailable()) {
                GuiCategoryTerminal.logLayout("category filter unavailable: native repo view field not accessible");
                this.nativeCategoryRepo = null;
                return;
            }
            GuiCategoryTerminal.logLayout("category filter installed via native view filtering");
        }
        catch (Throwable error) {
            this.nativeCategoryRepo = null;
            GuiCategoryTerminal.logLayout("category filter setup failed; native repo retained: " + error);
        }
    }

    public void beginAddItemMode(String categoryId) {
        GenericCategory<?> category = this.categoryPanel.selectedNode(categoryId);
        if (category == null || category.isSystem()) {
            this.addModeFeedback = Text.tr("\u53ea\u80fd\u5411\u666e\u901a\u5206\u7c7b\u6dfb\u52a0\u7269\u54c1");
            this.addModeFeedbackError = true;
            this.addModeFeedbackUntil = System.currentTimeMillis() + 3000L;
            return;
        }
        this.clearNeiHoverMode();
        this.addSpace = CategoryClientStorage.get().getCurrentGroup();
        this.addModeCategoryId = categoryId;
        this.addModeCategoryName = category.getName();
        this.addModeFeedback = null;
        this.addModeFeedbackError = false;
        this.addModeFeedbackUntil = 0L;
        if (this.searchField != null) {
            this.searchField.setFocused(true);
        }
    }

    private boolean isOverSearchField(int mouseX, int mouseY) {
        if (this.searchField == null || !this.searchField.isVisible()) {
            return false;
        }
        return mouseX >= this.searchField.x - 2 && mouseX < this.searchField.x + this.searchField.w + 2 && mouseY >= this.searchField.y - 2 && mouseY < this.searchField.y + this.searchField.h + 2;
    }

    public void beginNeiHoverMode(String categoryId) {
        if (domain != CategoryDomain.ITEM) return;
        Category category = this.categoryPanel.getStore().get(categoryId);
        if (category == null || category.isSystem()) {
            this.setAddModeFeedback(Text.tr("\u53ea\u80fd\u5411\u666e\u901a\u5206\u7c7b\u6dfb\u52a0\u7269\u54c1"), true);
            return;
        }
        this.addModeCategoryId = null;
        this.neiHoverCategoryId = categoryId;
        this.neiHoverCategoryName = category.getName();
        this.addModeFeedback = null;
        this.addModeFeedbackError = false;
        this.addModeFeedbackUntil = 0L;
        GuiCategoryTerminal.logLayout("NEI hover mode: category=" + categoryId);
    }

    private void clearNeiHoverMode() {
        this.neiHoverCategoryId = null;
        this.neiHoverCategoryName = null;
    }

    public void openAttributeEditor(String categoryId) {
        this.openAttributeEditor(categoryId, null);
    }

    public void openAttributeEditor(String categoryId, GuiScreen returnScreen) {
        CategoryDomain target = this.getEditorDomain();
        if (target != CategoryDomain.ITEM && target != CategoryDomain.FLUID) return;
        GenericCategory<?> node = this.categoryPanel.getNode(categoryId);
        if (node == null || node.isSystem()) return;
        this.openingCategoryScreen = true;
        try {
            if (target == CategoryDomain.FLUID) {
                this.mc.displayGuiScreen(new GuiFluidAttributeScreen(this, returnScreen, categoryId, node.getName()));
            } else {
                this.mc.displayGuiScreen(new GuiAttributeFilterScreen(this, returnScreen, categoryId,
                        node.getName(), null, null, this.snapshotSampleStacks()));
            }
        } finally {
            this.openingCategoryScreen = false;
        }
    }

    public void openAttributeBatchEditor(String categoryId, GuiScreen returnScreen) {
        CategoryDomain target = this.getEditorDomain();
        if (target != CategoryDomain.ITEM && target != CategoryDomain.FLUID) return;
        GenericCategory<?> node = this.categoryPanel.getNode(categoryId);
        if (node == null || node.isSystem()) return;
        this.openingCategoryScreen = true;
        try {
            if (target == CategoryDomain.FLUID) {
                GuiFluidAttributeScreen screen = new GuiFluidAttributeScreen(this, returnScreen,
                        categoryId, node.getName());
                screen.setBatchSelect(true);
                this.mc.displayGuiScreen(screen);
            } else {
                GuiAttributeFilterScreen screen = new GuiAttributeFilterScreen(this, returnScreen, categoryId,
                        node.getName(), null, null, this.snapshotSampleStacks());
                screen.setBatchSelect(true);
                this.mc.displayGuiScreen((GuiScreen) screen);
            }
        } finally {
            this.openingCategoryScreen = false;
        }
    }

    public int addAttributeBatchSelection(String categoryId, Collection<ItemKey> keys,
            Map<ItemKey, String> labels) {
        if (this.getEditorDomain() != CategoryDomain.ITEM) return 0;
        int added = this.categoryPanel.selectAttributeBatch(categoryId, keys, labels);
        this.setAddModeFeedback(added > 0
                ? Text.tr("\u5df2\u5c06 ") + added + Text.tr(" \u4e2a\u5339\u914d\u6210\u5458\u52a0\u5165\u6279\u91cf\u9009\u62e9")
                : Text.tr("\u6ca1\u6709\u5339\u914d\u5f53\u524d\u5206\u7c7b\u7684\u6210\u5458"), added == 0);
        return added;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void openNeiAttributeEditor() {
        if (this.neiHoverCategoryId == null) {
            return;
        }
        ItemStack sample = GuiContainerManager.getStackMouseOver((GuiContainer)this);
        Category category = this.categoryPanel.getStore().get(this.neiHoverCategoryId);
        if (category == null || category.isSystem()) {
            this.setAddModeFeedback(Text.tr("\u76ee\u6807\u5206\u7c7b\u65e0\u6548"), true);
            return;
        }
        String categoryId = this.neiHoverCategoryId;
        String categoryName = this.neiHoverCategoryName;
        List<ItemView> universe = null;
        this.clearNeiHoverMode();
        this.openingCategoryScreen = true;
        try {
            this.mc.displayGuiScreen((GuiScreen)new GuiAttributeFilterScreen(this, null, categoryId, categoryName, sample == null ? null : sample.copy(), universe, this.snapshotSampleStacks()));
        }
        finally {
            this.openingCategoryScreen = false;
        }
    }

    public boolean applyAttributeSnapshot(String categoryId, Collection<ItemKey> keys) {
        BatchEditResult result = this.applyAttributeSnapshotResult(categoryId, keys);
        return result != null && result.changed();
    }

    public BatchEditResult applyAttributeSnapshotResult(String categoryId, Collection<ItemKey> keys) {
        return this.applyAttributeSnapshotResult(categoryId, keys, null);
    }

    public BatchEditResult applyAttributeSnapshotResult(String categoryId, Collection<ItemKey> keys,
            Map<ItemKey, String> labels) {
        if (labels != null) {
            for (Map.Entry<ItemKey, String> entry : labels.entrySet()) {
                this.categoryPanel.rememberLabel(entry.getKey(), entry.getValue());
            }
        }
        Category category = this.categoryPanel.getStore().get(categoryId);
        if (category == null || category.isSystem()) {
            this.setAddModeFeedback(Text.tr("\u76ee\u6807\u5206\u7c7b\u65e0\u6548"), true);
            return null;
        }
        try {
            BatchEditResult result = this.categoryPanel.addMembers(categoryId, keys);
            this.setAddModeFeedback(result.message, !result.changed());
            GuiCategoryTerminal.logLayout("attribute snapshot result: category=" + categoryId
                    + ", saved=" + result.saved + ", changed=" + result.changedRelations
                    + ", skipped=" + result.skipped + ", failed=" + result.failed + ", message=" + result.message);
            if (result.changed()) this.syncCategoryFilter();
            return result;
        }
        catch (Throwable error) {
            this.setAddModeFeedback(Text.tr("\u5c5e\u6027\u6dfb\u52a0\u5931\u8d25: ") + error.getClass().getSimpleName(), true);
            GuiCategoryTerminal.logLayout("attribute snapshot exception: " + error);
            return null;
        }
    }

    private void addHoveredNeiItem() {
        if (this.neiHoverCategoryId == null) {
            return;
        }
        ItemStack stack = GuiContainerManager.getStackMouseOver((GuiContainer)this);
        if (stack == null || stack.getItem() == null) {
            this.setAddModeFeedback(Text.tr("\u8bf7\u628a\u9f20\u6807\u60ac\u505c\u5728 NEI \u7269\u54c1\u4e0a\u518d\u6309 N"), true);
            return;
        }
        try {
            ItemKey key = MinecraftItemAdapter.keyOf(stack);
            this.categoryPanel.rememberLabel(key, MinecraftItemAdapter.viewOf(stack).getDisplayName());
            BatchEditResult result = this.categoryPanel.addMembers(this.neiHoverCategoryId,
                    Collections.singletonList(key));
            GuiCategoryTerminal.logLayout("NEI hover result: item=" + key.getRegistryName() + "@" + key.getMetadata()
                    + ", changed=" + result.changed() + ", message=" + result.message);
            if (result.changed()) {
                String target = this.neiHoverCategoryName;
                this.clearNeiHoverMode();
                this.initGui();
                this.setAddModeFeedback(Text.tr("\u5df2\u4ece NEI \u52a0\u5165\u300c") + target + "\u300d", false);
                this.syncCategoryFilter();
            } else {
                this.setAddModeFeedback(result.message, true);
            }
        }
        catch (Throwable error) {
            GuiCategoryTerminal.logLayout("NEI hover result: exception=" + error);
            this.setAddModeFeedback(Text.tr("NEI \u6dfb\u52a0\u5931\u8d25: ") + error.getClass().getSimpleName(), true);
        }
    }

    private void enterIconMode() {
        GenericCategory<?> category = this.categoryPanel.singleNormalNode();
        if (category == null) {
            this.setAddModeFeedback(Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"), true);
            return;
        }
        this.clearAddMode();
        this.clearNeiHoverMode();
        this.iconMode = true;
        this.iconModeCategoryId = category.getId();
        this.iconModeCategoryName = category.getName();
        String target = this.domain == CategoryDomain.FLUID ? Text.tr("\u6d41\u4f53")
                : this.domain == CategoryDomain.ESSENTIA ? Text.tr("\u6e90\u8d28") : Text.tr("\u7269\u54c1");
        this.setAddModeFeedback(Text.tr("\u8bbe\u7f6e\u56fe\u6807: \u62d6\u5165/\u70b9\u51fb") + target + Text.tr(", Esc \u53d6\u6d88"), false);
    }

    private void clearIconMode() {
        this.iconMode = false;
        this.iconModeCategoryId = null;
        this.iconModeCategoryName = null;
    }

    private boolean isIconModeTargetValid() {
        if (!this.iconMode || this.iconModeCategoryId == null) return false;
        GenericCategory<?> category = this.categoryPanel.getNode(this.iconModeCategoryId);
        return category != null && !category.isSystem();
    }

    private boolean setIconFromStack(ItemStack stack) {
        if (!this.isIconModeTargetValid() || stack == null) {
            this.setAddModeFeedback(Text.tr("\u65e0\u6cd5\u4f7f\u7528\u8be5\u6837\u672c"), true);
            return false;
        }
        CategoryIcon icon = this.domain == CategoryDomain.ITEM
                ? CategoryIcon.fromStack(stack)
                : UnifiedStacks.iconFromContainerItem(stack, this.domain);
        return this.setIcon(icon);
    }

    private boolean setIconFromAeStack(appeng.api.storage.data.IAEStack<?> stack) {
        if (!this.isIconModeTargetValid() || stack == null) {
            this.setAddModeFeedback(Text.tr("\u65e0\u6cd5\u4f7f\u7528\u8be5\u6837\u672c"), true);
            return false;
        }
        return this.setIcon(UnifiedStacks.icon(stack));
    }

    private boolean setIcon(CategoryIcon icon) {
        if (!this.isIconModeTargetValid() || icon == null) {
            this.setAddModeFeedback(Text.tr("\u65e0\u6cd5\u4f7f\u7528\u8be5\u6837\u672c"), true);
            return false;
        }
        GuiCategoryTerminal.logLayout("icon sample: category=" + this.iconModeCategoryId
                + ", kind=" + icon.getKind() + ", registry=" + icon.getRegistryName());
        boolean ok = this.categoryPanel.setIcon(this.iconModeCategoryId, icon);
        if (ok) {
            this.setAddModeFeedback(Text.tr("\u5df2\u8bbe\u7f6e\u300c") + this.iconModeCategoryName + Text.tr("\u300d\u7684\u56fe\u6807"), false);
            this.clearIconMode();
        } else {
            this.setAddModeFeedback(Text.tr("\u8bbe\u7f6e\u56fe\u6807\u5931\u8d25"), true);
        }
        return ok;
    }

    private boolean isOverIconSlot(int mouseX, int mouseY) {
        if (this.navigationRect == null) return false;
        int x = this.navigationRect.x + 8;
        int y = this.navigationRect.y + 24;
        return mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
    }

    private int navTreeTop() {
        if (this.navWidth < 140) return CategoryNavigationRenderer.TREE_TOP;
        return this.iconMode ? 46 : 58;
    }

    private void clearAddMode() {
        this.clearIconMode();
        this.addSpace = null;
        this.addModeCategoryId = null;
        this.addModeCategoryName = null;
        this.addModeFeedback = null;
        this.addModeFeedbackError = false;
        this.addModeFeedbackUntil = 0L;
    }

    public List<ItemStack> snapshotTerminalStacks() {
        if (this.nativeCategoryRepo == null) return new ArrayList<ItemStack>();
        try {
            this.nativeCategoryRepo.updateView();
            return CategoryViewFilter.snapshotStacks(this.nativeCategoryRepo);
        } catch (Throwable error) {
            return new ArrayList<ItemStack>();
        }
    }

    private List<ItemView> snapshotCategoryUniverse() {
        if (this.nativeCategoryRepo == null) {
            return new ArrayList<ItemView>();
        }
        try {
            this.nativeCategoryRepo.updateView();
            List<ItemView> list = CategoryViewFilter.snapshot(this.nativeCategoryRepo);
            return list;
        }
        catch (Throwable error) {
            GuiCategoryTerminal.logLayout("category item snapshot failed: " + error);
            ArrayList<ItemView> arrayList = new ArrayList<ItemView>();
            return arrayList;
        }
        finally {
            this.applyNativeCategoryFilter();
        }
    }

    public boolean handleDragNDrop(GuiContainer gui, int mouseX, int mouseY, ItemStack draggedStack, int button) {
        boolean guiMatches = gui == this;
        boolean hit = this.navigationRect != null && this.navigationRect.contains(mouseX, mouseY);
        String selected = this.categoryPanel.getSelectedId();
        String itemDescription = "[null]";
        ItemKey key = null;
        if (draggedStack != null) {
            try {
                key = MinecraftItemAdapter.keyOf(draggedStack);
                itemDescription = key.getRegistryName() + "@" + key.getMetadata();
            }
            catch (Throwable error) {
                itemDescription = String.valueOf(draggedStack.getDisplayName()) + " (key failed: " + error.getClass().getSimpleName() + ")";
            }
        }
        GuiCategoryTerminal.logLayout("NEI drag callback: guiMatches=" + guiMatches + ", item=" + itemDescription + ", mouse=(" + mouseX + "," + mouseY + "), guiLeft=" + this.guiLeft + ", guiTop=" + this.guiTop + ", nav=" + this.navDescription() + ", hit=" + hit + ", selected=" + selected);
        if (!guiMatches) {
            GuiCategoryTerminal.logLayout("NEI drag ignored: callback GUI is not this terminal");
            return super.handleDragNDrop(gui, mouseX, mouseY, draggedStack, button);
        }
        if (this.iconMode) {
            if (!this.isIconModeTargetValid()) {
                this.clearIconMode();
                return super.handleDragNDrop(gui, mouseX, mouseY, draggedStack, button);
            }
            if (this.isOverIconSlot(mouseX, mouseY) && draggedStack != null) {
                this.setIconFromStack(draggedStack);
            } else {
                this.setAddModeFeedback(Text.tr("\u62d6\u653e\u5df2\u53d6\u6d88"), false);
            }
            return true;
        }
        if (draggedStack == null || key == null) {
            GuiCategoryTerminal.logLayout("NEI drag ignored: no readable ItemStack");
            return super.handleDragNDrop(gui, mouseX, mouseY, draggedStack, button);
        }
        if (!hit) {
            GuiCategoryTerminal.logLayout("NEI drag outside navigation; delegating to native handler");
            return super.handleDragNDrop(gui, mouseX, mouseY, draggedStack, button);
        }
        if (domain != CategoryDomain.ITEM) return true;
        if (this.addModeCategoryId != null || this.drawerOpen) {
            GuiCategoryTerminal.logLayout("NEI drag blocked: addMode=" + this.addModeCategoryId + ", drawerOpen=" + this.drawerOpen);
            return true;
        }
        Category category = this.categoryPanel.getStore().get(selected);
        if (category == null || category.isSystem()) {
            this.setAddModeFeedback(Text.tr("\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b\uff0c\u518d\u62d6\u5165\u7269\u54c1"), true);
            GuiCategoryTerminal.logLayout("NEI drag result: system/unknown category, no write");
            return true;
        }
        try {
            BatchEditResult result = this.categoryPanel.addMembers(selected, Collections.singletonList(key));
            GuiCategoryTerminal.logLayout("NEI drag result: changed=" + result.changed() + ", message=" + result.message);
            if (result.changed()) {
                this.setAddModeFeedback(Text.tr("\u5df2\u4ece NEI \u52a0\u5165\u300c") + category.getName() + "\u300d", false);
                this.syncCategoryFilter();
            } else {
                this.setAddModeFeedback(result.message, true);
            }
        }
        catch (Throwable error) {
            GuiCategoryTerminal.logLayout("NEI drag result: exception=" + error);
            this.setAddModeFeedback(Text.tr("\u62d6\u5165\u5931\u8d25: ") + error.getClass().getSimpleName(), true);
        }
        return true;
    }

    private String navDescription() {
        if (this.navigationRect == null) {
            return "[null]";
        }
        return "[" + this.navigationRect.x + "," + this.navigationRect.y + "," + this.navigationRect.width + "," + this.navigationRect.height + "]";
    }

    private void setAddModeFeedback(String message, boolean error) {
        this.addModeFeedback = message;
        this.addModeFeedbackError = error;
        this.addModeFeedbackUntil = System.currentTimeMillis() + 3000L;
    }

    private void addItemToCategory(IAEItemStack stack) {
        if (this.addModeCategoryId == null || stack == null) {
            return;
        }
        try {
            ItemStack itemStack = stack.getItemStack();
            ItemKey key = MinecraftItemAdapter.keyOf(itemStack);
            this.categoryPanel.rememberLabel(key, MinecraftItemAdapter.viewOf(itemStack).getDisplayName());
            BatchEditResult result = this.categoryPanel.addMembers(this.addModeCategoryId,
                    Collections.singletonList(key));
            if (result.changed()) {
                String target = this.addModeCategoryName;
                this.clearAddMode();
                this.addModeFeedback = Text.tr("\u5df2\u52a0\u5165\u300c") + target + "\u300d";
                this.addModeFeedbackError = false;
                this.addModeFeedbackUntil = System.currentTimeMillis() + 3000L;
                this.syncCategoryFilter();
            } else {
                this.addModeFeedback = result.message;
                this.addModeFeedbackError = true;
                this.addModeFeedbackUntil = System.currentTimeMillis() + 3000L;
            }
        }
        catch (Throwable error) {
            this.addModeFeedback = Text.tr("\u6dfb\u52a0\u5931\u8d25: ") + error.getClass().getSimpleName();
            this.addModeFeedbackError = true;
            this.addModeFeedbackUntil = System.currentTimeMillis() + 3000L;
        }
    }

    private boolean isOverMonitorableSlot(int mouseX, int mouseY) {
        if (this.monitorableSlots == null) {
            return false;
        }
        for (VirtualMEMonitorableSlot slot : this.monitorableSlots) {
            if (slot == null || slot instanceof VirtualMEPinSlot) continue;
            int slotX = this.guiLeft + slot.getX();
            int slotY = this.guiTop + slot.getY();
            if (mouseX < slotX || mouseX >= slotX + 16 || mouseY < slotY || mouseY >= slotY + 16) continue;
            return true;
        }
        return false;
    }

    private appeng.api.storage.data.IAEStack<?> virtualStackAt(int mouseX, int mouseY) {
        try {
            VirtualMESlot[] slots = this.monitorableSlots;
            if (slots != null) {
                for (VirtualMESlot slot : slots) {
                    if (slot == null || slot instanceof VirtualMEPinSlot) continue;
                    int slotX = this.guiLeft + slot.getX();
                    int slotY = this.guiTop + slot.getY();
                    if (mouseX >= slotX && mouseX < slotX + 16
                            && mouseY >= slotY && mouseY < slotY + 16) {
                        return slot.getAEStack();
                    }
                }
            }
            slots = this.pinSlots;
            if (slots != null) {
                for (VirtualMESlot slot : slots) {
                    if (slot == null) continue;
                    int slotX = this.guiLeft + slot.getX();
                    int slotY = this.guiTop + slot.getY();
                    if (mouseX >= slotX && mouseX < slotX + 16
                            && mouseY >= slotY && mouseY < slotY + 16) {
                        return slot.getAEStack();
                    }
                }
            }
        } catch (Throwable ignored) {
            // No native slot available.
        }
        return null;
    }

    public void initGui() {
        CategoryIconRenderer.clearCache();
        this.restoreContainerSlotPositions();
        this.xSize = this.getStandardSize();
        this.offsetRepoX = this.nativeBaseOffsetRepoX;
        this.offsetRepoY = this.nativeBaseOffsetRepoY;
        super.initGui();
        this.expanded = false;
        this.navWidth = 0;
        this.navigationRect = null;
        this.layoutNotice = null;
        this.layoutNoticeUntil = 0L;
        this.nativeBodyOffsetX = 0;
        this.hasViewCells = false;
        this.viewCellBaseX = 206;
        this.viewCellBaseY = 8;
        this.viewCellSlots = new Slot[0];
        this.drawerOpen = false;
        this.navTreeScroll = 0;
        this.categoryPanel.closeForResize();
        int nativeGuiLeft = this.guiLeft;
        int nativeGuiTop = this.guiTop;
        int nativeBodyWidth = this.getStandardSize();
        int nativeBodyHeight = this.ySize;
        int perRow = this.readNativePerRow();
        if (perRow != 9) {
            GuiCategoryTerminal.logLayout("native fallback: FULL/dynamic grid perRow=" + perRow);
            return;
        }
        SlotRestrictedInput viewCellZero = this.inventorySlots instanceof ContainerMEMonitorable ? ((ContainerMEMonitorable)this.inventorySlots).getCellViewSlot(0) : null;
        boolean cells = viewCellZero != null;
        int cellBaseX = cells ? viewCellZero.xDisplayPosition : 206;
        int cellBaseY = cells ? viewCellZero.yDisplayPosition : 8;
        SlotRestrictedInput[] realCellSlots = this.inventorySlots instanceof ContainerMEMonitorable ? ((ContainerMEMonitorable)this.inventorySlots).getCellViewSlots() : null;
        this.viewCellSlots = realCellSlots == null ? new Slot[]{} : realCellSlots;
        int requestedNavWidth = navPreference == NavPreference.FULL ? 140 : 48;
        this.hideNeiBookmarks = false;
        TerminalLayout.Input input = new TerminalLayout.Input(this.width, this.height, nativeGuiLeft, nativeGuiTop,
                requestedNavWidth, 48, 36, nativeBodyWidth, nativeBodyHeight, cellBaseX, 18, 90, cellBaseY, 16, cells);
        TerminalLayout.Input collapsedInput = new TerminalLayout.Input(this.width, this.height, nativeGuiLeft, nativeGuiTop,
                48, 48, 36, nativeBodyWidth, nativeBodyHeight, cellBaseX, 18, 90, cellBaseY, 8, cells);
        boolean forceCollapsed = this.neiHoverCategoryId != null || navPreference == NavPreference.COLLAPSED;
        TerminalLayout.Result layout = TerminalLayout.calculate(forceCollapsed ? collapsedInput : input);
        if (!forceCollapsed && layout.mode == TerminalLayout.Mode.NATIVE_FALLBACK) {
            layout = TerminalLayout.calculate(collapsedInput);
            if (layout.mode != TerminalLayout.Mode.NATIVE_FALLBACK) {
                this.layoutNotice = Text.tr("\u5c4f\u5e55\u7a7a\u95f4\u6709\u9650\uff0c\u5df2\u81ea\u52a8\u6298\u53e0\u5206\u7c7b\u680f");
                this.layoutNoticeUntil = System.currentTimeMillis() + 5000L;
            }
        }
        if (layout.mode == TerminalLayout.Mode.NATIVE_FALLBACK) {
            this.expanded = false;
            this.navWidth = 0;
            this.navigationRect = null;
            this.guiLeft = nativeGuiLeft;
            this.guiTop = nativeGuiTop;
            this.xSize = nativeBodyWidth;
            this.ySize = nativeBodyHeight;
            this.layoutNotice = Text.tr("\u5c4f\u5e55\u7a7a\u95f4\u4e0d\u8db3\uff0c\u5206\u7c7b\u680f\u6682\u65f6\u9690\u85cf");
            this.layoutNoticeUntil = System.currentTimeMillis() + 5000L;
            GuiCategoryTerminal.logLayout("native fallback: full-screen width cannot fit collapsed rail");
            return;
        }
        GuiCategoryTerminal.logLayout("full-screen layout mode=" + layout.mode
                + ", shellLeft=" + layout.guiLeft + ", shellRight=" + (layout.guiLeft + layout.totalWidth));
        int nativeOffsetRepoX = this.offsetRepoX;
        int nativeOffsetRepoY = this.offsetRepoY;
        GuiScrollbar scrollbar = this.getScrollBar();
        int nativeScrollbarBaseX = scrollbar == null ? 175 : scrollbar.getLeft();
        TerminalCoordinateMap.NativeMetrics metrics = new TerminalCoordinateMap.NativeMetrics(nativeGuiLeft, nativeGuiTop, nativeOffsetRepoX, nativeOffsetRepoY, cellBaseX, cellBaseY, nativeScrollbarBaseX);
        TerminalCoordinateMap.Mapped mapped = TerminalCoordinateMap.map(layout, metrics);
        this.expanded = true;
        this.navigationRect = layout.navRect;
        this.navWidth = layout.navRect.width;
        this.nativeBodyOffsetX = layout.nativeBodyOffsetX;
        this.hasViewCells = cells;
        this.viewCellBaseX = cellBaseX;
        this.viewCellBaseY = cellBaseY;
        for (Object value : this.inventorySlots.inventorySlots) {
            if (!(value instanceof Slot)) continue;
            Slot slot = (Slot)value;
            slot.xDisplayPosition = TerminalCoordinateMap.slotDisplayX(slot.xDisplayPosition, this.nativeBodyOffsetX);
            slot.yDisplayPosition = TerminalCoordinateMap.slotDisplayY(slot.yDisplayPosition);
        }
        GuiCategoryTerminal.shiftVirtualSlots((VirtualMESlot[])this.pinSlots, this.nativeBodyOffsetX);
        GuiCategoryTerminal.shiftVirtualSlots((VirtualMESlot[])this.monitorableSlots, this.nativeBodyOffsetX);
        int screenShiftX = mapped.nativeScreenLeft - nativeGuiLeft;
        for (Object value : this.buttonList) {
            if (!(value instanceof GuiButton)) continue;
            ((GuiButton)value).xPosition += screenShiftX;
        }
        this.searchField.x = mapped.searchFieldScreenX;
        this.searchField.y = mapped.searchFieldScreenY;
        this.offsetRepoX = nativeOffsetRepoX + this.nativeBodyOffsetX;
        if (scrollbar != null) {
            scrollbar.setLeft(TerminalCoordinateMap.scrollbarInExpandedGui(layout, metrics));
        }
        this.guiLeft = layout.guiLeft;
        this.guiTop = layout.guiTop;
        this.xSize = layout.totalWidth;
        this.ySize = layout.totalHeight;
        GuiCategoryTerminal.logLayout("active mode=" + (Object)((Object)layout.mode) + ", guiLeft=" + this.guiLeft + ", bodyX=" + layout.nativeBodyRect.x + ", bodyOffset=" + this.nativeBodyOffsetX + ", width=" + this.xSize + ", viewCells=" + cells);
    }

    public void drawBG(int offsetX, int offsetY, int mouseX, int mouseY) {
        if (!this.expanded) {
            super.drawBG(offsetX, offsetY, mouseX, mouseY);
            return;
        }
        int bodyX = offsetX + this.nativeBodyOffsetX;
        super.drawBG(bodyX, offsetY, mouseX, mouseY);
        this.drawNavigationShell(offsetX, offsetY);
    }

    private void drawNavigationShell(int offsetX, int offsetY) {
        CategoryNavigationRenderer.drawShell(this.fontRendererObj, offsetX, offsetY, this.navWidth, this.ySize);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void drawFG(int offsetX, int offsetY, int mouseX, int mouseY) {
        if (!this.expanded) {
            super.drawFG(offsetX, offsetY, mouseX, mouseY);
            return;
        }
        GuiCategoryTerminal.shiftVirtualSlots((VirtualMESlot[])this.pinSlots, -this.nativeBodyOffsetX);
        GL11.glPushMatrix();
        GL11.glTranslatef((float)this.nativeBodyOffsetX, (float)0.0f, (float)0.0f);
        try {
            super.drawFG(offsetX, offsetY, mouseX, mouseY);
        }
        finally {
            GL11.glPopMatrix();
            GuiCategoryTerminal.shiftVirtualSlots((VirtualMESlot[])this.pinSlots, this.nativeBodyOffsetX);
        }
        this.drawNavigationText();
    }

    public boolean isDrawerOpen() {
        return this.drawerOpen;
    }

    public void handleCategoryKey(char typedChar, int keyCode) {
        this.categoryPanel.keyTyped(typedChar, keyCode);
        this.drawerOpen = this.categoryPanel.isOpen();
    }

    public void renderToolTip(ItemStack stack, int mouseX, int mouseY) {
        if (this.drawerOpen || this.neiHoverCategoryId != null || this.addModeCategoryId != null) {
            return;
        }
        super.renderToolTip(stack, mouseX, mouseY);
    }

    public void drawTooltip(int x, int y, String[] lines) {
        if (this.drawerOpen || this.neiHoverCategoryId != null || this.addModeCategoryId != null) {
            return;
        }
        super.drawTooltip(x, y, lines);
    }

    public void drawTooltip(int x, int y, String message) {
        if (this.drawerOpen || this.neiHoverCategoryId != null || this.addModeCategoryId != null) {
            return;
        }
        super.drawTooltip(x, y, message);
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.syncCategoryFilter();
        this.consumeNativeViewUpdate();
        this.applyNativeCategoryFilter();
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.applyNativeCategoryFilter();
        if (this.iconMode && this.isOverIconSlot(mouseX, mouseY)) {
            ArrayList<String> lines = new ArrayList<String>();
            lines.add(Text.tr("\u5206\u7c7b\u56fe\u6807"));
            lines.add(Text.tr("\u9f20\u6807\u62ff\u7740\u7269\u54c1\u65f6\u5de6\u952e\u70b9\u51fb\u8bbe\u7f6e"));
            lines.add(Text.tr("NEI \u62d6\u5165\u6216\u5de6\u952e\u70b9\u51fb\u53d6\u6837"));
            lines.add(Text.tr("\u7a7a\u624b\u53f3\u952e\u6e05\u9664\u56fe\u6807"));
            lines.add(Text.tr("\u76ee\u6807: ") + (this.iconModeCategoryName == null ? "?" : this.iconModeCategoryName));
            this.drawHoveringText(lines, mouseX, mouseY, this.fontRendererObj);
        }
    }

    private void consumeNativeViewUpdate() {
        if (this.nativeCategoryRepo == null || NATIVE_NEEDS_VIEW_UPDATE_FIELD == null) {
            return;
        }
        try {
            if (!NATIVE_NEEDS_VIEW_UPDATE_FIELD.getBoolean((Object)this)) {
                return;
            }
            NATIVE_NEEDS_VIEW_UPDATE_FIELD.setBoolean((Object)this, false);
            this.nativeCategoryRepo.updateViewIfChanged();
            this.applyNativeCategoryFilter();
        }
        catch (Throwable error) {
            GuiCategoryTerminal.logLayout("category filter view-update consume failed: " + error);
        }
    }

    // Read AE2's actual enable bits. This covers server sync as well as local button presses.
    private int nativeMask() {
        if (typeFilters == null) return DomainSwitch.bit(CategoryDomain.ITEM);
        int enabled = 0;
        for (IAEStackType<?> type : AEStackTypeRegistry.getAllTypes()) {
            if (typeFilters.isEnabled(type)) enabled |= DomainSwitch.bit(UnifiedStacks.domain(type));
        }
        return enabled;
    }

    private void syncCategoryFilter() {
        // The manager uses the same panel while it is open. Do not let the
        // parent terminal's current domain overwrite the manager's tab.
        if (this.categoryPanel.isOpen()) return;
        int mask = nativeMask();
        CategoryDomain next = domainSwitch.update(mask);
        CategoryGroup space = CategoryClientStorage.get().getCurrentGroup();
        if (this.iconMode && (this.navWidth < 140 || !this.isIconModeTargetValid())) this.clearIconMode();
        boolean changed = next != domain || space != filteredSpace;
        if (changed) {
            if (next != domain || (addSpace != null && addSpace != space)) {
                clearAddMode();
                clearIconMode();
            }
            if (next != domain || filteredSpace != null) clearNeiHoverMode();
            domain = next;
            categoryPanel.setDomain(domain);
            categoryFilterCache.invalidate();
            navTreeScroll = 0;
        }
        // Keep the tree bound to the terminal domain even when the native
        // ItemRepo filter cannot be installed on a particular AE2 build.
        if (nativeCategoryRepo == null) return;
        boolean picking = addModeCategoryId != null;
        List<String> ids = picking ? java.util.Collections.singletonList(CategoryStore.SYSTEM_ALL)
                : new ArrayList<String>(categoryPanel.getSelectedIds());
        boolean intersection = !picking && categoryPanel.isIntersection();
        boolean all = ids.isEmpty() || (ids.size() == 1 && ids.contains(CategoryStore.SYSTEM_ALL));
        CategoryFilterPredicate predicate = domain == CategoryDomain.ITEM && !all
                ? categoryFilterCache.get(space.getItem(), ids, intersection) : null;
        long revision = domain == CategoryDomain.FLUID ? space.getFluid().getRevision()
                : domain == CategoryDomain.ESSENTIA ? space.getEssentia().getRevision() : space.getItem().getRevision();
        if (changed || enabledMask != mask || !ids.equals(filteredIds)
                || intersection != filteredIntersection || revision != filteredRevision
                || predicate != appliedCategoryFilter || picking != adding) {
            filteredSpace = space;
            filteredIds = ids;
            filteredIntersection = intersection;
            filteredRevision = revision;
            enabledMask = mask;
            appliedCategoryFilter = predicate;
            adding = picking;
            nativeKeys.clear();
            nativeCategoryRepo.updateView();
            if (getScrollBar() != null) getScrollBar().setCurrentScroll(0);
        }
        applyNativeCategoryFilter();
    }

    /**
     * Manual domain switch used by the rail tabs and the collapsed-domain
     * button. It also updates AE2's native type filters so the resource list
     * shown behind the category rail matches the selected domain.
     */
    private void selectDomain(CategoryDomain target) {
        if (target == null) return;
        boolean changed = target != this.domain;
        if (changed) {
            this.clearAddMode();
            this.clearNeiHoverMode();
            this.clearIconMode();
            this.navTreeScroll = 0;
        }
        this.domain = target;
        this.categoryPanel.setDomain(target);
        this.categoryPanel.selectCategory(CategoryStore.SYSTEM_ALL);
        this.categoryFilterCache.invalidate();
        this.applyDomainToNativeFilters(target);
        this.syncCategoryFilter();
    }

    private void cycleCollapsedDomain(boolean forward) {
        CategoryDomain next;
        if (forward) {
            next = this.domain == CategoryDomain.ITEM ? CategoryDomain.FLUID
                    : this.domain == CategoryDomain.FLUID ? CategoryDomain.ESSENTIA : CategoryDomain.ITEM;
        } else {
            next = this.domain == CategoryDomain.ITEM ? CategoryDomain.ESSENTIA
                    : this.domain == CategoryDomain.ESSENTIA ? CategoryDomain.FLUID : CategoryDomain.ITEM;
        }
        this.selectDomain(next);
    }

    private void applyDomainToNativeFilters(CategoryDomain target) {
        if (this.typeFilters == null) {
            GuiCategoryTerminal.logLayout("domain switch: native type filter unavailable");
            return;
        }
        for (IAEStackType<?> type : AEStackTypeRegistry.getAllTypes()) {
            this.typeFilters.setEnabled(type, UnifiedStacks.domain(type) == target);
        }
        try {
            this.updateTypeFilters(this.typeFilters.getFiltersMap());
            appeng.core.sync.network.NetworkHandler.instance.sendToServer(
                    new appeng.core.sync.packets.PacketMonitorableTypeFilter(
                            this.typeFilters.getImmutableFilters(), this.inventorySlots.windowId));
        } catch (Throwable error) {
            GuiCategoryTerminal.logLayout("domain switch filter sync failed: " + error);
        }
    }

    public void openResourceLookup(CategoryDomain lookupDomain, CategoryKey key, String label) {
        this.openResourceLookup(lookupDomain, key, label, this);
    }

    public void openResourceLookup(CategoryDomain lookupDomain, CategoryKey key, String label,
            net.minecraft.client.gui.GuiScreen returnScreen) {
        if (key == null) return;
        this.openingCategoryScreen = true;
        try {
            this.categoryPanel.setDomain(lookupDomain);
            this.mc.displayGuiScreen(new GuiResourceLookupScreen(returnScreen == null ? this : returnScreen,
                    this.categoryPanel, lookupDomain, key, label));
        } finally {
            this.openingCategoryScreen = false;
        }
    }

    public void openResourceLookup(CategoryDomain lookupDomain, List<CategoryKey> keys, List<String> labels,
            net.minecraft.client.gui.GuiScreen returnScreen) {
        if (keys == null || keys.isEmpty()) return;
        this.openingCategoryScreen = true;
        try {
            this.categoryPanel.setDomain(lookupDomain);
            this.mc.displayGuiScreen(new GuiResourceLookupScreen(returnScreen == null ? this : returnScreen,
                    this.categoryPanel, lookupDomain, keys, labels));
        } finally {
            this.openingCategoryScreen = false;
        }
    }

    private CategoryKey resourceKey(IAEStack<?> stack) {
        CategoryKey key = nativeKeys.get(stack);
        if (key == null) {
            key = UnifiedStacks.key(stack);
            if (key != null) {
                if (nativeKeys.size() >= 16384) nativeKeys.clear();
                nativeKeys.put(stack, key);
                categoryPanel.rememberLabel(key, UnifiedStacks.label(stack));
            }
        }
        return key;
    }

    private boolean visibleStack(IAEStack<?> stack) {
        try {
            CategoryDomain actual = UnifiedStacks.domain(stack.getStackType());
            if (actual == null) return !adding;
            if (actual != domain) return false;
            if (adding) return true;
            if (actual == CategoryDomain.ITEM) {
                return !(stack instanceof IAEItemStack) || appliedCategoryFilter == null ||
                        appliedCategoryFilter.accepts(MinecraftItemAdapter.viewOf(((IAEItemStack) stack).getItemStack()));
            }
            CategoryKey key = resourceKey(stack);
            return key == null || DomainMembership.acceptsSelection(filteredSpace, filteredIds,
                    filteredIntersection, key);
        } catch (RuntimeException | LinkageError unreadable) {
            return !adding;
        }
    }

    private void applyNativeCategoryFilter() {
        if (nativeCategoryRepo == null || filteredSpace == null) return;
        // Even the "all" view is domain-scoped: item categories must not show
        // fluids or essentia that happen to be enabled in AE2's type filters.
        CategoryViewFilter.retain(nativeCategoryRepo, this::visibleStack);
    }

    private void addResource(IAEStack<?> stack) {
        if (stack == null || addSpace == null || addSpace != CategoryClientStorage.get().getCurrentGroup()) return;
        CategoryDomain actualDomain = UnifiedStacks.domain(stack.getStackType());
        if (actualDomain != domain) {
            String currentName = domain == CategoryDomain.FLUID ? Text.tr("\u6d41\u4f53")
                    : domain == CategoryDomain.ESSENTIA ? Text.tr("\u6e90\u8d28") : Text.tr("\u7269\u54c1");
            String actualName = actualDomain == CategoryDomain.FLUID ? Text.tr("\u6d41\u4f53")
                    : actualDomain == CategoryDomain.ESSENTIA ? Text.tr("\u6e90\u8d28") : Text.tr("\u7269\u54c1");
            this.setAddModeFeedback(Text.tr("\u5f53\u524d\u662f") + currentName + Text.tr("\u57df\uff0c\u4e0d\u80fd\u6dfb\u52a0")
                    + actualName, true);
            return;
        }
        if (domain == CategoryDomain.ITEM && stack instanceof IAEItemStack) {
            addItemToCategory((IAEItemStack)stack);
            return;
        }
        CategoryKey key = resourceKey(stack);
        if (key == null || domain == CategoryDomain.ITEM) return;
        String label = UnifiedStacks.label(stack);
        if (label != null) this.categoryPanel.rememberLabel(key, label);
        BatchEditResult result = this.categoryPanel.addDomainMember(domain, this.addModeCategoryId, key);
        if (result.changed()) {
            String target = addModeCategoryName;
            clearAddMode();
            categoryPanel.requestItemRefresh();
            setAddModeFeedback(Text.tr("已加入「") + target + "」", false);
            syncCategoryFilter();
        } else {
            setAddModeFeedback(result.failed > 0 ? Text.tr("保存失败") : Text.tr("已在此分类中"), true);
        }
    }

    public VisiblityData modifyVisiblity(GuiContainer gui, VisiblityData data) {
        if (this.drawerOpen) {
            data.showNEI = false;
            data.showItemPanel = false;
            data.showBookmarkPanel = false;
            data.showItemSection = false;
            data.showSearchSection = false;
            data.showWidgets = false;
        }
        if (this.hideNeiBookmarks) {
            data.showBookmarkPanel = false;
        }
        return data;
    }

    protected boolean handleVirtualSlotClick(VirtualMESlot virtualSlot, int mouseButton) {
        if (this.iconMode) {
            if (mouseButton == 0 && this.isIconModeTargetValid() && virtualSlot != null
                    && !(virtualSlot instanceof VirtualMEPinSlot)
                    && virtualSlot instanceof VirtualMEMonitorableSlot) {
                IAEStack<?> stack = virtualSlot.getAEStack();
                if (!this.setIconFromAeStack(stack)) {
                    this.setAddModeFeedback(Text.tr("\u8bf7\u70b9\u51fb\u5f53\u524d\u57df\u7684\u6837\u672c\u56fe\u6807"), true);
                }

            }
            return true;
        }
        if (this.addModeCategoryId != null) {
            if (mouseButton == 0 && !(virtualSlot instanceof VirtualMEPinSlot)
                    && virtualSlot instanceof VirtualMEMonitorableSlot) addResource(virtualSlot.getAEStack());
            return true;
        }
        return super.handleVirtualSlotClick(virtualSlot, mouseButton);
    }

    protected void handleMouseClick(net.minecraft.inventory.Slot slot, int slotId, int clickedButton, int clickType) {
        if (this.iconMode) {
            boolean normalLeft = clickedButton == 0 && clickType == 0
                    && !org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT)
                    && !org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT);
            if (normalLeft && this.isIconModeTargetValid() && slot != null && slot.getHasStack()) {
                this.setIconFromStack(slot.getStack());
            } else if (normalLeft) {
                this.setAddModeFeedback(Text.tr("\u8bf7\u70b9\u51fb\u80cc\u5305\u6216\u7ec8\u7aef\u4e2d\u7684\u7269\u54c1"), true);
            }
            return;
        }
        super.handleMouseClick(slot, slotId, clickedButton, clickType);
    }

    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (this.handleNavigationClick(mouseX, mouseY, button)) return;
        if (this.neiHoverCategoryId != null) {
            return;
        }
        if (this.addModeCategoryId != null) {
            if (this.isOverSearchField(mouseX, mouseY)) {
                super.mouseClicked(mouseX, mouseY, button);
                return;
            }
            if (this.isOverMonitorableSlot(mouseX, mouseY)) {
                super.mouseClicked(mouseX, mouseY, button);
            }
            return;
        }
        if (this.iconMode && button == 0 && !this.isInNavigation(mouseX, mouseY)) {
            appeng.api.storage.data.IAEStack<?> stack = this.virtualStackAt(mouseX, mouseY);
            if (stack != null) {
                this.setIconFromAeStack(stack);
                return;
            }
        }
        if (this.iconMode && this.expanded && this.isOverIconSlot(mouseX, mouseY)) {
            ItemStack carried = this.mc.thePlayer == null ? null : this.mc.thePlayer.inventory.getItemStack();
            if (button == 0 && carried != null) {
                this.setIconFromStack(carried);
            } else if (button == 1 && carried == null) {
                if (this.isIconModeTargetValid()) {
                    if (this.categoryPanel.clearIcon(this.iconModeCategoryId)) {
                        this.setAddModeFeedback(Text.tr("\u5df2\u6e05\u9664\u56fe\u6807"), false);
                        this.clearIconMode();
                    }
                }
            }
            return;
        }
        if (this.iconMode) {
            ItemStack neiStack = GuiContainerManager.getStackMouseOver((GuiContainer)this);
            if (neiStack != null && neiStack.getItem() != null) {
                this.setIconFromStack(neiStack);
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    /** Navigation clicks must work in add/NEI modes just like the overlay terminals. */
    private boolean handleNavigationClick(int mouseX, int mouseY, int button) {
        if (!(this.expanded && this.isInNavigation(mouseX, mouseY))) return false;
        CategoryPanel.Row row;
        int localX = mouseX - this.guiLeft;
        int localY = mouseY - this.guiTop;
        if (this.navWidth < 140 && (button == 0 || button == 1)
                && CategoryNavigationRenderer.isOverCollapsedDomainCycle(mouseX, mouseY,
                        this.guiLeft, this.guiTop)) {
            this.cycleCollapsedDomain(button == 0);
            return true;
        }
        if (this.navWidth >= 140 && !this.iconMode && button == 0) {
            CategoryDomain target = CategoryNavigationRenderer.domainAt(mouseX, mouseY,
                    this.guiLeft, this.guiTop + 16, this.navWidth);
            if (target != null) {
                this.selectDomain(target);
                return true;
            }
        }
        if (this.navWidth >= 140 && this.isOverIconModeButton(localX, localY)) {
            if (this.iconMode) this.clearIconMode();
            else this.enterIconMode();
            return true;
        }
        if (this.isOverNavTopButton(localX, localY)) {
            this.cycleNavPreference();
            return true;
        }
        if (this.navWidth >= 140 && localX >= 24 && localX < this.navWidth - 20
                && localY >= 5 && localY < 19) {
            this.clearIconMode();
            this.openGroupSelector(this);
            return true;
        }
        if (this.navWidth < 140 && (row = this.navTreeRowAt(localX, localY)) != null) {
            if (row.favoriteHeader) {
                this.categoryPanel.toggleFavoritesCollapsed();
            } else if (row.category != null) {
                this.categoryPanel.selectCategory(row.category.getId());
            }
            return true;
        }
        if (this.isOverDrawerButton(localX, localY) || this.isOverManageButton(localX, localY)) {
            this.clearIconMode();
            this.openCategoryManager();
            return true;
        }
        if (this.navWidth >= 140 && (row = this.navTreeRowAt(localX, localY)) != null) {
            if (row.favoriteHeader) {
                this.categoryPanel.toggleFavoritesCollapsed();
            } else if (row.category == null) {
                // Ignore synthetic rows.
            } else if (localX <= 26 && row.hasChildren) {
                this.categoryPanel.toggleExpanded(row.category.getId());
            } else {
                if (this.iconMode) this.clearIconMode();
                this.categoryPanel.selectCategory(row.category.getId());
            }
        }
        return true;
    }

    protected void keyTyped(char typedChar, int keyCode) {
        if (this.neiHoverCategoryId != null) {
            if (keyCode == 1) {
                this.clearNeiHoverMode();
                this.clearAddMode();
                this.initGui();
            } else if (keyCode == 49) {
                this.addHoveredNeiItem();
            } else if (keyCode == 30) {
                this.openNeiAttributeEditor();
            }
            return;
        }
        if (this.iconMode && keyCode == 1) {
            this.clearIconMode();
            this.setAddModeFeedback(Text.tr("\u5df2\u53d6\u6d88\u56fe\u6807\u8bbe\u7f6e"), false);
            return;
        }
        if (this.addModeCategoryId != null) {
            if (keyCode == 1) {
                this.clearAddMode();
            } else {
                super.keyTyped(typedChar, keyCode);
                this.applyNativeCategoryFilter();
            }
            return;
        }
        if (this.expanded && this.drawerOpen) {
            this.categoryPanel.keyTyped(typedChar, keyCode);
            this.drawerOpen = this.categoryPanel.isOpen();
            return;
        }
        super.keyTyped(typedChar, keyCode);
        this.applyNativeCategoryFilter();
    }

    protected boolean mouseWheelEvent(int mouseX, int mouseY, int wheel) {
        if (this.expanded && this.drawerOpen) {
            this.categoryPanel.mouseWheel(wheel);
            return true;
        }
        if (this.expanded && this.isInNavigation(mouseX, mouseY)) {
            this.navTreeScroll -= wheel;
            int visible = Math.max(1, (this.ySize - this.navTreeTop() - 36) / 18);
            int max = Math.max(0, (this.navWidth < 140
                    ? this.categoryPanel.getRailRows().size()
                    : this.categoryPanel.getTreeRows().size()) - visible);
            if (this.navTreeScroll < 0) {
                this.navTreeScroll = 0;
            } else if (this.navTreeScroll > max) {
                this.navTreeScroll = max;
            }
            return true;
        }
        return super.mouseWheelEvent(mouseX, mouseY, wheel);
    }

    public void onGuiClosed() {
        if (this.openingCategoryScreen) {
            return;
        }
        this.clearAddMode();
        this.clearNeiHoverMode();
        this.categoryPanel.saveQuietly();
        super.onGuiClosed();
    }

    public void openGroupSelector(GuiScreen returnScreen) {
        if (this.openingCategoryScreen) {
            return;
        }
        this.openingCategoryScreen = true;
        try {
            this.mc.displayGuiScreen((GuiScreen)new GuiGroupSelectScreen(returnScreen));
        }
        catch (Throwable error) {
            GuiCategoryTerminal.logLayout("failed to open group selector: " + error);
        }
        finally {
            this.openingCategoryScreen = false;
        }
    }

    public void openCategoryManager() {
        if (this.openingCategoryScreen) {
            return;
        }
        syncCategoryFilter();
        if (domain != CategoryDomain.ITEM && nativeCategoryRepo != null) {
            nativeCategoryRepo.updateView();
            CategoryViewFilter.retain(nativeCategoryRepo, stack -> {
                if (UnifiedStacks.domain(stack.getStackType()) == domain) resourceKey(stack);
                return true;
            });
            applyNativeCategoryFilter();
        }
        this.categoryPanel.open();
        this.drawerOpen = false;
        this.openingCategoryScreen = true;
        try {
            this.mc.displayGuiScreen((GuiScreen)new GuiCategoryManagerScreen(this, this.categoryPanel));
            GuiCategoryTerminal.logLayout("dedicated category manager opened");
        }
        catch (Throwable error) {
            GuiCategoryTerminal.logLayout("failed to open category manager: " + error);
            this.categoryPanel.closeForResize();
        }
        finally {
            this.openingCategoryScreen = false;
        }
    }

    private void drawShell(int offsetX, int offsetY, int bodyX, int bodyWidth) {
        Ae2NativeTheme.panel(offsetX, offsetY, this.xSize, this.ySize);
        Ae2NativeTheme.panel(offsetX, offsetY, this.navWidth + 36, this.ySize);
        Ae2NativeTheme.header(offsetX + 4, offsetY + 4, this.navWidth - 8, 20);
        Ae2NativeTheme.panel(bodyX, offsetY, bodyWidth, this.ySize);
        Ae2NativeTheme.header(bodyX + 4, offsetY + 4, bodyWidth - 8, 16);
        Ae2NativeTheme.panel(bodyX + 4, offsetY + 18, bodyWidth - 8, Math.max(0, this.ySize - 96 - 18));
        int playerTop = offsetY + this.ySize - 96;
        Ae2NativeTheme.panel(bodyX + 4, playerTop, bodyWidth - 8, 92);
        Ae2NativeTheme.header(bodyX + 4, playerTop + 1, bodyWidth - 8, 14);
        if (this.hasViewCells) {
            int cellX = bodyX + this.viewCellBaseX;
            int cellY = offsetY + this.viewCellBaseY;
            Ae2NativeTheme.panel(cellX - 4, cellY - 4, 26, 98);
            for (int i = 0; i < 5; ++i) {
                Ae2NativeTheme.slot(cellX, cellY + i * 18);
            }
        }
    }

    private void drawSlotSockets(int offsetX, int offsetY) {
        this.drawVirtualSockets((VirtualMESlot[])this.pinSlots, offsetX, offsetY);
        this.drawVirtualSockets((VirtualMESlot[])this.monitorableSlots, offsetX, offsetY);
        for (Object value : this.inventorySlots.inventorySlots) {
            Slot slot;
            if (!(value instanceof Slot) || this.isViewCellSlot(slot = (Slot)value)) continue;
            Ae2NativeTheme.slot(offsetX + slot.xDisplayPosition, offsetY + slot.yDisplayPosition);
        }
    }

    private void drawVirtualSockets(VirtualMESlot[] slots, int offsetX, int offsetY) {
        if (slots == null) {
            return;
        }
        for (VirtualMESlot slot : slots) {
            if (slot == null) continue;
            Ae2NativeTheme.slot(offsetX + slot.getX(), offsetY + slot.getY());
        }
    }

    private boolean isViewCellSlot(Slot candidate) {
        for (Slot cell : this.viewCellSlots) {
            if (cell != candidate) continue;
            return true;
        }
        return false;
    }

    private void drawButtonFrames() {
        for (Object value : this.buttonList) {
            if (!(value instanceof GuiButton)) continue;
            GuiButton button = (GuiButton)value;
            Ae2NativeTheme.buttonFrame(button.xPosition, button.yPosition, button.width, button.height);
        }
    }

    private void drawScrollbarFrame() {
        GuiScrollbar scrollbar = this.getScrollBar();
        if (scrollbar == null || scrollbar.getHeight() <= 0) {
            return;
        }
        Ae2NativeTheme.scrollbarFrame(this.guiLeft + scrollbar.getLeft(), this.guiTop + scrollbar.getTop(), scrollbar.getWidth(), scrollbar.getHeight());
    }

    private void drawSearchField() {
        if (!this.searchField.isVisible()) {
            return;
        }
        int x = this.searchField.x;
        int y = this.searchField.y;
        int width = this.searchField.w;
        int height = this.searchField.h;
        if (this.searchField.isFocused()) {
            Ae2NativeTheme.focusInset(x - 2, y - 2, width + 4, height + 4);
        } else {
            Ae2NativeTheme.inset(x - 2, y - 2, width + 4, height + 4);
        }
        this.searchField.drawTextBox();
    }

    private void drawTerminalLabels() {
        int bodyLocalX = this.nativeBodyOffsetX;
        Ae2NativeTheme.header(bodyLocalX + 2, 2, 72, 16);
        this.fontRendererObj.drawString(Text.tr("\u7ec8\u7aef"), bodyLocalX + 8, 6, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.header(bodyLocalX + 2, this.ySize - 94, 78, 14);
        this.fontRendererObj.drawString(Text.tr("\u73a9\u5bb6\u7269\u54c1\u680f"), bodyLocalX + 8, this.ySize - 93, Ae2NativeTheme.TEXT);
    }

    private void drawNavigationText() {
        if (this.navWidth <= 0) {
            return;
        }
        if (this.navWidth < 140) {
            this.drawNavTopButton(true);
            CategoryNavigationRenderer.drawCollapsedDomainCycle(this.fontRendererObj, 0, 0, this.domain, false);
            this.drawCollapsedTree();
            int railButtonY = this.ySize - 30;
            int railButtonW = this.navWidth - 16;
            Ae2NativeTheme.buttonFrame(8, railButtonY, railButtonW, 18);
            Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u7ba1\u7406"), 8, railButtonY, railButtonW, 18, Ae2NativeTheme.TEXT);
            return;
        }
        Ae2NativeTheme.cubeIcon(8, 8, 10, false);
        String groupTitle = Text.tr("\u5206\u7c7b \u00b7 ") + Text.groupName(CategoryClientStorage.get().getCurrentGroupName());
        if (domain != CategoryDomain.ITEM) groupTitle = (domain == CategoryDomain.FLUID ? Text.tr("流体") : Text.tr("源质"))
                + " · " + Text.groupName(CategoryClientStorage.get().getCurrentGroupName());
        groupTitle = this.fontRendererObj.trimStringToWidth(groupTitle, this.navWidth - 54);
        this.fontRendererObj.drawString(groupTitle, 24, 9, Ae2NativeTheme.TEXT);
        this.drawNavTopButton(false);
        String hint = "";
        int hintColor = Ae2NativeTheme.TEXT;
        if (this.neiHoverCategoryId != null) {
            hint = Text.tr("NEI添加: ") + this.neiHoverCategoryName + Text.tr(" (N 加入)");
        } else if (this.addModeCategoryId != null) {
            hint = Text.tr("物品添加: ") + this.addModeCategoryName;
        }
        if (this.layoutNotice != null && System.currentTimeMillis() < this.layoutNoticeUntil) {
            hint = this.layoutNotice;
            hintColor = Ae2NativeTheme.TEXT;
        }
        hint = this.fontRendererObj.trimStringToWidth(hint, this.navWidth - 12);
        if (this.addModeFeedback != null && System.currentTimeMillis() < this.addModeFeedbackUntil) {
            hint = this.fontRendererObj.trimStringToWidth(this.addModeFeedback, this.navWidth - 12);
            hintColor = this.addModeFeedbackError ? -34953 : Ae2NativeTheme.TEXT;
        }
        if (!this.iconMode) {
            this.fontRendererObj.drawString(hint, 10, 21, hintColor);
            CategoryNavigationRenderer.drawDomainTabs(this.fontRendererObj, 0, 16, this.navWidth, this.domain);
        }
        if (this.iconMode) {
            Ae2NativeTheme.inset(8, 24, 18, 18);
            GenericCategory<?> target = this.iconModeCategoryId == null ? null
                    : this.categoryPanel.getNode(this.iconModeCategoryId);
            if (target != null && target.getIcon() != null) {
                CategoryIconRenderer.render(this.fontRendererObj, target.getIcon(), 9, 25, 16);
            }
            String title = this.iconModeCategoryName == null ? Text.tr("\u56fe\u6807") : Text.tr("\u56fe\u6807: ") + this.iconModeCategoryName;
            this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(title, this.navWidth - 38),
                    29, 29, Ae2NativeTheme.TEXT);
        }
        this.drawNavigationTree();
        int buttonY = this.ySize - 30;
        if (this.navWidth >= 140) {
            int bw = (this.navWidth - 24) / 2;
            Ae2NativeTheme.buttonFrame(8, buttonY, bw, 18);
            Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u8bbe\u7f6e\u56fe\u6807"), 8, buttonY, bw, 18, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.buttonFrame(14 + bw, buttonY, bw, 18);
            Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u7ba1\u7406"), 14 + bw, buttonY, bw, 18, Ae2NativeTheme.TEXT);
        } else {
            Ae2NativeTheme.buttonFrame(8, buttonY, this.navWidth - 16, 18);
            Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u7ba1\u7406"), 8, buttonY, this.navWidth - 16, 18, Ae2NativeTheme.TEXT);
        }
    }

    private void drawNavTopButton(boolean expand) {
        int x = this.navWidth - 22;
        int y = 5;
        Ae2NativeTheme.buttonFrame(x, y, 14, 12);
        Ae2NativeTheme.centerText(this.fontRendererObj, expand ? ">" : "<", x, y, 14, 12, Ae2NativeTheme.TEXT);
    }

    private void drawNavigationTree() {
        this.navTreeScroll = CategoryNavigationRenderer.drawTree(this.fontRendererObj, this.categoryPanel,
                0, 0, this.navWidth, this.ySize, this.navTreeTop(), this.navTreeScroll, false);
    }

    /** Compact scrollable category rail for the collapsed navigation bar. */
    private void drawCollapsedTree() {
        this.navTreeScroll = CategoryNavigationRenderer.drawTree(this.fontRendererObj, this.categoryPanel,
                0, 0, this.navWidth, this.ySize, CategoryNavigationRenderer.TREE_TOP, this.navTreeScroll, true);
    }

    private boolean isOverNavTopButton(int localX, int localY) {
        int x = this.navWidth - 22;
        return localX >= x && localX < x + 14 && localY >= 5 && localY < 17;
    }

    private CategoryPanel.Row navTreeRowAt(int localX, int localY) {
        int top = this.navTreeTop();
        if (localY < top || localY >= this.ySize - 36) {
            return null;
        }
        List<CategoryPanel.Row> rows = this.navWidth < 140
                ? this.categoryPanel.getRailRows() : this.categoryPanel.getTreeRows();
        int visible = Math.max(1, (this.ySize - top - 36) / 18);
        int index = this.navTreeScroll + (localY - top) / 18;
        if (index < 0 || index >= rows.size() || index >= this.navTreeScroll + visible) {
            return null;
        }
        return rows.get(index);
    }

    private void cycleNavPreference() {
        this.clearIconMode();
        boolean wasCollapsed = this.navWidth < 140;
        if (wasCollapsed) {
            navPreference = NavPreference.FULL;
            GuiCategoryTerminal.logLayout("navigation click: collapsed -> FULL");
        } else {
            navPreference = NavPreference.COLLAPSED;
            GuiCategoryTerminal.logLayout("navigation click: FULL -> COLLAPSED");
        }
        this.initGui();
        if (wasCollapsed && this.navWidth < 140) {
            GuiCategoryTerminal.logLayout("navigation click: expansion impossible, opening manager");
            this.setAddModeFeedback(Text.tr("\u5c4f\u5e55\u7a7a\u95f4\u4e0d\u8db3\uff0c\u5df2\u6253\u5f00\u5206\u7c7b\u7ba1\u7406"), true);
            this.openCategoryManager();
        }
    }

    private boolean isOverDrawerButton(int localX, int localY) {
        return this.navWidth < 140 && localX >= 8 && localX < this.navWidth - 8 && localY >= this.ySize - 30 && localY < this.ySize - 12;
    }

    private boolean isOverIconModeButton(int localX, int localY) {
        if (this.navWidth < 140) return false;
        int bw = (this.navWidth - 24) / 2;
        return localX >= 8 && localX < 8 + bw && localY >= this.ySize - 30 && localY < this.ySize - 12;
    }

    private boolean isOverManageButton(int localX, int localY) {
        if (this.navWidth < 140) return false;
        int bw = (this.navWidth - 24) / 2;
        return localX >= 14 + bw && localX < this.navWidth - 8
                && localY >= this.ySize - 30 && localY < this.ySize - 12;
    }

    private static Field findNativePerRowField() {
        try {
            Field field = GuiMEMonitorable.class.getDeclaredField("perRow");
            field.setAccessible(true);
            return field;
        }
        catch (Throwable t) {
            System.out.println("[aecategories-ui03c] cannot resolve AE2 perRow field: " + t);
            return null;
        }
    }

    private static Field findNativeNeedsViewUpdateField() {
        try {
            Field field = GuiMEMonitorable.class.getDeclaredField("needsViewUpdate");
            field.setAccessible(true);
            return field;
        }
        catch (Throwable t) {
            System.out.println("[aecategories-ui03c] cannot resolve AE2 needsViewUpdate field: " + t);
            return null;
        }
    }

    private int readNativePerRow() {
        if (NATIVE_PER_ROW_FIELD == null) {
            return -1;
        }
        try {
            return NATIVE_PER_ROW_FIELD.getInt((Object)this);
        }
        catch (Throwable t) {
            System.out.println("[aecategories-ui03c] cannot read AE2 perRow; native fallback: " + t);
            return -1;
        }
    }

    private void restoreContainerSlotPositions() {
        for (Map.Entry<Slot, SlotPosition> entry : this.originalSlotPositions.entrySet()) {
            Slot slot = entry.getKey();
            SlotPosition position = entry.getValue();
            slot.xDisplayPosition = position.x;
            slot.yDisplayPosition = position.y;
        }
    }

    private static void shiftVirtualSlots(VirtualMESlot[] slots, int amount) {
        if (slots == null || amount == 0) {
            return;
        }
        for (VirtualMESlot slot : slots) {
            if (slot == null) continue;
            slot.setX(slot.getX() + amount);
        }
    }

    private boolean isInNavigation(int mouseX, int mouseY) {
        if (this.navigationRect != null) {
            return this.navigationRect.contains(mouseX, mouseY);
        }
        return mouseX >= this.guiLeft && mouseX < this.guiLeft + this.navWidth && mouseY >= this.guiTop && mouseY < this.guiTop + this.ySize;
    }

    private static void logLayout(String message) {
        System.out.println("[aecategories-ui03c] " + message);
    }

    private static final class SlotPosition {
        final int x;
        final int y;

        SlotPosition(Slot slot) {
            this.x = slot.xDisplayPosition;
            this.y = slot.yDisplayPosition;
        }
    }

    private static enum NavPreference {
        FULL,
        COLLAPSED;

    }
}

