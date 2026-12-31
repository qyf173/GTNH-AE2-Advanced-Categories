package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import appeng.api.parts.IPatternTerminal;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.data.AEStackTypeRegistry;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.client.gui.slots.VirtualMEMonitorableSlot;
import appeng.client.gui.slots.VirtualMEPinSlot;
import appeng.client.gui.slots.VirtualMESlot;
import appeng.client.gui.implementations.GuiCraftingTerm;
import appeng.client.gui.implementations.GuiPatternTerm;
import appeng.client.gui.implementations.GuiPatternTermEx;
import appeng.client.gui.implementations.GuiMEMonitorable;
import appeng.client.me.ItemRepo;
import appeng.container.implementations.ContainerMEMonitorable;
import appeng.container.implementations.ContainerPatternTerm;
import codechicken.nei.BookmarkPanel;
import codechicken.nei.ItemPanel;
import codechicken.nei.ItemsGrid;
import codechicken.nei.PanelWidget;
import codechicken.nei.LayoutManager;
import codechicken.nei.guihook.IContainerInputHandler;
import codechicken.nei.guihook.IContainerDrawHandler;
import codechicken.nei.VisiblityData;
import codechicken.nei.api.INEIGuiHandler;
import codechicken.nei.api.TaggedInventoryArea;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraftforge.client.event.MouseEvent;
import org.lwjgl.input.Mouse;
import dev.gtnh.aecategories.client.filter.CategoryFilterHooks;
import dev.gtnh.aecategories.client.filter.CategoryViewFilter;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.BatchEditResult;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryIcon;
import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.DomainMembership;
import dev.gtnh.aecategories.core.category.GenericCategory;
import dev.gtnh.aecategories.core.category.ItemKey;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import dev.gtnh.aecategories.core.category.ItemView;
import dev.gtnh.aecategories.core.filter.CategoryFilterCache;
import dev.gtnh.aecategories.core.filter.CategoryFilterPredicate;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.DomainMembership;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * RC2-A feasibility overlay for the native crafting terminal.
 *
 * <p>It deliberately does not replace GuiCraftingTerm and does not touch its
 * ContainerCraftingTerm. The native screen owns the crafting grid, player
 * inventory, clear button and all slot logic. This overlay only adds a
 * read/filter category rail and prunes the native ItemRepo display list.</p>
 */
@SideOnly(Side.CLIENT)
public final class CraftingTerminalCategoryOverlay implements IContainerInputHandler, IContainerDrawHandler,
        INEIGuiHandler, CategoryTerminalHost {

    private static final CraftingTerminalCategoryOverlay INSTANCE = new CraftingTerminalCategoryOverlay();

    private final CategoryFilterCache filterCache = new CategoryFilterCache();
    private CategoryPanel categoryPanel;
    private GuiMEMonitorable screen;
    private GuiMEMonitorable boundScreen;
    private ItemRepo repo;
    private String appliedCategory;
    private CategoryDomain appliedDomain;
    private CategoryDomain manualDomain;
    private boolean showAllDomains;
    private boolean addMouseWasDown;
    private long appliedRevision = Long.MIN_VALUE;
    private boolean filtered;
    private boolean collapsed;
    private boolean hideBookmarkWhenCollapsed;
    private int neiSqueezeWidth;
    private NeiPanelState itemPanelState;
    private NeiPanelState bookmarkPanelState;
    private int scroll;
    private boolean layoutPrepared;
    private int baseGuiLeft;
    private int layoutDelta;
    private boolean loggedPost;
    private String categoryFeedback;
    private boolean categoryFeedbackError;
    private long categoryFeedbackUntil;
    private boolean iconMode;
    private String iconModeCategoryId;
    private String iconModeCategoryName;
    private String addModeCategoryId;
    private String addModeCategoryName;
    private String neiHoverCategoryId;
    private String neiHoverCategoryName;

    private CraftingTerminalCategoryOverlay() {
    }

    private static final java.util.Set<Class<?>> LOGGED_SCREENS = new java.util.HashSet<Class<?>>();

    public static void register() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(INSTANCE);
        codechicken.nei.guihook.GuiContainerManager.addInputHandler(INSTANCE);
        codechicken.nei.guihook.GuiContainerManager.addDrawHandler(INSTANCE);
        codechicken.nei.api.API.registerNEIGuiHandler(INSTANCE);
        CategoryNeiLayoutStyle.install();
        System.out.println("[aecategories-rc2] crafting terminal category overlay registered");
    }

    /** Called by NEI's layout style after its own panel layout pass. */
    public static void applyAfterNeiLayout(GuiContainer gui) {
        if (!INSTANCE.isTarget(gui)) {
            INSTANCE.restoreNeiSqueeze();
            return;
        }
        INSTANCE.ensureState((GuiMEMonitorable) gui);
        INSTANCE.restoreNeiSqueeze();
        INSTANCE.applyLayout(gui);
        INSTANCE.applyFilter(gui);
        INSTANCE.applyNeiSqueeze(gui);
    }

    /**
     * AE2's AEBaseGui consumes a virtual-slot click inside its native
     * mouseClicked chain, before NEI's input handlers run. Capture the raw
     * mouse press first so category-add mode can still see the IAEStack.
     */
    @SubscribeEvent
    public void onRawMouseInput(MouseEvent event) {
        if ((this.addModeCategoryId == null && !this.iconMode) || this.screen == null
                || event.button != 0 || !event.buttonstate) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.currentScreen != this.screen) return;
        int mouseX = event.x * this.screen.width / Math.max(1, mc.displayWidth);
        int mouseY = this.screen.height
                - event.y * this.screen.height / Math.max(1, mc.displayHeight) - 1;
        if (this.isOverRail(this.screen, mouseX, mouseY)) return;
        IAEStack<?> stack = this.virtualStackAt(this.screen, mouseX, mouseY);
        if (this.iconMode) {
            if (stack != null) {
                this.setIconFromAeStack(stack);
            } else {
                ItemStack item = codechicken.nei.guihook.GuiContainerManager.getStackMouseOver(this.screen);
                if (item != null) this.setIconFromStack(item);
            }
            return;
        }
        if (stack == null) {
            ItemStack item = codechicken.nei.guihook.GuiContainerManager.getStackMouseOver(this.screen);
            if (item != null) {
                this.addItemFromStack(item);
            }
            return;
        }
        this.addAeStackToCategory(stack);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        if ((this.addModeCategoryId == null && !this.iconMode) || this.screen == null
                || Minecraft.getMinecraft().currentScreen != this.screen) {
            this.addMouseWasDown = false;
            return;
        }
        boolean down = Mouse.isButtonDown(0);
        if (down && !this.addMouseWasDown) {
            Minecraft mc = Minecraft.getMinecraft();
            int mouseX = Mouse.getX() * this.screen.width / Math.max(1, mc.displayWidth);
            int mouseY = this.screen.height
                    - Mouse.getY() * this.screen.height / Math.max(1, mc.displayHeight) - 1;
            if (!this.isOverRail(this.screen, mouseX, mouseY)) {
                IAEStack<?> stack = this.virtualStackAt(this.screen, mouseX, mouseY);
                if (this.iconMode) {
                    if (stack != null) {
                        this.setIconFromAeStack(stack);
                    } else {
                        ItemStack item = codechicken.nei.guihook.GuiContainerManager.getStackMouseOver(this.screen);
                        if (item != null) this.setIconFromStack(item);
                    }
                } else if (stack != null) {
                    this.addAeStackToCategory(stack);
                } else {
                    ItemStack item = codechicken.nei.guihook.GuiContainerManager.getStackMouseOver(this.screen);
                    if (item != null) this.addItemFromStack(item);
                }
            }
        }
        this.addMouseWasDown = down;
    }

    @SubscribeEvent
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        if (isSupportedScreen(event.gui)) {
            this.layoutPrepared = false;
            this.layoutDelta = 0;
            this.baseGuiLeft = 0;
            this.hideBookmarkWhenCollapsed = false;
        }
    }

    @SubscribeEvent
    public void onGuiOpen(net.minecraftforge.client.event.GuiOpenEvent event) {
        if (event.gui instanceof appeng.client.gui.implementations.GuiMEMonitorable) {
            Class<?> type = event.gui.getClass();
            if (LOGGED_SCREENS.add(type)) {
                System.out.println("[aecategories-rc2] opened monitorable GUI: " + type.getName());
            }
        }
    }

    private static boolean isSupportedScreen(Object gui) {
        if (gui == null) return false;
        Class<?> type = gui.getClass();
        if (type == GuiCraftingTerm.class || type == GuiPatternTerm.class
                || type == GuiPatternTermEx.class) {
            return true;
        }
        return "thaumicenergistics.client.gui.GuiArcaneCraftingTerminal".equals(type.getName());
    }

    private boolean isTarget(GuiContainer gui) {
        return isSupportedScreen(gui) && Minecraft.getMinecraft().currentScreen == gui;
    }

    private void ensureState(GuiMEMonitorable gui) {
        CategoryNeiLayoutStyle.install();
        if (this.screen == gui) return;
        this.screen = gui;
        this.scroll = 0;
        this.layoutPrepared = false;
        this.layoutDelta = 0;
        this.baseGuiLeft = 0;
        this.hideBookmarkWhenCollapsed = false;
        this.filtered = false;
        this.appliedCategory = null;
        this.appliedDomain = null;
        this.manualDomain = null;
        this.showAllDomains = false;
        this.appliedRevision = Long.MIN_VALUE;
        this.categoryPanel = new CategoryPanel(CategoryClientStorage.get(),
                new CategoryPanel.UniverseProvider() {
                    @Override
                    public List<ItemView> get() {
                        return CraftingTerminalCategoryOverlay.this.snapshotCategoryUniverse();
                    }
                });
        this.categoryPanel.setDomain(this.resolveCategoryDomain(gui));
        this.repo = CategoryFilterHooks.getRepo(gui);
        if (this.boundScreen != gui) {
            this.boundScreen = gui;
            try {
                if (Minecraft.getMinecraft().thePlayer != null
                        && Minecraft.getMinecraft().thePlayer.openContainer instanceof ContainerMEMonitorable) {
                    ContainerMEMonitorable container =
                            (ContainerMEMonitorable) Minecraft.getMinecraft().thePlayer.openContainer;
                    Object target = container.getTarget();
                    if (target instanceof ITerminalHost) {
                        CategoryClientStorage.get().bindTerminal((ITerminalHost) target);
                    }
                }
            } catch (Throwable ignored) {
                // Native crafting terminal remains usable even without a bound physical terminal.
            }
        }
    }

    @Override
    public CategoryPanel getCategoryPanel() {
        return this.categoryPanel;
    }

    @Override
    public CategoryDomain getCategoryDomain() {
        if (this.manualDomain != null) return this.manualDomain;
        return this.screen == null ? CategoryDomain.ITEM : this.resolveCategoryDomain(this.screen);
    }

    private void selectDomain(CategoryDomain domain) {
        if (domain == null) return;
        this.showAllDomains = false;
        this.manualDomain = domain;
        this.categoryPanel.setDomain(domain);
        this.categoryPanel.selectCategory(CategoryStore.SYSTEM_ALL);
        this.appliedDomain = null;
        this.scroll = 0;
    }

    private boolean categoriesVisible() {
        return !this.showAllDomains;
    }

    private void cycleCollapsedDomain(boolean forward) {
        if (this.showAllDomains) {
            if (forward) this.selectDomain(CategoryDomain.ITEM);
            else this.selectDomain(CategoryDomain.ESSENTIA);
            return;
        }
        CategoryDomain current = this.getCategoryDomain();
        if (forward) {
            if (current == CategoryDomain.ITEM) {
                this.selectDomain(CategoryDomain.FLUID);
            } else if (current == CategoryDomain.FLUID) {
                this.selectDomain(CategoryDomain.ESSENTIA);
            } else {
                this.showAllDomains = true;
                this.appliedDomain = null;
                this.scroll = 0;
            }
        } else {
            if (current == CategoryDomain.ITEM) {
                this.showAllDomains = true;
                this.appliedDomain = null;
                this.scroll = 0;
            } else if (current == CategoryDomain.FLUID) {
                this.selectDomain(CategoryDomain.ITEM);
            } else {
                this.selectDomain(CategoryDomain.FLUID);
            }
        }
    }

    private CategoryDomain resolveCategoryDomain(GuiMEMonitorable gui) {
        if (gui instanceof GuiPatternTermEx && gui.inventorySlots instanceof ContainerPatternTerm) {
            IPatternTerminal terminal = ((ContainerPatternTerm) gui.inventorySlots).getPatternTerminal();
            if (terminal != null) {
                String type = terminal.getClass().getName();
                if (type.equals("com.glodblock.github.common.parts.PartFluidPatternTerminalEx")
                        || type.equals("com.glodblock.github.common.parts.PartFluidPatternTerminal")) {
                    return CategoryDomain.FLUID;
                }
                if (type.equals("appeng.items.contents.WirelessPatternTerminalGuiObject")) {
                    Object mode = this.fieldValue(terminal, "mode");
                    if (mode instanceof Number && ((Number) mode).intValue() == 2) {
                        // AE2FC UltraTerminalModes.PATTERN_EX ("增广样板")
                        return CategoryDomain.FLUID;
                    }
                }
            }
        }
        return CategoryDomain.ITEM;
    }

    @Override
    public Minecraft getMinecraftClient() {
        return Minecraft.getMinecraft();
    }

    @Override
    public net.minecraft.client.gui.GuiScreen getHostScreen() {
        return this.screen;
    }

    @Override
    public void displayHostScreen(net.minecraft.client.gui.GuiScreen screen) {
        Minecraft.getMinecraft().displayGuiScreen(screen);
    }

    @Override
    public List<ItemStack> snapshotTerminalStacks() {
        if (this.repo == null) return new ArrayList<ItemStack>();
        try {
            this.repo.updateView();
            return CategoryViewFilter.snapshotStacks(this.repo);
        } catch (Throwable error) {
            return new ArrayList<ItemStack>();
        }
    }

    private List<ItemView> snapshotCategoryUniverse() {
        if (this.repo == null) return new ArrayList<ItemView>();
        try {
            this.repo.updateView();
            return CategoryViewFilter.snapshot(this.repo);
        } catch (Throwable error) {
            return new ArrayList<ItemView>();
        } finally {
            if (this.screen != null) this.applyFilter(this.screen);
        }
    }

    @Override
    public void setCategoryFeedback(String message, boolean error) {
        this.categoryFeedback = message;
        this.categoryFeedbackError = error;
        this.categoryFeedbackUntil = System.currentTimeMillis() + 4000L;
    }

    @Override
    public void refreshCategoryFilter() {
        this.appliedCategory = null;
        this.appliedRevision = Long.MIN_VALUE;
        this.filtered = false;
        if (this.screen != null) this.applyFilter(this.screen);
    }

    @Override
    public void beginAddItemMode(String categoryId) {
        GenericCategory<?> category = this.categoryPanel.selectedNode(categoryId);
        if (category == null || category.isSystem()) {
            this.setCategoryFeedback(Text.tr("\u53ea\u80fd\u5411\u666e\u901a\u5206\u7c7b\u6dfb\u52a0\u7269\u54c1"), true);
            return;
        }
        this.clearIconMode();
        this.clearNeiHoverMode();
        this.addModeCategoryId = categoryId;
        this.addModeCategoryName = category.getName();
        this.setCategoryFeedback(Text.tr("\u7269\u54c1\u6dfb\u52a0: ") + category.getName(), false);
    }

    @Override
    public void beginNeiHoverMode(String categoryId) {
        GenericCategory<?> category = this.categoryPanel.getNode(categoryId);
        if (category == null || category.isSystem()) {
            this.setCategoryFeedback(Text.tr("\u53ea\u80fd\u5411\u666e\u901a\u5206\u7c7b\u6dfb\u52a0\u7269\u54c1"), true);
            return;
        }
        this.clearIconMode();
        this.addModeCategoryId = null;
        this.neiHoverCategoryId = categoryId;
        this.neiHoverCategoryName = category.getName();
        this.collapsed = true;
        this.setCategoryFeedback(Text.tr("NEI\u6dfb\u52a0: ") + category.getName() + Text.tr(" (N \u52a0\u5165)"), false);
    }

    private void clearNeiHoverMode() {
        this.neiHoverCategoryId = null;
        this.neiHoverCategoryName = null;
    }

    private void clearAddMode() {
        this.addModeCategoryId = null;
        this.addModeCategoryName = null;
    }

    private boolean addStackToCategory(String categoryId, String categoryName, ItemStack stack) {
        if (categoryId == null || stack == null) return false;
        try {
            ItemKey key = MinecraftItemAdapter.keyOf(stack);
            this.categoryPanel.rememberLabel(key, MinecraftItemAdapter.viewOf(stack).getDisplayName());
            BatchEditResult result = this.categoryPanel.addMembers(categoryId,
                    java.util.Collections.singletonList(key));
            if (result.changed()) {
                this.setCategoryFeedback(Text.tr("\u5df2\u52a0\u5165\u300c") + categoryName + "\u300d", false);
                this.refreshCategoryFilter();
                return true;
            }
            this.setCategoryFeedback(result.message, true);
        } catch (Throwable error) {
            this.setCategoryFeedback(Text.tr("\u6dfb\u52a0\u5931\u8d25: ") + error.getClass().getSimpleName(), true);
        }
        return false;
    }

    private IAEStack<?> stackFromContainerItem(ItemStack stack, CategoryDomain domain) {
        if (stack == null || domain == CategoryDomain.ITEM) return null;
        try {
            for (IAEStackType<?> type : AEStackTypeRegistry.getAllTypes()) {
                if (UnifiedStacks.domain(type) != domain) continue;
                if (!type.isContainerItemForType(stack)) continue;
                IAEStack<?> ae = type.getStackFromContainerItem(stack);
                if (ae != null) return ae;
            }
        } catch (Throwable ignored) {
            // Container conversion is optional; fall through to native behavior.
        }
        return null;
    }

    private void addItemFromStack(ItemStack stack) {
        if (stack == null || this.addModeCategoryId == null) return;
        CategoryDomain domain = this.getCategoryDomain();
        if (domain != CategoryDomain.ITEM) {
            IAEStack<?> ae = this.stackFromContainerItem(stack, domain);
            if (ae != null && this.addAeStackToCategory(this.addModeCategoryId,
                    this.addModeCategoryName, ae)) {
                this.clearAddMode();
                return;
            }
            this.setCategoryFeedback(Text.tr("NEI \u7269\u54c1\u65e0\u6cd5\u8f6c\u4e3a\u6d41\u4f53/\u6e90\u8d28"), true);
            return;
        }
        if (this.addStackToCategory(this.addModeCategoryId, this.addModeCategoryName, stack)) {
            this.clearAddMode();
        }
    }

    private IAEStack<?> virtualStackAt(GuiContainer gui, int mouseX, int mouseY) {
        Object hovered = this.fieldValue(gui, "hoveredVirtualSlot");
        if (hovered instanceof VirtualMESlot) {
            IAEStack<?> stack = ((VirtualMESlot) hovered).getAEStack();
            if (stack != null) return stack;
        }
        Object value = this.fieldValue(gui, "monitorableSlots");
        if (!(value instanceof VirtualMEMonitorableSlot[])) return null;
        int left = this.guiLeft(gui);
        int top = this.guiTop(gui);
        for (VirtualMEMonitorableSlot slot : (VirtualMEMonitorableSlot[]) value) {
            if (slot == null || slot instanceof VirtualMEPinSlot) continue;
            int x = left + slot.getX();
            int y = top + slot.getY();
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                return slot.getAEStack();
            }
        }
        return null;
    }

    private static String domainLabel(CategoryDomain domain) {
        if (domain == CategoryDomain.FLUID) return Text.tr("\u6d41\u4f53");
        if (domain == CategoryDomain.ESSENTIA) return Text.tr("\u6e90\u8d28");
        return Text.tr("\u7269\u54c1");
    }

    private boolean addAeStackToCategory(String categoryId, String categoryName, IAEStack<?> stack) {
        if (stack == null || categoryId == null) return false;
        CategoryDomain domain = this.getCategoryDomain();
        CategoryDomain actual = UnifiedStacks.domain(stack.getStackType());
        if (actual != domain) {
            this.setCategoryFeedback(Text.tr("\u5f53\u524d\u662f") + domainLabel(domain) + Text.tr("\u57df\uff0c\u4e0d\u80fd\u6dfb\u52a0")
                    + domainLabel(actual), true);
            return false;
        }
        if (domain == CategoryDomain.ITEM) {
            if (!(stack instanceof IAEItemStack)) return false;
            return this.addStackToCategory(categoryId, categoryName,
                    ((IAEItemStack) stack).getItemStack());
        }
        CategoryKey key = UnifiedStacks.key(stack);
        if (key == null) return false;
        try {
            String label = UnifiedStacks.label(stack);
            if (label != null) this.categoryPanel.rememberLabel(key, label);
            BatchEditResult result = this.categoryPanel.addDomainMember(domain, categoryId, key);
            if (result.changed()) {
                this.refreshCategoryFilter();
                this.setCategoryFeedback(Text.tr("\u5df2\u52a0\u5165\u300c") + categoryName + "\u300d", false);
                return true;
            }
            this.setCategoryFeedback(result.message, true);
        } catch (Throwable error) {
            this.setCategoryFeedback(Text.tr("\u6dfb\u52a0\u5931\u8d25: ") + error.getClass().getSimpleName(), true);
        }
        return false;
    }

    private boolean addAeStackToCategory(IAEStack<?> stack) {
        if (stack == null || this.addModeCategoryId == null) return false;
        boolean added = this.addAeStackToCategory(this.addModeCategoryId, this.addModeCategoryName, stack);
        if (added) this.clearAddMode();
        return added;
    }

    private void addHoveredNeiItem() {
        if (this.neiHoverCategoryId == null) return;
        ItemStack stack = codechicken.nei.guihook.GuiContainerManager.getStackMouseOver(this.screen);
        if (stack == null || stack.getItem() == null) {
            this.setCategoryFeedback(Text.tr("\u8bf7\u628a\u9f20\u6807\u60ac\u505c\u5728 NEI \u7269\u54c1\u4e0a\u518d\u6309 N"), true);
            return;
        }
        try {
            CategoryDomain domain = this.getCategoryDomain();
            String target = this.neiHoverCategoryName;
            if (domain != CategoryDomain.ITEM) {
                IAEStack<?> ae = this.stackFromContainerItem(stack, domain);
                if (ae != null && this.addAeStackToCategory(this.neiHoverCategoryId,
                        this.neiHoverCategoryName, ae)) {
                    this.clearNeiHoverMode();
                    this.setCategoryFeedback(Text.tr("\u5df2\u4ece NEI \u52a0\u5165\u300c") + target + "\u300d", false);
                }
                return;
            }
            ItemKey key = MinecraftItemAdapter.keyOf(stack);
            this.categoryPanel.rememberLabel(key, MinecraftItemAdapter.viewOf(stack).getDisplayName());
            BatchEditResult result = this.categoryPanel.addMembers(this.neiHoverCategoryId,
                    java.util.Collections.singletonList(key));
            if (result.changed()) {
                this.clearNeiHoverMode();
                this.setCategoryFeedback(Text.tr("\u5df2\u4ece NEI \u52a0\u5165\u300c") + target + "\u300d", false);
                this.refreshCategoryFilter();
            } else {
                this.setCategoryFeedback(result.message, true);
            }
        } catch (Throwable error) {
            this.setCategoryFeedback(Text.tr("NEI \u6dfb\u52a0\u5931\u8d25: ") + error.getClass().getSimpleName(), true);
        }
    }

    private void beginIconMode() {
        GenericCategory<?> category = this.categoryPanel.singleNormalNode();
        if (category == null) {
            this.setCategoryFeedback(Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"), true);
            return;
        }
        this.clearAddMode();
        this.clearNeiHoverMode();
        this.iconMode = true;
        this.iconModeCategoryId = category.getId();
        this.iconModeCategoryName = category.getName();
        CategoryDomain domain = this.getCategoryDomain();
        String target = domain == CategoryDomain.FLUID ? Text.tr("\u6d41\u4f53")
                : domain == CategoryDomain.ESSENTIA ? Text.tr("\u6e90\u8d28") : Text.tr("\u7269\u54c1");
        this.setCategoryFeedback(Text.tr("\u8bbe\u7f6e\u56fe\u6807: \u70b9\u51fb") + target + Text.tr(", Esc \u53d6\u6d88"), false);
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
            this.setCategoryFeedback(Text.tr("\u65e0\u6cd5\u4f7f\u7528\u8be5\u6837\u672c"), true);
            return false;
        }
        CategoryDomain domain = this.getCategoryDomain();
        CategoryIcon icon = domain == CategoryDomain.ITEM
                ? CategoryIcon.fromStack(stack)
                : UnifiedStacks.iconFromContainerItem(stack, domain);
        return this.setIcon(icon);
    }

    private boolean setIconFromAeStack(IAEStack<?> stack) {
        if (!this.isIconModeTargetValid() || stack == null) {
            this.setCategoryFeedback(Text.tr("\u65e0\u6cd5\u4f7f\u7528\u8be5\u6837\u672c"), true);
            return false;
        }
        return this.setIcon(UnifiedStacks.icon(stack));
    }

    private boolean setIcon(CategoryIcon icon) {
        if (!this.isIconModeTargetValid() || icon == null) {
            this.setCategoryFeedback(Text.tr("\u65e0\u6cd5\u4f7f\u7528\u8be5\u6837\u672c"), true);
            return false;
        }
        boolean ok = this.categoryPanel.setIcon(this.iconModeCategoryId, icon);
        if (ok) {
            this.setCategoryFeedback(Text.tr("\u5df2\u8bbe\u7f6e\u300c") + this.iconModeCategoryName + Text.tr("\u300d\u7684\u56fe\u6807"), false);
            this.clearIconMode();
            this.refreshCategoryFilter();
        } else {
            this.setCategoryFeedback(Text.tr("\u8bbe\u7f6e\u56fe\u6807\u5931\u8d25"), true);
        }
        return ok;
    }

    @SubscribeEvent
    public void onDrawPre(GuiScreenEvent.DrawScreenEvent.Pre event) {
        if (!isSupportedScreen(event.gui)) return;
        GuiMEMonitorable gui = (GuiMEMonitorable) event.gui;
        this.ensureState(gui);
        this.applyLayout(gui);
        this.applyFilter(gui);
    }

    @SubscribeEvent
    public void onDrawPost(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!isSupportedScreen(event.gui)) return;
        GuiMEMonitorable gui = (GuiMEMonitorable) event.gui;
        this.ensureState(gui);
        this.applyLayout(gui);
        // Drawing is performed by the NEI container draw hook, which applies
        // the GUI-local coordinate translation before calling handlers.
    }

    private void applyFilter(GuiContainer gui) {
        if (this.repo == null) this.repo = CategoryFilterHooks.getRepo((GuiMEMonitorable) gui);
        if (this.repo == null || this.categoryPanel == null) return;
        // The dedicated manager owns the panel domain while it is open. A
        // universe snapshot from the terminal must not push the terminal's
        // current domain back into the manager and switch its tree.
        if (this.categoryPanel.isOpen()) return;
        if (this.showAllDomains) {
            if (this.filtered || this.appliedDomain != null || this.appliedCategory != null) {
                this.repo.updateView();
                this.filtered = false;
                this.appliedDomain = null;
                this.appliedCategory = null;
                this.appliedRevision = Long.MIN_VALUE;
            }
            return;
        }
        CategoryDomain domain = this.getCategoryDomain();
        if (this.categoryPanel.getDomain() != domain) {
            this.categoryPanel.setDomain(domain);
        }
        boolean picking = this.addModeCategoryId != null || this.neiHoverCategoryId != null;
        String id = picking ? CategoryStore.SYSTEM_ALL : this.categoryPanel.getSelectedId();
        CategoryStore store = this.categoryPanel.getStore();
        CategoryGroup space = CategoryClientStorage.get().getCurrentGroup();
        long revision = Long.MIN_VALUE;
        if (space != null) {
            switch (domain) {
                case FLUID:
                    revision = space.getFluid().getRevision();
                    break;
                case ESSENTIA:
                    revision = space.getEssentia().getRevision();
                    break;
                default:
                    revision = space.getItem().getRevision();
                    break;
            }
        }
        boolean all = picking || CategoryStore.SYSTEM_ALL.equals(id);
        boolean changed = !id.equals(this.appliedCategory) || domain != this.appliedDomain
                || revision != this.appliedRevision;
        if (changed) {
            this.repo.updateView();
            this.appliedCategory = id;
            this.appliedDomain = domain;
            this.appliedRevision = revision;
            this.filtered = false;
        }
        if (domain == CategoryDomain.ITEM) {
            if (all) {
                CategoryViewFilter.retain(this.repo, stack -> stack instanceof appeng.api.storage.data.IAEItemStack);
                this.filtered = true;
                return;
            }
            if (store == null) return;
            try {
                CategoryFilterPredicate predicate = this.filterCache.get(store, id);
                CategoryViewFilter.apply(this.repo, predicate);
                this.filtered = true;
            } catch (Throwable ignored) {
                // Never let an experimental overlay hide items after a failed filter read.
            }
            return;
        }
        if (all) {
            CategoryViewFilter.retain(this.repo, stack -> {
                try {
                    return UnifiedStacks.domain(stack.getStackType()) == domain;
                } catch (Throwable ignored) {
                    return false;
                }
            });
            this.filtered = true;
            return;
        }
        try {
            java.util.Set<String> ids = this.categoryPanel.getSelectedIds();
            boolean intersection = this.categoryPanel.isIntersection();
            CategoryViewFilter.retain(this.repo, stack -> {
                try {
                    if (UnifiedStacks.domain(stack.getStackType()) != domain) return false;
                    CategoryKey key = UnifiedStacks.key(stack);
                    return key == null || DomainMembership.acceptsSelection(space, ids, intersection, key);
                } catch (Throwable ignored) {
                    return false;
                }
            });
            this.filtered = true;
        } catch (Throwable ignored) {
            // Keep native AE2 view on unexpected category data.
        }
    }

    private int geometry(Object gui, String... names) {
        Class<?> type = gui.getClass();
        while (type != null) {
            for (String name : names) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    Object value = field.get(gui);
                    if (value instanceof Number) return ((Number) value).intValue();
                } catch (Throwable ignored) {
                }
            }
            type = type.getSuperclass();
        }
        return 0;
    }

    private int guiLeft(GuiContainer gui) {
        return this.geometry(gui, "guiLeft", "field_147003_i");
    }

    private int guiTop(GuiContainer gui) {
        return this.geometry(gui, "guiTop", "field_147009_r");
    }

    private int guiHeight(GuiContainer gui) {
        return this.geometry(gui, "ySize", "field_147000_g");
    }

    private Object fieldValue(Object object, String... names) {
        Class<?> type = object.getClass();
        while (type != null) {
            for (String name : names) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    return field.get(object);
                } catch (Throwable ignored) {
                }
            }
            type = type.getSuperclass();
        }
        return null;
    }

    private boolean setIntField(Object object, int value, String... names) {
        Class<?> type = object.getClass();
        while (type != null) {
            for (String name : names) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    field.setInt(object, value);
                    return true;
                } catch (Throwable ignored) {
                }
            }
            type = type.getSuperclass();
        }
        return false;
    }

    private void setGuiLeft(GuiContainer gui, int value) {
        if (!this.setIntField(gui, value, "guiLeft", "field_147003_i")) {
            throw new IllegalStateException("crafting terminal guiLeft is not mutable");
        }
    }

    private void shiftNativeWidgets(GuiContainer gui, int amount) {
        Object list = this.fieldValue(gui, "buttonList", "field_146292_n");
        int buttonCount = 0;
        int firstButtonX = Integer.MIN_VALUE;
        if (list instanceof Iterable) {
            for (Object element : (Iterable<?>) list) {
                if (!(element instanceof net.minecraft.client.gui.GuiButton)) continue;
                net.minecraft.client.gui.GuiButton button = (net.minecraft.client.gui.GuiButton) element;
                if (buttonCount == 0) firstButtonX = button.xPosition;
                button.xPosition += amount;
                buttonCount++;
            }
        }
        System.out.println("[aecategories-rc2] native widget shift=" + amount + ", buttons=" + buttonCount
                + ", firstButtonX=" + firstButtonX);
        Object search = this.fieldValue(gui, "searchField");
        if (search instanceof appeng.client.gui.widgets.MEGuiTextField) {
            ((appeng.client.gui.widgets.MEGuiTextField) search).x += amount;
        }
        // AE2 virtual monitoring slots and the scrollbar are GUI-local
        // (they are drawn relative to guiLeft). Moving guiLeft already moves
        // them; shifting them here as well double-offsets the item grid.
    }

    private void applyLayout(GuiContainer gui) {
        if (!this.layoutPrepared) {
            this.baseGuiLeft = this.guiLeft(gui);
            this.layoutPrepared = true;
            this.layoutDelta = 0;
        }
        int width = this.collapsed ? 48 : Math.max(48, Math.min(140, this.baseGuiLeft));
        // Reserve the same 36px native control column as the ordinary category
        // terminal. Without it the rail covers AE2's sort/storage button column
        // even when the native body itself moves right.
        int shellWidth = width + 36;
        int target = shellWidth / 2;
        this.hideBookmarkWhenCollapsed = false;
        this.neiSqueezeWidth = 0;
        if (this.collapsed) {
            int nativeWidth = this.geometry(gui, "xSize", "field_147000_g");
            int gap = 4;
            ItemPanel itemPanel = LayoutManager.itemPanel;
            BookmarkPanel bookmarkPanel = LayoutManager.bookmarkPanel;
            boolean itemVisible = itemPanel != null && itemPanel.w > 0;
            boolean bookmarkVisible = bookmarkPanel != null && bookmarkPanel.w > 0;
            int panelCount = 0;
            int leftOuter = 0;
            int rightOuter = gui.width;
            int leftOriginal = Integer.MAX_VALUE;
            int rightOriginal = Integer.MAX_VALUE;
            boolean leftPresent = false;
            boolean rightPresent = false;
            if (itemVisible) {
                panelCount++;
                if (itemPanel.x + itemPanel.w / 2 < gui.width / 2) {
                    leftOuter = Math.max(leftOuter, itemPanel.x);
                    leftOriginal = Math.min(leftOriginal, itemPanel.w);
                    leftPresent = true;
                } else {
                    rightOuter = Math.min(rightOuter, itemPanel.x + itemPanel.w);
                    rightOriginal = Math.min(rightOriginal, itemPanel.w);
                    rightPresent = true;
                }
            }
            if (bookmarkVisible) {
                panelCount++;
                if (bookmarkPanel.x + bookmarkPanel.w / 2 < gui.width / 2) {
                    leftOuter = Math.max(leftOuter, bookmarkPanel.x);
                    leftOriginal = Math.min(leftOriginal, bookmarkPanel.w);
                    leftPresent = true;
                } else {
                    rightOuter = Math.min(rightOuter, bookmarkPanel.x + bookmarkPanel.w);
                    rightOriginal = Math.min(rightOriginal, bookmarkPanel.w);
                    rightPresent = true;
                }
            }
            int groupWidth = shellWidth + nativeWidth;
            if (panelCount > 0) {
                // Split the free width as evenly as possible between the
                // visible NEI panels. The exact column count is whatever the
                // current screen allows; the panels stay equal.
                int usable = rightOuter - leftOuter - groupWidth - gap * panelCount;
                int targetWidth = (usable / panelCount / ItemsGrid.SLOT_SIZE) * ItemsGrid.SLOT_SIZE;
                if (leftPresent) targetWidth = Math.min(targetWidth, leftOriginal);
                if (rightPresent) targetWidth = Math.min(targetWidth, rightOriginal);
                if (targetWidth >= ItemsGrid.SLOT_SIZE * 2) {
                    int leftBoundary = leftOuter + (leftPresent ? targetWidth + gap : 0);
                    int rightBoundary = rightOuter - (rightPresent ? targetWidth + gap : 0);
                    if (rightBoundary - leftBoundary >= groupWidth) {
                        int railLeft = leftBoundary + (rightBoundary - leftBoundary - groupWidth) / 2;
                        target = railLeft + shellWidth - this.baseGuiLeft;
                        this.neiSqueezeWidth = targetWidth;
                    } else {
                        this.hideBookmarkWhenCollapsed = bookmarkVisible;
                    }
                } else {
                    this.hideBookmarkWhenCollapsed = bookmarkVisible;
                }
            }
        }
        if (target != this.layoutDelta) {
            int change = target - this.layoutDelta;
            this.setGuiLeft(gui, this.guiLeft(gui) + change);
            this.shiftNativeWidgets(gui, change);
            this.layoutDelta = target;
        }
    }

    private void applyNeiSqueeze(GuiContainer gui) {
        this.restoreNeiSqueeze();
        if (!this.collapsed || this.hideBookmarkWhenCollapsed || this.neiSqueezeWidth <= 0) return;
        this.itemPanelState = this.squeezeNeiPanel(LayoutManager.itemPanel, this.neiSqueezeWidth, gui.width);
        this.bookmarkPanelState = this.squeezeNeiPanel(LayoutManager.bookmarkPanel,
                this.neiSqueezeWidth, gui.width);
    }

    private NeiPanelState squeezeNeiPanel(PanelWidget panel, int targetWidth, int screenWidth) {
        if (panel == null || panel.w <= 0) return null;
        int newWidth = Math.min(panel.w, targetWidth);
        if (newWidth >= panel.w) return null;
        ItemsGrid grid = panel.getGrid();
        if (grid == null) return null;
        Object left = this.fieldValue(grid, "marginLeft");
        Object top = this.fieldValue(grid, "marginTop");
        Object width = this.fieldValue(grid, "width");
        Object height = this.fieldValue(grid, "height");
        if (!(left instanceof Number) || !(top instanceof Number)
                || !(width instanceof Number) || !(height instanceof Number)) {
            return null;
        }
        int oldX = panel.x;
        int oldWidth = panel.w;
        int gridLeft = ((Number) left).intValue();
        int gridTop = ((Number) top).intValue();
        int gridWidth = ((Number) width).intValue();
        int gridHeight = ((Number) height).intValue();
        boolean rightSide = oldX + oldWidth / 2 >= screenWidth / 2;
        int newX = rightSide ? oldX + oldWidth - newWidth : oldX;
        grid.setGridSize(newX, gridTop, newWidth, gridHeight);
        panel.x = newX;
        panel.w = newWidth;
        return new NeiPanelState(panel, oldX, oldWidth, gridLeft, gridTop, gridWidth, gridHeight);
    }

    private void restoreNeiSqueeze() {
        this.restoreNeiPanel(this.itemPanelState);
        this.restoreNeiPanel(this.bookmarkPanelState);
        this.itemPanelState = null;
        this.bookmarkPanelState = null;
    }

    private void restoreNeiPanel(NeiPanelState state) {
        if (state == null) return;
        ItemsGrid grid = state.panel.getGrid();
        if (grid != null) {
            grid.setGridSize(state.gridLeft, state.gridTop, state.gridWidth, state.gridHeight);
        }
        state.panel.x = state.x;
        state.panel.w = state.width;
    }

    private int railWidth(GuiContainer gui) {
        if (this.collapsed) return 48;
        int left = this.layoutPrepared ? this.baseGuiLeft : this.guiLeft(gui);
        return Math.max(48, Math.min(140, left));
    }

    private boolean isOverToggle(GuiContainer gui, int mouseX, int mouseY) {
        int x = this.railX(gui) + this.railWidth(gui) - 22;
        int y = this.railTop(gui) + 5;
        return mouseX >= x && mouseX < x + 14 && mouseY >= y && mouseY < y + 12;
    }

    private int railX(GuiContainer gui) {
        // Keep the 36px AE2 control column between the category rail and the
        // native terminal body. The sort/storage buttons live in this column.
        return Math.max(2, this.guiLeft(gui) - this.railWidth(gui) - 36);
    }

    private int railTop(GuiContainer gui) {
        return this.guiTop(gui);
    }

    private int railHeight(GuiContainer gui) {
        return Math.max(60, this.guiHeight(gui));
    }

    private int railTreeTop() {
        if (this.iconMode) return 46;
        if (this.collapsed) return CategoryNavigationRenderer.TREE_TOP;
        return CategoryNavigationRenderer.TREE_TOP_WITH_DOMAINS;
    }

    private int railVisibleRows(GuiContainer gui) {
        return Math.max(1, (this.railHeight(gui)
                - this.railTreeTop() - CategoryNavigationRenderer.TREE_BOTTOM_INSET)
                / CategoryNavigationRenderer.ROW_HEIGHT);
    }

    private void drawRail(GuiContainer gui) {
        this.drawRail(gui, 0, 0);
    }

    private void drawRail(GuiContainer gui, int offsetX, int offsetY) {
        if (this.categoryPanel == null) return;
        int x = this.railX(gui) + offsetX;
        int y = this.railTop(gui) + offsetY;
        int width = this.railWidth(gui);
        int height = this.railHeight(gui);
        net.minecraft.client.gui.FontRenderer font = gui.mc.fontRenderer;
        String hint = this.categoryFeedback != null && System.currentTimeMillis() < this.categoryFeedbackUntil
                ? this.categoryFeedback : null;
        GenericCategory<?> iconTarget = this.iconMode && this.iconModeCategoryId != null
                ? this.categoryPanel.getNode(this.iconModeCategoryId) : null;
        boolean showDomainTabs = !this.collapsed && !this.iconMode;
        CategoryNavigationRenderer.drawShell(font, x, y, width, height);
        CategoryNavigationRenderer.drawHeader(font, x, y, width, this.collapsed,
                Text.groupName(CategoryClientStorage.get().getCurrentGroupName()), showDomainTabs ? null : hint,
                iconTarget, this.iconModeCategoryName);
        if (this.collapsed) {
            CategoryNavigationRenderer.drawCollapsedDomainCycle(font, x, y, this.getCategoryDomain(),
                    this.showAllDomains);
        } else if (showDomainTabs) {
            CategoryNavigationRenderer.drawDomainTabs(font, x, y, width, this.getCategoryDomain());
        }
        if (this.categoriesVisible()) {
            this.scroll = CategoryNavigationRenderer.drawTree(font, this.categoryPanel, x, y, width, height,
                    this.railTreeTop(), this.scroll, this.collapsed);
        }
        CategoryNavigationRenderer.drawFooter(font, x, y, width, height, this.collapsed);
    }

    private void redrawNativeButtons(GuiContainer gui, int mouseX, int mouseY) {
        Object list = this.fieldValue(gui, "buttonList", "field_146292_n");
        if (!(list instanceof Iterable)) return;
        for (Object value : (Iterable<?>) list) {
            if (!(value instanceof net.minecraft.client.gui.GuiButton)) continue;
            ((net.minecraft.client.gui.GuiButton) value).drawButton(Minecraft.getMinecraft(), mouseX, mouseY);
        }
    }

    private CategoryPanel.Row rowAt(GuiContainer gui, int mouseX, int mouseY) {
        if (this.categoryPanel == null || !this.categoriesVisible()) return null;
        int x = this.railX(gui);
        int y = this.railTop(gui);
        int top = y + this.railTreeTop();
        if (mouseX < x || mouseX >= x + this.railWidth(gui)
                || mouseY < top || mouseY >= top + this.railVisibleRows(gui) * CategoryNavigationRenderer.ROW_HEIGHT) {
            return null;
        }
        int index = this.scroll + (mouseY - top) / CategoryNavigationRenderer.ROW_HEIGHT;
        List<CategoryPanel.Row> rows = this.collapsed
                ? this.categoryPanel.getRailRows() : this.categoryPanel.getTreeRows();
        return index >= 0 && index < rows.size() ? rows.get(index) : null;
    }

    @Override
    public boolean mouseClicked(GuiContainer gui, int mouseX, int mouseY, int button) {
        if (!this.isTarget(gui)) return false;
        this.ensureState((GuiMEMonitorable) gui);
        if (button == 0 && this.isOverToggle(gui, mouseX, mouseY)) {
            if (this.collapsed && this.showAllDomains) {
                this.showAllDomains = false;
            }
            this.collapsed = !this.collapsed;
            this.scroll = 0;
            return true;
        }
        if ((button == 0 || button == 1) && this.collapsed && !this.iconMode
                && CategoryNavigationRenderer.isOverCollapsedDomainCycle(mouseX, mouseY,
                        this.railX(gui), this.railTop(gui))) {
            this.cycleCollapsedDomain(button == 0);
            return true;
        }
        if (button == 0 && !this.collapsed && !this.iconMode) {
            CategoryDomain domain = CategoryNavigationRenderer.domainAt(mouseX, mouseY,
                    this.railX(gui), this.railTop(gui), this.railWidth(gui));
            if (domain != null) {
                this.selectDomain(domain);
                return true;
            }
        }
        if (button == 0 && !this.collapsed) {
            int headerX = this.railX(gui);
            int headerY = this.railTop(gui);
            if (mouseX >= headerX + 24 && mouseX < headerX + this.railWidth(gui) - 20
                    && mouseY >= headerY + 5 && mouseY < headerY + 19) {
                this.openGroupSelector(this.screen);
                return true;
            }
        }
        if (button == 0) {
            int fx = this.railX(gui);
            int fy = this.railTop(gui) + this.railHeight(gui) - 30;
            int width = this.railWidth(gui);
            if (mouseY >= fy && mouseY < fy + 18) {
                if (this.collapsed) {
                    if (mouseX >= fx + 8 && mouseX < fx + width - 8) {
                        this.openCategoryManager();
                        return true;
                    }
                } else {
                    int bw = Math.max(1, (width - 24) / 2);
                    if (mouseX >= fx + 8 && mouseX < fx + 8 + bw) {
                        if (this.iconMode) {
                            this.clearIconMode();
                            this.setCategoryFeedback(Text.tr("\u5df2\u53d6\u6d88\u8bbe\u7f6e\u56fe\u6807"), false);
                        } else {
                            this.beginIconMode();
                        }
                        return true;
                    }
                    if (mouseX >= fx + 14 + bw && mouseX < fx + 14 + bw + bw) {
                        this.openCategoryManager();
                        return true;
                    }
                }
            }
        }
        if (this.addModeCategoryId != null && button == 0 && !this.isOverRail(gui, mouseX, mouseY)) {
            IAEStack<?> virtual = this.virtualStackAt(gui, mouseX, mouseY);
            if (virtual != null) {
                this.addAeStackToCategory(virtual);
            } else {
                ItemStack stack = codechicken.nei.guihook.GuiContainerManager.getStackMouseOver(gui);
                if (stack != null) {
                    this.addItemFromStack(stack);
                } else {
                    this.setCategoryFeedback(Text.tr("\u8bf7\u70b9\u51fb\u4e00\u4e2a\u7269\u54c1\u6216\u6d41\u4f53"), true);
                }
            }
            return true;
        }
        if (this.iconMode && button == 0 && !this.isOverRail(gui, mouseX, mouseY)) {
            IAEStack<?> virtual = this.virtualStackAt(gui, mouseX, mouseY);
            if (virtual != null) {
                this.setIconFromAeStack(virtual);
            } else {
                ItemStack stack = codechicken.nei.guihook.GuiContainerManager.getStackMouseOver(gui);
                if (stack != null) {
                    this.setIconFromStack(stack);
                } else {
                    this.setCategoryFeedback(Text.tr("\u8bf7\u70b9\u51fb\u4e00\u4e2a\u5f53\u524d\u57df\u7684\u6837\u672c"), true);
                }
            }
            return true;
        }
        CategoryPanel.Row row = this.rowAt(gui, mouseX, mouseY);
        if (row != null && button == 0) {
            if (row.favoriteHeader) {
                this.categoryPanel.toggleFavoritesCollapsed();
                return true;
            }
            if (row.category == null) return true;
            if (!this.collapsed && row.hasChildren && mouseX <= this.railX(gui) + 26) {
                this.categoryPanel.toggleExpanded(row.category.getId());
                return true;
            }
            this.categoryPanel.selectCategory(row.category.getId());
            this.scroll = 0;
            return true;
        }
        return this.isOverRail(gui, mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(GuiContainer gui, int mouseX, int mouseY, int scroll) {
        if (!this.isTarget(gui)) return false;
        this.ensureState((GuiMEMonitorable) gui);
        if (!this.isOverRail(gui, mouseX, mouseY)) return false;
        this.scroll += scroll > 0 ? -1 : 1;
        return true;
    }

    private boolean isOverRail(GuiContainer gui, int mouseX, int mouseY) {
        int x = this.railX(gui);
        int y = this.railTop(gui);
        return mouseX >= x && mouseX < x + this.railWidth(gui)
                && mouseY >= y && mouseY < y + this.railHeight(gui);
    }

    @Override
    public void onMouseClicked(GuiContainer gui, int mouseX, int mouseY, int button) {
    }

    @Override
    public void onMouseUp(GuiContainer gui, int mouseX, int mouseY, int button) {
    }

    @Override
    public void onMouseScrolled(GuiContainer gui, int mouseX, int mouseY, int scroll) {
    }

    @Override
    public void onMouseDragged(GuiContainer gui, int mouseX, int mouseY, int button, long time) {
    }

    @Override
    public boolean keyTyped(GuiContainer gui, char typedChar, int keyCode) {
        if (!this.isTarget(gui)) return false;
        if (this.neiHoverCategoryId != null) {
            if (keyCode == 1) {
                this.clearNeiHoverMode();
                this.clearAddMode();
            } else if (keyCode == 49) {
                this.addHoveredNeiItem();
            } else if (keyCode == 30) {
                String target = this.neiHoverCategoryId;
                this.openAttributeEditor(target, this.screen);
            }
            return true;
        }
        if (this.iconMode && keyCode == 1) {
            this.clearIconMode();
            this.setCategoryFeedback(Text.tr("\u5df2\u53d6\u6d88\u8bbe\u7f6e\u56fe\u6807"), false);
            return true;
        }
        if (this.addModeCategoryId != null && keyCode == 1) {
            this.clearAddMode();
            this.setCategoryFeedback(Text.tr("\u5df2\u53d6\u6d88\u6dfb\u52a0"), false);
            return true;
        }
        return false;
    }

    @Override
    public void onKeyTyped(GuiContainer gui, char typedChar, int keyCode) {
    }

    @Override
    public boolean lastKeyTyped(GuiContainer gui, char typedChar, int keyCode) {
        return false;
    }

    private static final java.util.Set<Class<?>> LOGGED_DRAW_SCREENS = new java.util.HashSet<Class<?>>();

    @Override
    public void onPreDraw(GuiContainer gui) {
        Class<?> type = gui.getClass();
        if (LOGGED_DRAW_SCREENS.add(type)) {
            System.out.println("[aecategories-rc2] NEI draw hook screen: " + type.getName());
        }
        if (!this.isTarget(gui)) {
            this.restoreNeiSqueeze();
            return;
        }
        GuiMEMonitorable crafting = (GuiMEMonitorable) gui;
        this.ensureState(crafting);
        this.restoreNeiSqueeze();
        this.applyLayout(crafting);
        this.applyFilter(crafting);
        this.applyNeiSqueeze(crafting);
    }

    @Override
    public void renderObjects(GuiContainer gui, int mouseX, int mouseY) {
    }

    @Override
    public void postRenderObjects(GuiContainer gui, int mouseX, int mouseY) {
        if (!this.isTarget(gui)) return;
        GuiMEMonitorable crafting = (GuiMEMonitorable) gui;
        this.ensureState(crafting);
        // NEI's GuiContainerManager.renderObjects translates the matrix by
        // (-guiLeft, -guiTop, 200) before invoking draw handlers. Draw in the
        // same local coordinate space; postRenderObjects is the last handler
        // phase and therefore remains visible above the native item drawing.
        boolean colorArray = GL11.glIsEnabled(GL11.GL_COLOR_ARRAY);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        if (colorArray) GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
        if (lighting) GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.drawRail(crafting, 0, 0);
        this.redrawNativeButtons(crafting, mouseX, mouseY);
        if (lighting) GL11.glEnable(GL11.GL_LIGHTING);
        if (colorArray) GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
        if (!this.loggedPost) {
            this.loggedPost = true;
            System.out.println("[aecategories-rc2] NEI postRenderObjects rail drawn");
        }
    }

    @Override
    public void renderSlotUnderlay(GuiContainer gui, net.minecraft.inventory.Slot slot) {
    }

    @Override
    public void renderSlotOverlay(GuiContainer gui, net.minecraft.inventory.Slot slot) {
    }

    @Override
    public VisiblityData modifyVisiblity(GuiContainer gui, VisiblityData data) {
        if (isSupportedScreen(gui)) {
            if (!this.collapsed) {
                data.showNEI = false;
                data.showItemPanel = false;
                data.showBookmarkPanel = false;
                data.showItemSection = false;
                data.showSearchSection = false;
                data.showWidgets = false;
            } else if (this.hideBookmarkWhenCollapsed) {
                // Keep the primary NEI item panel usable. Only the secondary
                // bookmark rail gives way when the collapsed layout is tight.
                data.showBookmarkPanel = false;
            }
        }
        return data;
    }

    @Override
    public Iterable<Integer> getItemSpawnSlots(GuiContainer gui, ItemStack item) {
        return null;
    }

    @Override
    public List<TaggedInventoryArea> getInventoryAreas(GuiContainer gui) {
        return null;
    }

    @Override
    public boolean handleDragNDrop(GuiContainer gui, int mouseX, int mouseY, ItemStack draggedStack, int button) {
        if (!this.isTarget(gui) || draggedStack == null) return false;
        this.ensureState((GuiMEMonitorable) gui);
        if (this.iconMode) {
            if (this.isOverRail(gui, mouseX, mouseY)) {
                this.setIconFromStack(draggedStack);
                return true;
            }
            return false;
        }
        if (this.addModeCategoryId != null) {
            this.addItemFromStack(draggedStack);
            return true;
        }
        if (this.neiHoverCategoryId != null) {
            CategoryDomain domain = this.getCategoryDomain();
            if (domain != CategoryDomain.ITEM) {
                IAEStack<?> ae = this.stackFromContainerItem(draggedStack, domain);
                if (ae != null) {
                    this.addAeStackToCategory(this.neiHoverCategoryId, this.neiHoverCategoryName, ae);
                }
            } else {
                this.addStackToCategory(this.neiHoverCategoryId, this.neiHoverCategoryName, draggedStack);
            }
            return true;
        }
        if (!this.isOverRail(gui, mouseX, mouseY)) return false;
        String selected = this.categoryPanel.getSelectedId();
        GenericCategory<?> category = this.categoryPanel.getNode(selected);
        if (category == null || category.isSystem()) {
            this.setCategoryFeedback(Text.tr("\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"), true);
            return true;
        }
        this.addStackToCategory(category.getId(), category.getName(), draggedStack);
        return true;
    }

    @Override
    public boolean hideItemPanelSlot(GuiContainer gui, int slotX, int slotY, int slotWidth, int slotHeight) {
        return false;
    }

    private static final class NeiPanelState {
        final PanelWidget panel;
        final int x;
        final int width;
        final int gridLeft;
        final int gridTop;
        final int gridWidth;
        final int gridHeight;

        NeiPanelState(PanelWidget panel, int x, int width, int gridLeft, int gridTop,
                int gridWidth, int gridHeight) {
            this.panel = panel;
            this.x = x;
            this.width = width;
            this.gridLeft = gridLeft;
            this.gridTop = gridTop;
            this.gridWidth = gridWidth;
            this.gridHeight = gridHeight;
        }
    }
}
