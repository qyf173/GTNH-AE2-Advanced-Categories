/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  cpw.mods.fml.common.registry.GameRegistry
 *  cpw.mods.fml.relauncher.Side
 *  cpw.mods.fml.relauncher.SideOnly
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.FontRenderer
 *  net.minecraft.client.gui.GuiScreen
 *  net.minecraft.client.gui.GuiTextField
 *  net.minecraft.item.Item
 *  net.minecraft.item.ItemStack
 *  org.lwjgl.input.Keyboard
 */
package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.Category;
import dev.gtnh.aecategories.core.category.CategoryIcon;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.CategoryMembershipService;
import dev.gtnh.aecategories.core.category.EssentiaKey;
import dev.gtnh.aecategories.core.category.FluidKey;
import dev.gtnh.aecategories.core.category.GenericCategory;
import dev.gtnh.aecategories.core.category.GenericCategoryStore;
import dev.gtnh.aecategories.core.category.GenericEditSession;
import dev.gtnh.aecategories.core.category.GenericMembershipResult;
import dev.gtnh.aecategories.core.category.GenericMembershipService;
import dev.gtnh.aecategories.core.category.ItemEditSession;
import dev.gtnh.aecategories.core.category.BatchEditResult;
import dev.gtnh.aecategories.core.category.CategorySaveHandler;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.ItemKey;
import dev.gtnh.aecategories.core.category.ItemView;
import dev.gtnh.aecategories.core.category.MembershipResult;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;

@SideOnly(value=Side.CLIENT)
public final class CategoryPanel {
    private static final int ROW_HEIGHT = 18;
    private final CategoryClientStorage storage;
    private final UniverseProvider universeProvider;
    private final List<ItemRow> itemRows = new ArrayList<ItemRow>();
    private final List<ItemRow> displayRows = new ArrayList<ItemRow>();
    private final Set<CategoryKey> removeSelection = new LinkedHashSet<CategoryKey>();
    private final Set<String> expandedNameGroups = new LinkedHashSet<String>();
    private GuiTextField memberSearchField;
    private String memberSearchText = "";
    private GuiTextField categorySearchField;
    private String categorySearchText = "";
    private boolean removeMode;
    private boolean duplicateNames;
    private final Set<String> expanded = new LinkedHashSet<String>();
    private final List<Row> rows = new ArrayList<Row>();
    private CategoryStore store;
    private CategoryGroup group;
    private CategoryDomain domain = CategoryDomain.ITEM;
    private CategoryDomain treeDomain;
    private final Map<CategoryDomain, String> selections = new EnumMap<>(CategoryDomain.class);
    private final Map<CategoryDomain, LinkedHashSet<String>> selectedSets = new EnumMap<>(CategoryDomain.class);
    private final Map<CategoryDomain, String> selectionAnchors = new EnumMap<>(CategoryDomain.class);
    private final Map<CategoryDomain, Boolean> intersectionModes = new EnumMap<>(CategoryDomain.class);
    private final Map<CategoryKey, String> labels = new HashMap<>();
    private final Map<CategoryGroup, ItemEditSession> itemSessions = new IdentityHashMap<>();
    private final Map<CategoryGroup, GenericEditSession<FluidKey>> fluidSessions = new IdentityHashMap<>();
    private final Map<CategoryGroup, GenericEditSession<EssentiaKey>> essentiaSessions = new IdentityHashMap<>();
    private GenericCategory<?> allNode;
    private GenericCategory<?> uncategorizedNode;
    private String treeContext;
    private String selectedId = "system:all";
    private boolean open;
    private int lastMouseX;
    private int lastMouseY;
    private boolean inputActive;
    private InputMode inputMode = InputMode.NONE;
    private String inputText = "";
    private int inputCursor;
    private char lastInputChar;
    private int lastInputKey;
    private long lastInputAt;
    private String inputParentId;
    private String inputRenameId;
    private boolean deleteConfirm;
    private String deleteId;
    private boolean moveMode;
    private String moveId;
    private int scroll;
    private String message;
    private boolean messageError;
    private int x;
    private int y;
    private int width;
    private int height;
    private int listTop;
    private int listBottom;
    private int visibleRows;
    private boolean itemMode;
    private boolean itemRowsDirty = true;
    private int itemScroll;
    private String pendingAddCategoryId;
    private String pendingNeiCategoryId;
    private String pendingAttributeCategoryId;
    private String pendingAttributeBatchCategoryId;
    private String pendingIconPickerCategoryId;
    private boolean conditionMode;
    private String conditionText = "";
    private int conditionCursor;
    private GuiTextField nativeInput;
    private boolean pendingGroupPicker;
    private boolean addSourceMode;
    private boolean sortMode;
    private boolean sortConfirmName;
    private boolean favoritesCollapsed;
    private boolean batchMenuOpen;
    private boolean batchTargetPicker;
    private boolean batchRemoveAllConfirm;
    private boolean batchTargetMove;
    private final Set<String> batchTargets = new LinkedHashSet<String>();
    private int batchTargetScroll;
    private CategoryKey lookupHoverKey;
    private String lookupHoverLabel;
    private CategoryKey pendingLookupKey;
    private String pendingLookupLabel;
    private List<CategoryKey> pendingLookupKeys;
    private List<String> pendingLookupLabels;
    public boolean takePendingGroupPicker() {
        boolean value = this.pendingGroupPicker;
        this.pendingGroupPicker = false;
        return value;
    }

    public String takePendingAttributeCategoryId() {
        String id = this.pendingAttributeCategoryId;
        this.pendingAttributeCategoryId = null;
        return id;
    }

    public String takePendingAttributeBatchCategoryId() {
        String id = this.pendingAttributeBatchCategoryId;
        this.pendingAttributeBatchCategoryId = null;
        return id;
    }

    public String takePendingIconPickerCategoryId() {
        String id = this.pendingIconPickerCategoryId;
        this.pendingIconPickerCategoryId = null;
        return id;
    }

    public CategoryPanel(CategoryClientStorage storage) {
        this(storage, null);
    }

    public CategoryPanel(CategoryClientStorage storage, UniverseProvider universeProvider) {
        this.storage = storage;
        this.universeProvider = universeProvider;
        this.refreshStore();
    }

    public boolean isOpen() {
        return this.open;
    }

    public void setDomain(CategoryDomain domain) {
        this.domain = domain == null ? CategoryDomain.ITEM : domain;
        this.refreshStore();
    }

    private void switchManagerDomain(CategoryDomain domain) {
        if (domain == null || domain == this.domain) return;
        this.itemMode = false;
        this.removeMode = false;
        this.removeSelection.clear();
        this.addSourceMode = false;
        this.conditionMode = false;
        this.inputActive = false;
        this.deleteConfirm = false;
        this.moveMode = false;
        this.sortMode = false;
        this.batchMenuOpen = false;
        this.batchTargetPicker = false;
        this.batchRemoveAllConfirm = false;
        this.pendingAddCategoryId = null;
        this.pendingNeiCategoryId = null;
        this.pendingAttributeCategoryId = null;
        this.pendingAttributeBatchCategoryId = null;
        this.pendingIconPickerCategoryId = null;
        this.categorySearchText = "";
        if (this.categorySearchField != null) this.categorySearchField.setText("");
        this.setDomain(domain);
        this.scroll = 0;
        this.itemScroll = 0;
        this.message = null;
        this.itemRowsDirty = true;
    }

    private String selectionLabel(CategoryKey key) {
        if (this.itemRowsDirty) this.buildItemRows();
        for (ItemRow row : this.itemRows) {
            if (!row.groupHeader && key.equals(row.key)) {
                if (this.isDisplayLabel(key, row.label)) return row.label;
            }
            if (row.groupHeader && row.variants != null) {
                for (ItemRow variant : row.variants) {
                    if (key.equals(variant.key) && this.isDisplayLabel(key, variant.label)) {
                        return variant.label;
                    }
                }
            }
        }
        String label = this.labels.get(key);
        if (this.isDisplayLabel(key, label)) return label;
        return String.valueOf(key);
    }

    private boolean isDisplayLabel(CategoryKey key, String label) {
        if (label == null || label.trim().isEmpty()) return false;
        return !label.equals(String.valueOf(key)) && !label.equals(key.canonical());
    }

    public void rememberLabel(CategoryKey key, String label) {
        if (!(key instanceof ItemKey || key instanceof FluidKey || key instanceof EssentiaKey)
                || label == null || label.trim().isEmpty()) return;
        if (label.equals(String.valueOf(key)) || label.equals(key.canonical())) return;
        if (!label.equals(this.labels.put(key, label))) this.itemRowsDirty = true;
    }

    public GenericCategory<?> selectedNode(String id) {
        this.refreshStore();
        return this.node(id);
    }

    public GenericCategory<?> getNode(String id) {
        this.refreshStore();
        return this.node(id);
    }

    public CategoryDomain getDomain() {
        return this.domain;
    }

    public CategoryKey takePendingLookupKey() {
        CategoryKey value = this.pendingLookupKey;
        this.pendingLookupKey = null;
        this.pendingLookupLabel = null;
        return value;
    }

    public String getPendingLookupLabel() {
        return this.pendingLookupLabel;
    }

    public List<CategoryKey> takePendingLookupKeys() {
        List<CategoryKey> value = this.pendingLookupKeys;
        this.pendingLookupKeys = null;
        this.pendingLookupLabels = null;
        return value;
    }

    public List<String> getPendingLookupLabels() {
        return this.pendingLookupLabels;
    }

    public String getSelectedId() {
        this.refreshStore();
        return this.selectedId;
    }

    public Set<String> getSelectedIds() {
        this.refreshStore();
        return Collections.singleton(this.selectedId);
    }

    public int getSelectionCount() {
        return 1;
    }

    public boolean isCategorySelected(String id) {
        this.refreshStore();
        return this.selectedId.equals(id);
    }

    public boolean isIntersection() {
        return false;
    }

    public void selectCategory(String id) {
        this.selectCategory(id, false, false);
    }

    public void selectCategory(String id, boolean ctrl, boolean shift) {
        this.refreshStore();
        if (this.node(id) == null) return;
        this.setSingleSelection(id);
        this.ensureExpanded(id);
    }

    private LinkedHashSet<String> currentSelection() {
        LinkedHashSet<String> selected = this.selectedSets.get(this.domain);
        if (selected == null) {
            selected = new LinkedHashSet<String>();
            this.selectedSets.put(this.domain, selected);
        }
        if (selected.isEmpty()) selected.add(CategoryStore.SYSTEM_ALL);
        return selected;
    }

    public CategoryStore getStore() {
        this.refreshStore();
        return this.store;
    }

    public boolean saveNow() {
        return this.storage.save();
    }

    private CategorySaveHandler saveHandler() {
        return new CategorySaveHandler() {
            @Override public boolean save() { return CategoryPanel.this.storage.save(); }
        };
    }

    private ItemEditSession itemSession() {
        CategoryGroup current = this.storage.getCurrentGroup();
        ItemEditSession session = this.itemSessions.get(current);
        if (session == null) {
            session = new ItemEditSession(current.getItem(), this.saveHandler());
            this.itemSessions.put(current, session);
        }
        return session;
    }

    private GenericEditSession<FluidKey> fluidSession() {
        CategoryGroup current = this.storage.getCurrentGroup();
        GenericEditSession<FluidKey> session = this.fluidSessions.get(current);
        if (session == null) {
            session = new GenericEditSession<FluidKey>(current.getFluid(), this.saveHandler());
            this.fluidSessions.put(current, session);
        }
        return session;
    }

    private GenericEditSession<EssentiaKey> essentiaSession() {
        CategoryGroup current = this.storage.getCurrentGroup();
        GenericEditSession<EssentiaKey> session = this.essentiaSessions.get(current);
        if (session == null) {
            session = new GenericEditSession<EssentiaKey>(current.getEssentia(), this.saveHandler());
            this.essentiaSessions.put(current, session);
        }
        return session;
    }

    public boolean canUndo() {
        CategoryGroup current = this.storage.getCurrentGroup();
        if (this.domain == CategoryDomain.ITEM) {
            ItemEditSession s = this.itemSessions.get(current);
            return s != null && s.canUndo();
        }
        if (this.domain == CategoryDomain.FLUID) {
            GenericEditSession<FluidKey> s = this.fluidSessions.get(current);
            return s != null && s.canUndo();
        }
        GenericEditSession<EssentiaKey> s = this.essentiaSessions.get(current);
        return s != null && s.canUndo();
    }

    public boolean canRedo() {
        CategoryGroup current = this.storage.getCurrentGroup();
        if (this.domain == CategoryDomain.ITEM) {
            ItemEditSession s = this.itemSessions.get(current);
            return s != null && s.canRedo();
        }
        if (this.domain == CategoryDomain.FLUID) {
            GenericEditSession<FluidKey> s = this.fluidSessions.get(current);
            return s != null && s.canRedo();
        }
        GenericEditSession<EssentiaKey> s = this.essentiaSessions.get(current);
        return s != null && s.canRedo();
    }

    public boolean undo() {
        this.refreshStore();
        boolean ok;
        if (this.domain == CategoryDomain.ITEM) ok = this.itemSession().undo();
        else if (this.domain == CategoryDomain.FLUID) ok = this.fluidSession().undo();
        else ok = this.essentiaSession().undo();
        this.itemRowsDirty = true;
        this.message = ok ? Text.tr("\u5df2\u64a4\u9500") : Text.tr("\u65e0\u53ef\u64a4\u9500\u64cd\u4f5c\u6216\u4fdd\u5b58\u5931\u8d25");
        this.messageError = !ok;
        return ok;
    }

    public boolean redo() {
        this.refreshStore();
        boolean ok;
        if (this.domain == CategoryDomain.ITEM) ok = this.itemSession().redo();
        else if (this.domain == CategoryDomain.FLUID) ok = this.fluidSession().redo();
        else ok = this.essentiaSession().redo();
        this.itemRowsDirty = true;
        this.message = ok ? Text.tr("\u5df2\u91cd\u505a") : Text.tr("\u65e0\u53ef\u91cd\u505a\u64cd\u4f5c\u6216\u4fdd\u5b58\u5931\u8d25");
        this.messageError = !ok;
        return ok;
    }

    private Object captureDomainSnapshot() {
        if (this.domain == CategoryDomain.ITEM) return this.itemSession().capture();
        if (this.domain == CategoryDomain.FLUID) return this.fluidSession().capture();
        return this.essentiaSession().capture();
    }

    @SuppressWarnings("unchecked")
    private void recordDomainEdit(Object before) {
        if (before == null) return;
        if (this.domain == CategoryDomain.ITEM) this.itemSession().recordEdit((CategoryStore.Snapshot) before);
        else if (this.domain == CategoryDomain.FLUID) {
            this.fluidSession().recordEdit((GenericCategoryStore.Snapshot<FluidKey>) before);
        } else this.essentiaSession().recordEdit((GenericCategoryStore.Snapshot<EssentiaKey>) before);
        this.itemRowsDirty = true;
    }

    @SuppressWarnings("unchecked")
    private void restoreDomainSnapshot(Object before) {
        if (before == null) return;
        if (this.domain == CategoryDomain.ITEM) this.itemSession().restore((CategoryStore.Snapshot) before);
        else if (this.domain == CategoryDomain.FLUID) {
            this.fluidSession().restore((GenericCategoryStore.Snapshot<FluidKey>) before);
        } else this.essentiaSession().restore((GenericCategoryStore.Snapshot<EssentiaKey>) before);
    }

    /** Add attribute-filtered current members to the existing batch selection (no save/history). */
    public int selectAttributeBatch(String categoryId, java.util.Collection<ItemKey> keys,
            java.util.Map<ItemKey, String> labels) {
        this.refreshStore();
        if (this.domain != CategoryDomain.ITEM || categoryId == null || keys == null) return 0;
        if (labels != null) for (java.util.Map.Entry<ItemKey, String> e : labels.entrySet()) {
            this.rememberLabel(e.getKey(), e.getValue());
        }
        List<ItemView> universe = this.universeProvider == null
                ? new ArrayList<ItemView>() : this.universeProvider.get();
        java.util.Set<ItemKey> current = new java.util.HashSet<ItemKey>();
        for (ItemView view : this.store.effectiveItems(categoryId, universe)) {
            if (view != null) current.add(view.getKey());
        }
        int added = 0;
        for (ItemKey key : keys) if (current.contains(key) && this.removeSelection.add(key)) added++;
        if (added > 0) {
            this.removeMode = true;
            this.batchMenuOpen = false;
            this.message = Text.tr("已按属性选择 ") + added + Text.tr(" 个成员，可继续批量操作");
            this.messageError = false;
            this.itemRowsDirty = true;
        }
        return added;
    }

    /** Add attribute-filtered current fluid members to the existing batch selection. */
    public int selectFluidAttributeBatch(String categoryId, java.util.Collection<FluidKey> keys,
            java.util.Map<FluidKey, String> labels) {
        this.refreshStore();
        if (this.domain != CategoryDomain.FLUID || categoryId == null || keys == null) return 0;
        if (labels != null) for (java.util.Map.Entry<FluidKey, String> e : labels.entrySet()) {
            this.rememberLabel(e.getKey(), e.getValue());
        }
        GenericCategoryStore<FluidKey> tree = this.group.getFluid();
        GenericCategory<FluidKey> selected = tree.get(categoryId);
        if (selected == null) return 0;
        java.util.Set<FluidKey> current = new java.util.LinkedHashSet<FluidKey>();
        current.addAll(selected.getManualItems());
        for (GenericCategory<FluidKey> category : tree.getCategories()) {
            current.addAll(category.getManualItems());
        }
        int added = 0;
        for (FluidKey key : keys) {
            if (current.contains(key) && tree.accepts(categoryId, key)
                    && this.removeSelection.add(key)) {
                added++;
            }
        }
        if (added > 0) {
            this.removeMode = true;
            this.batchMenuOpen = false;
            this.message = Text.tr("\u5df2\u6309\u6d41\u4f53\u5c5e\u6027\u9009\u62e9 ") + added
                    + Text.tr(" \u4e2a\u6210\u5458\uff0c\u53ef\u7ee7\u7eed\u6279\u91cf\u64cd\u4f5c");
            this.messageError = false;
            this.itemRowsDirty = true;
        }
        return added;
    }

    public BatchEditResult addMembers(String categoryId, java.util.Collection<ItemKey> keys) {
        BatchEditResult result = this.itemSession().addToCategories(keys, Collections.singletonList(categoryId));
        this.applyBatchResult(result);
        return result;
    }

    public BatchEditResult addDomainMember(CategoryDomain targetDomain, String categoryId, CategoryKey key) {
        BatchEditResult result;
        if (targetDomain == CategoryDomain.FLUID && key instanceof FluidKey) {
            result = this.fluidSession().addToCategories(Collections.<FluidKey>singletonList((FluidKey) key),
                    Collections.singletonList(categoryId));
        } else if (targetDomain == CategoryDomain.ESSENTIA && key instanceof EssentiaKey) {
            result = this.essentiaSession().addToCategories(Collections.<EssentiaKey>singletonList((EssentiaKey) key),
                    Collections.singletonList(categoryId));
        } else if (targetDomain == CategoryDomain.ITEM && key instanceof ItemKey) {
            result = this.itemSession().addToCategories(Collections.singletonList((ItemKey) key),
                    Collections.singletonList(categoryId));
        } else {
            result = new BatchEditResult(false, false, "wrong resource domain", 1, 0, 0, 1,
                    Collections.<String, Integer>emptyMap());
        }
        this.applyBatchResult(result);
        return result;
    }

    private void applyBatchResult(BatchEditResult result) {
        this.itemRowsDirty = true;
        this.message = result.message;
        this.messageError = !result.changed();
    }

    /** Applies all reverse-lookup toggles in one save and one history entry. */
    public BatchEditResult applyReverseMembership(CategoryKey key, Map<String, Boolean> desired) {
        this.refreshStore();
        if (key == null || desired == null || desired.isEmpty()) {
            return new BatchEditResult(false, false, "no changes", 0, 0, 0, 0,
                    Collections.<String, Integer>emptyMap());
        }
        Object before = this.captureDomainSnapshot();
        int changes = 0;
        int failed = 0;
        Map<String, Integer> byCategory = new LinkedHashMap<String, Integer>();
        if (this.domain == CategoryDomain.ITEM && key instanceof ItemKey) {
            ItemKey itemKey = (ItemKey) key;
            for (Map.Entry<String, Boolean> entry : desired.entrySet()) {
                Category category = this.store.get(entry.getKey());
                if (category == null || category.isSystem()) { failed++; continue; }
                boolean changed;
                if (entry.getValue()) {
                    boolean was = category.getManualItems().contains(itemKey) && !category.isExcluded(itemKey);
                    category.addManualItem(itemKey);
                    category.removeExcludedItem(itemKey);
                    changed = !was;
                } else {
                    boolean manual = category.getManualItems().contains(itemKey);
                    boolean descendant = this.store.containsInDescendants(category, itemKey, null);
                    if (!manual && descendant && category.isExcluded(itemKey)) changed = false;
                    else if (!manual && !descendant) changed = false;
                    else {
                        if (manual) category.removeManualItem(itemKey);
                        if (descendant) category.addExcludedItem(itemKey);
                        changed = true;
                    }
                }
                if (changed) { changes++; byCategory.put(category.getId(), 1); }
            }
        } else if (this.domain == CategoryDomain.FLUID && key instanceof FluidKey) {
            for (Map.Entry<String, Boolean> entry : desired.entrySet()) {
                GenericCategory<FluidKey> category = this.group.getFluid().get(entry.getKey());
                boolean changed = this.changeGeneric(category, (FluidKey) key, entry.getValue());
                if (changed) { changes++; byCategory.put(entry.getKey(), 1); }
            }
        } else if (this.domain == CategoryDomain.ESSENTIA && key instanceof EssentiaKey) {
            for (Map.Entry<String, Boolean> entry : desired.entrySet()) {
                GenericCategory<EssentiaKey> category = this.group.getEssentia().get(entry.getKey());
                boolean changed = this.changeGeneric(category, (EssentiaKey) key, entry.getValue());
                if (changed) { changes++; byCategory.put(entry.getKey(), 1); }
            }
        } else {
            failed++;
        }
        if (changes == 0) {
            this.restoreDomainSnapshot(before);
            return new BatchEditResult(false, false, "no changes", 1, 0, 0, failed, byCategory);
        }
        if (!this.storage.save()) {
            this.restoreDomainSnapshot(before);
            return new BatchEditResult(false, true, "save failed and rolled back", 1, 0, 0, failed, byCategory);
        }
        this.recordDomainEdit(before);
        BatchEditResult result = new BatchEditResult(true, false, "saved reverse lookup changes", 1, changes, 0,
                failed, byCategory);
        this.message = result.message;
        this.messageError = false;
        this.itemRowsDirty = true;
        return result;
    }

    private <K extends CategoryKey> boolean changeGeneric(GenericCategory<K> category, K key, boolean present) {
        if (category == null || key == null) return false;
        if (present) {
            boolean was = category.getManualItems().contains(key) && !category.isExcluded(key);
            category.addManualItem(key);
            category.removeExcludedItem(key);
            return !was;
        }
        boolean manual = category.getManualItems().contains(key);
        boolean descendant = this.domain == CategoryDomain.FLUID
                ? this.group.getFluid().containsInDescendants(category.getId(), (FluidKey) key)
                : this.group.getEssentia().containsInDescendants(category.getId(), (EssentiaKey) key);
        if (!manual && descendant && category.isExcluded(key)) return false;
        if (!manual && !descendant) return false;
        if (manual) category.removeManualItem(key);
        if (descendant) category.addExcludedItem(key);
        return true;
    }

    public GenericCategory<?> singleNormalNode() {
        this.refreshStore();
        if (this.getSelectionCount() != 1) return null;
        GenericCategory<?> category = this.node(this.selectedId);
        return category == null || category.isSystem() ? null : category;
    }

    private List<? extends GenericCategory<?>> allCategories() {
        if (this.domain == CategoryDomain.ITEM) return this.store.getNormalCategories();
        return this.genericStore().getCategories();
    }

    private boolean saveTreeEdit(Object before, String success) {
        if (!this.storage.save()) {
            this.restoreDomainSnapshot(before);
            this.setError(this.storage.getSaveError());
            return false;
        }
        this.recordDomainEdit(before);
        this.message = success;
        this.messageError = false;
        return true;
    }

    public boolean toggleFavorite() {
        GenericCategory<?> category = this.singleNormalNode();
        if (category == null) {
            this.setError(Text.tr("\u8bf7\u5355\u9009\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            return false;
        }
        Object before = this.captureDomainSnapshot();
        boolean next = !category.isFavorite();
        category.setFavorite(next);
        if (next) {
            int order = 0;
            for (GenericCategory<?> other : this.allCategories()) order = Math.max(order, other.getFavoriteOrder() + 1);
            category.setFavoriteOrder(order);
        }
        return this.saveTreeEdit(before, next ? Text.tr("\u5df2\u6536\u85cf") : Text.tr("\u5df2\u53d6\u6d88\u6536\u85cf"));
    }

    /**
     * Set or clear one normal category's visual icon. Identical values never
     * save and never create a history entry; a failed save restores the whole
     * domain snapshot including members, rule, favorite and icon.
     */
    public boolean setIcon(String categoryId, CategoryIcon icon) {
        this.refreshStore();
        GenericCategory<?> category = this.node(categoryId);
        if (category == null || category.isSystem()) {
            this.setError(Text.tr("\u8bf7\u5355\u9009\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            return false;
        }
        if (icon == null ? category.getIcon() == null : icon.equals(category.getIcon())) {
            this.message = Text.tr("\u56fe\u6807\u672a\u53d8\u5316");
            this.messageError = false;
            return true;
        }
        Object before = this.captureDomainSnapshot();
        category.setIcon(icon);
        CategoryIconRenderer.invalidate(icon);
        boolean ok = this.saveTreeEdit(before, icon == null ? Text.tr("\u5df2\u6e05\u9664\u56fe\u6807") : Text.tr("\u5df2\u8bbe\u7f6e\u56fe\u6807"));
        if (!ok) CategoryIconRenderer.invalidate(category.getIcon());
        return ok;
    }

    public boolean setIconFromStack(String categoryId, ItemStack stack) {
        CategoryIcon icon = CategoryIcon.fromStack(stack);
        if (stack != null && icon == null) {
            this.setError(Text.tr("\u8be5\u7269\u54c1\u65e0\u6cd5\u4f5c\u4e3a\u56fe\u6807"));
            return false;
        }
        return this.setIcon(categoryId, icon);
    }

    public boolean clearIcon(String categoryId) {
        return this.setIcon(categoryId, null);
    }

    private void clickIconSlot(int button) {
        GenericCategory<?> selected = this.node(this.selectedId);
        if (selected == null || selected.isSystem()) {
            this.setError(Text.tr("\u8bf7\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack carried = mc == null || mc.thePlayer == null ? null : mc.thePlayer.inventory.getItemStack();
        if (button == 0 && carried == null) {
            this.pendingIconPickerCategoryId = this.selectedId;
        } else if (button == 0) {
            CategoryIcon icon;
            if (this.domain == CategoryDomain.ITEM) {
                icon = CategoryIcon.fromStack(carried);
            } else {
                icon = UnifiedStacks.iconFromContainerItem(carried, this.domain);
                if (icon == null) icon = CategoryIcon.fromStack(carried);
            }
            if (icon == null) this.setError(Text.tr("\u8be5\u7269\u54c1\u65e0\u6cd5\u4f5c\u4e3a\u56fe\u6807"));
            else this.setIcon(this.selectedId, icon);
        } else if (button == 1 && carried == null) {
            this.clearIcon(this.selectedId);
        }
    }

    public boolean reorderSibling(int targetIndex) {
        GenericCategory<?> category = this.singleNormalNode();
        if (category == null) {
            this.setError(Text.tr("\u8bf7\u5355\u9009\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            return false;
        }
        List<? extends GenericCategory<?>> siblings = this.children(category.getParentId());
        int from = siblings.indexOf(category);
        if (from < 0) return false;
        int to = Math.max(0, Math.min(siblings.size() - 1, targetIndex));
        if (from == to) return false;
        List<GenericCategory<?>> ordered = new ArrayList<GenericCategory<?>>(siblings);
        ordered.remove(from);
        ordered.add(to, category);
        Object before = this.captureDomainSnapshot();
        for (int i = 0; i < ordered.size(); i++) ordered.get(i).setOrder(i);
        return this.saveTreeEdit(before, Text.tr("\u5206\u7c7b\u5df2\u6392\u5e8f"));
    }

    public boolean sortSiblingsByName() {
        GenericCategory<?> category = this.singleNormalNode();
        if (category == null) {
            this.setError(Text.tr("\u8bf7\u5355\u9009\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            return false;
        }
        List<GenericCategory<?>> siblings = new ArrayList<GenericCategory<?>>(this.children(category.getParentId()));
        java.util.Collections.sort(siblings, new java.util.Comparator<GenericCategory<?>>() {
            @Override public int compare(GenericCategory<?> a, GenericCategory<?> b) {
                int value = a.getName().compareToIgnoreCase(b.getName());
                return value != 0 ? value : a.getId().compareTo(b.getId());
            }
        });
        Object before = this.captureDomainSnapshot();
        for (int i = 0; i < siblings.size(); i++) siblings.get(i).setOrder(i);
        return this.saveTreeEdit(before, Text.tr("\u5df2\u6309\u540d\u79f0\u6392\u5e8f"));
    }

    private boolean flipFavoriteOrder(int direction) {
        GenericCategory<?> category = this.singleNormalNode();
        if (category == null || !category.isFavorite()) return false;
        List<GenericCategory<?>> favorites = new ArrayList<GenericCategory<?>>();
        for (GenericCategory<?> other : this.allCategories()) if (other.isFavorite()) favorites.add(other);
        java.util.Collections.sort(favorites, new java.util.Comparator<GenericCategory<?>>() {
            @Override public int compare(GenericCategory<?> a, GenericCategory<?> b) {
                int value = Integer.compare(a.getFavoriteOrder(), b.getFavoriteOrder());
                return value != 0 ? value : a.getId().compareTo(b.getId());
            }
        });
        int from = favorites.indexOf(category);
        int to = from + direction;
        if (from < 0 || to < 0 || to >= favorites.size()) return false;
        Object before = this.captureDomainSnapshot();
        java.util.Collections.swap(favorites, from, to);
        for (int i = 0; i < favorites.size(); i++) favorites.get(i).setFavoriteOrder(i);
        return this.saveTreeEdit(before, Text.tr("\u6536\u85cf\u987a\u5e8f\u5df2\u8c03\u6574"));
    }

    public boolean isTextInputActive() {
        return this.inputActive || this.conditionMode;
    }

    public void requestItemRefresh() {
        this.itemRowsDirty = true;
    }

    public String takePendingAddCategoryId() {
        String result = this.pendingAddCategoryId;
        this.pendingAddCategoryId = null;
        return result;
    }

    public String takePendingNeiCategoryId() {
        String result = this.pendingNeiCategoryId;
        this.pendingNeiCategoryId = null;
        return result;
    }

    public String getSelectedName() {
        this.refreshStore();
        LinkedHashSet<String> selected = this.currentSelection();
        if (selected.size() > 1) return Text.tr("\u5df2\u9009 ") + selected.size() + Text.tr(" \u4e2a\u5206\u7c7b");
        GenericCategory<?> category = this.node(this.selectedId);
        return category == null ? Text.tr("\u5168\u90e8\u7269\u54c1") : category.getName();
    }

    public int getCategoryCount(String id) {
        this.refreshStore();
        if (this.domain == CategoryDomain.ITEM) return this.store.effectiveManualCount(id);
        return this.genericStore().effectiveManualCount(id);
    }

    public List<Row> getTreeRows() {
        this.refreshStore();
        this.buildRows();
        return new ArrayList<Row>(this.rows);
    }

    /** Flat rail rows for the collapsed navigation bar; all categories remain reachable. */
    public List<Row> getRailRows() {
        this.refreshStore();
        ArrayList<Row> rail = new ArrayList<Row>();
        rail.add(new Row(this.node(CategoryStore.SYSTEM_ALL), 0, false));
        rail.add(new Row(this.node(CategoryStore.SYSTEM_UNCATEGORIZED), 0, false));
        for (GenericCategory<?> category : this.allCategories()) {
            if (!category.isSystem()) rail.add(new Row(category, 0, false));
        }
        return rail;
    }

    public boolean isExpanded(String id) {
        return this.expanded.contains(id);
    }

    public void toggleFavoritesCollapsed() {
        this.favoritesCollapsed = !this.favoritesCollapsed;
    }

    public void toggleExpanded(String id) {
        if (this.expanded.contains(id)) {
            this.expanded.remove(id);
        } else {
            this.expanded.add(id);
        }
    }

    private void setSingleSelection(String id) {
        this.selectedId = id;
        if (this.domain == CategoryDomain.ITEM) this.storage.setSelectedCategoryId(id);
        this.selections.put(this.domain, id);
        LinkedHashSet<String> selected = this.currentSelection();
        selected.clear();
        selected.add(id);
        this.selectionAnchors.put(this.domain, id);
        this.itemRowsDirty = true;
    }

    public void open() {
        CategoryIconRenderer.clearCache();
        this.refreshStore();
        this.ensureExpanded(this.selectedId);
        this.deleteConfirm = false;
        this.moveMode = false;
        this.inputActive = false;
        this.inputMode = InputMode.NONE;
        this.inputText = "";
        this.inputCursor = 0;
        this.itemMode = false;
        this.itemRowsDirty = true;
        this.itemScroll = 0;
        this.categorySearchText = "";
        if (this.categorySearchField != null) this.categorySearchField.setText("");
        this.pendingAddCategoryId = null;
        this.conditionMode = false;
        this.conditionText = "";
        this.conditionCursor = 0;
        this.message = this.storage.getNotice();
        this.messageError = false;
        this.storage.clearNotice();
        if (this.storage.getSaveError() != null) {
            this.message = this.storage.getSaveError();
            this.messageError = true;
        }
        this.open = true;
    }

    public void closeForResize() {
        this.saveQuietly();
        this.open = false;
        this.inputActive = false;
        this.inputMode = InputMode.NONE;
        this.inputText = "";
        this.inputCursor = 0;
        this.deleteConfirm = false;
        this.moveMode = false;
        this.itemMode = false;
        this.itemRowsDirty = true;
        this.itemScroll = 0;
        this.pendingAddCategoryId = null;
        this.conditionMode = false;
        this.conditionText = "";
        this.conditionCursor = 0;
        this.message = null;
    }

    public void saveQuietly() {
        this.storage.save();
    }

    public void draw(FontRenderer font, int screenWidth, int screenHeight, int mouseX, int mouseY) {
        this.refreshStore();
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        this.width = Math.min(520, screenWidth - 32);
        this.height = Math.min(440, screenHeight - 32);
        this.x = (screenWidth - this.width) / 2;
        this.y = (screenHeight - this.height) / 2;
        this.listTop = this.y + 76;
        this.listBottom = this.y + this.height - (this.itemMode ? 110 : 78);
        this.visibleRows = Math.max(1, (this.listBottom - this.listTop - (this.itemMode ? 22 : 0)) / 18);
        Ae2NativeTheme.panel(this.x, this.y, this.width, this.height);
        Ae2NativeTheme.header(this.x + 4, this.y + 4, this.width - 8, 24);
        font.drawString(Text.tr("\u5206\u7c7b\u7ba1\u7406"), this.x + 10, this.y + 9, Ae2NativeTheme.TEXT);
        String current = Text.tr("\u5f53\u524d: ") + this.clipped(font, this.getSelectedName(), this.width - 266);
        font.drawString(current, this.x + 58, this.y + 9, Ae2NativeTheme.TEXT);
        if (this.categorySearchField == null) {
            this.categorySearchField = new GuiTextField(font, this.x + 10, this.y + 28, this.width - 20, 16);
            this.categorySearchField.setMaxStringLength(80);
        }
        this.categorySearchField.xPosition = this.x + 10;
        this.categorySearchField.yPosition = this.y + 28;
        this.categorySearchField.width = this.width - 20;
        Ae2NativeTheme.inset(this.x + 8, this.y + 26, this.width - 16, 20);
        this.categorySearchField.drawTextBox();
        if (this.categorySearchText.isEmpty()) {
            font.drawString(Text.tr("\u641c\u7d22\u5206\u7c7b"), this.x + 15, this.y + 32, Ae2NativeTheme.TEXT);
        }
        this.drawSelectedIconSlot(font);
        int groupX = this.x + this.width - 180;
        Ae2NativeTheme.buttonFrame(groupX, this.y + 5, 148, 18);
        Ae2NativeTheme.centerText(font, Text.tr("\u7ec4: ") + Text.groupName(this.storage.getCurrentGroupName()),
                groupX, this.y + 5, 148, 18, Ae2NativeTheme.TEXT);
        int closeX = this.x + this.width - 22;
        int closeY = this.y + 8;
        Ae2NativeTheme.buttonFrame(closeX, closeY, 14, 14);
        Ae2NativeTheme.centerText(font, "X", closeX, closeY, 14, 14, Ae2NativeTheme.TEXT);
        CategoryNavigationRenderer.drawDomainTabs(font, this.x, this.y + 30, 220, this.domain);
        if (this.itemMode) {
            this.drawItemMode(font, mouseX, mouseY);
            return;
        }
        this.buildRows();
        this.clampScroll();
        int rowX = this.x + 10;
        int rowW = this.width - 20;
        int rowY = this.listTop;
        for (int i = this.scroll; i < Math.min(this.rows.size(), this.scroll + this.visibleRows); ++i) {
            this.drawRow(font, this.rows.get(i), rowX, rowY, rowW);
            rowY += 18;
        }
        if (this.rows.isEmpty() && !this.categorySearchText.trim().isEmpty()) {
            font.drawString(Text.tr("\u6ca1\u6709\u5339\u914d\u7684\u5206\u7c7b"), rowX + 4, rowY + 4, Ae2NativeTheme.TEXT);
        }
        if (this.rows.size() > this.visibleRows) {
            font.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), this.x + this.width - 58, this.y + this.height - 92, Ae2NativeTheme.TEXT);
        }
        this.drawFooter(font, mouseX, mouseY);
        if (!(this.deleteConfirm || this.moveMode || this.inputActive || this.message == null || this.message.isEmpty())) {
            font.drawString(this.clipped(font, this.message, this.width - 20), this.x + 10, this.y + this.height - 62, this.messageError ? -34953 : Ae2NativeTheme.TEXT);
        }
        if (this.sortMode) this.drawSortMenu(font);
    }

    private void drawSortMenu(FontRenderer font) {
        int pw = 360, ph = 220;
        int px = this.x + (this.width - pw) / 2;
        int py = this.y + (this.height - ph) / 2;
        Ae2NativeTheme.panel(px, py, pw, ph);
        Ae2NativeTheme.header(px + 4, py + 4, pw - 8, 22);
        font.drawString(Text.tr("\u6392\u5e8f\u4e0e\u6536\u85cf"), px + 10, py + 9, Ae2NativeTheme.TEXT);
        if (this.sortConfirmName) {
            font.drawString(Text.tr("\u786e\u8ba4\u6309\u540d\u79f0\u6392\u5e8f\u5f53\u524d\u540c\u7ea7\u5206\u7c7b\uff1f"), px + 10, py + 54, Ae2NativeTheme.TEXT);
            this.drawTwoButtonsNamed(font, px, py + ph - 34, pw, Text.tr("\u786e\u8ba4"), Text.tr("\u53d6\u6d88"));
            return;
        }
        String[] labels = new String[]{Text.tr("\u4e0a\u79fb"), Text.tr("\u4e0b\u79fb"), Text.tr("\u7f6e\u9876"), Text.tr("\u7f6e\u5e95"),
                Text.tr("\u6309\u540d\u79f0"), Text.tr("\u6536\u85cf\u4e0a\u79fb"), Text.tr("\u6536\u85cf\u4e0b\u79fb"), Text.tr("\u53d6\u6d88")};
        int bw = 160;
        for (int i = 0; i < labels.length; i++) {
            int bx = px + 10 + (i % 2) * 180;
            int by = py + 38 + (i / 2) * 40;
            Ae2NativeTheme.buttonFrame(bx, by, bw, 22);
            Ae2NativeTheme.centerText(font, labels[i], bx, by, bw, 22, Ae2NativeTheme.TEXT);
        }
    }

    private void drawTwoButtonsNamed(FontRenderer font, int px, int by, int pw, String left, String right) {
        int bw = (pw - 24) / 2;
        Ae2NativeTheme.buttonFrame(px + 10, by, bw, 18);
        Ae2NativeTheme.centerText(font, left, px + 10, by, bw, 18, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(px + 14 + bw, by, bw, 18);
        Ae2NativeTheme.centerText(font, right, px + 14 + bw, by, bw, 18, Ae2NativeTheme.TEXT);
    }

    private void clickSortMenu(int mouseX, int mouseY) {
        int pw = 360, ph = 220;
        int px = this.x + (this.width - pw) / 2;
        int py = this.y + (this.height - ph) / 2;
        if (this.sortConfirmName) {
            int bw = (pw - 24) / 2;
            if (mouseY >= py + ph - 34 && mouseY < py + ph - 16) {
                if (mouseX >= px + 10 && mouseX < px + 10 + bw) {
                    this.sortConfirmName = false;
                    this.sortMode = false;
                    this.sortSiblingsByName();
                } else if (mouseX >= px + 14 + bw && mouseX < px + 14 + 2 * bw) {
                    this.sortConfirmName = false;
                }
            }
            return;
        }
        for (int i = 0; i < 8; i++) {
            int bx = px + 10 + (i % 2) * 180;
            int by = py + 38 + (i / 2) * 40;
            if (mouseX < bx || mouseX >= bx + 160 || mouseY < by || mouseY >= by + 22) continue;
            GenericCategory<?> category = this.singleNormalNode();
            if (category == null) {
                this.sortMode = false;
                this.setError(Text.tr("\u8bf7\u5355\u9009\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
                return;
            }
            List<? extends GenericCategory<?>> siblings = this.children(category.getParentId());
            int index = siblings.indexOf(category);
            if (i == 0) this.reorderSibling(index - 1);
            else if (i == 1) this.reorderSibling(index + 1);
            else if (i == 2) this.reorderSibling(0);
            else if (i == 3) this.reorderSibling(siblings.size() - 1);
            else if (i == 4) this.sortConfirmName = true;
            else if (i == 5) this.flipFavoriteOrder(-1);
            else if (i == 6) this.flipFavoriteOrder(1);
            else this.sortMode = false;
            if (i != 4) this.sortMode = false;
            return;
        }
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        this.refreshStore();
        if (!this.open) {
            return false;
        }
        CategoryDomain switched = CategoryNavigationRenderer.domainAt(mouseX, mouseY,
                this.x, this.y + 30, 220);
        if (switched != null) {
            this.switchManagerDomain(switched);
            return true;
        }
        if (this.categorySearchField != null
                && mouseX >= this.categorySearchField.xPosition
                && mouseX < this.categorySearchField.xPosition + this.categorySearchField.width
                && mouseY >= this.categorySearchField.yPosition
                && mouseY < this.categorySearchField.yPosition + this.categorySearchField.height) {
            this.categorySearchField.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (this.categorySearchField != null) this.categorySearchField.setFocused(false);
        if (this.sortMode) {
            this.clickSortMenu(mouseX, mouseY);
            return true;
        }
        if (this.isOverClose(mouseX, mouseY)) {
            this.close();
            return true;
        }
        if (this.isOverIconSlot(mouseX, mouseY)) {
            this.clickIconSlot(button);
            return true;
        }
        if (this.isOverGroupButton(mouseX, mouseY)) {
            this.pendingGroupPicker = true;
            return true;
        }
        if (this.itemMode) {
            this.clickItemMode(mouseX, mouseY);
            return true;
        }
        if (this.deleteConfirm) {
            if (this.isOverTwoButton(mouseX, mouseY, 0)) {
                this.confirmDelete();
            } else if (this.isOverTwoButton(mouseX, mouseY, 1)) {
                this.deleteConfirm = false;
                this.message = null;
            }
            return true;
        }
        if (this.inputActive) {
            this.ensureNativeInput(40, 38);
            if (this.nativeInput != null) {
                this.nativeInput.mouseClicked(mouseX, mouseY, button);
            }
            return true;
        }
        if (this.moveMode) {
            if (this.isOverTwoButton(mouseX, mouseY, 0)) {
                this.moveTo(null);
            } else if (this.isOverTwoButton(mouseX, mouseY, 1)) {
                this.moveMode = false;
                this.message = null;
            } else {
                Row row = this.rowAt(mouseX, mouseY);
                if (row != null && row.hasChildren && this.isOverArrow(mouseX, mouseY, row)) {
                    this.toggleExpanded(row.category.getId());
                } else if (row != null) {
                    this.moveTo(row.category.getId());
                }
            }
            return true;
        }
        Row row = this.rowAt(mouseX, mouseY);
        if (row != null) {
            if (row.favoriteHeader) {
                this.favoritesCollapsed = !this.favoritesCollapsed;
                return true;
            }
            if (this.isOverArrow(mouseX, mouseY, row)) {
                if (this.expanded.contains(row.category.getId())) {
                    this.expanded.remove(row.category.getId());
                } else {
                    this.expanded.add(row.category.getId());
                }
            } else {
                this.selectCategory(row.category.getId());
            }
            return true;
        }
        int action = this.actionAt(mouseX, mouseY);
        if (action >= 1 && action <= 7 && this.getSelectionCount() != 1) {
            this.setError(Text.tr("\u591a\u9009\u65f6\u8bf7\u5148\u6536\u655b\u4e3a\u5355\u4e2a\u5206\u7c7b"));
            return true;
        }
        if (action == 0) {
            this.beginInput(InputMode.ROOT, null, null);
        } else if (action == 1) {
            GenericCategory<?> selected = this.node(this.selectedId);
            if (selected == null || selected.isSystem()) {
                this.setError(Text.tr("\u7cfb\u7edf\u5206\u7c7b\u4e0d\u80fd\u4f5c\u4e3a\u7236\u5206\u7c7b"));
            } else {
                this.beginInput(InputMode.CHILD, this.selectedId, null);
            }
        } else if (action == 2) {
            GenericCategory<?> selected = this.node(this.selectedId);
            if (selected == null || selected.isSystem()) {
                this.setError(Text.tr("\u7cfb\u7edf\u5206\u7c7b\u4e0d\u80fd\u91cd\u547d\u540d"));
            } else {
                this.beginInput(InputMode.RENAME, null, this.selectedId);
            }
        } else if (action == 3) {
            GenericCategory<?> selected = this.node(this.selectedId);
            if (selected == null || selected.isSystem()) {
                this.setError(Text.tr("\u7cfb\u7edf\u5206\u7c7b\u4e0d\u80fd\u5220\u9664"));
            } else {
                this.deleteId = this.selectedId;
                this.deleteConfirm = true;
            }
        } else if (action == 4) {
            GenericCategory<?> selected = this.node(this.selectedId);
            if (selected == null || selected.isSystem()) {
                this.setError(Text.tr("\u7cfb\u7edf\u5206\u7c7b\u4e0d\u80fd\u79fb\u52a8"));
            } else {
                this.moveId = this.selectedId;
                this.moveMode = true;
                this.message = Text.tr("\u70b9\u51fb\u76ee\u6807\u5206\u7c7b\uff0c\u6216\u9009\u62e9\u201c\u6839\u7ea7\u201d");
                this.messageError = false;
            }
        } else if (action == 5) {
            GenericCategory<?> selected = this.node(this.selectedId);
            if (selected == null || selected.isSystem()) {
                this.setError(Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            } else {
                this.itemMode = true;
                this.itemRowsDirty = true;
                this.itemScroll = 0;
                this.message = null;
                this.messageError = false;
            }
        } else if (action == 6) {
            this.toggleFavorite();
        } else if (action == 7) {
            this.sortMode = true;
            this.sortConfirmName = false;
        } else if (action == 8) {
            this.undo();
        } else if (action == 9) {
            this.redo();
        }
        return true;
    }

    public boolean keyTyped(char typedChar, int keyCode) {
        this.refreshStore();
        if (!this.open) {
            return false;
        }
        if (this.categorySearchField != null && this.categorySearchField.isFocused()) {
            if (keyCode == 1) {
                this.categorySearchField.setText("");
                this.categorySearchText = "";
                this.categorySearchField.setFocused(false);
            } else {
                this.categorySearchField.textboxKeyTyped(typedChar, keyCode);
                this.categorySearchText = this.categorySearchField.getText();
                this.scroll = 0;
            }
            return true;
        }
        if (this.sortMode) {
            if (keyCode == 1) {
                this.sortMode = false;
                this.sortConfirmName = false;
            }
            return true;
        }
        if (this.itemMode) {
            if (this.batchMenuOpen) {
                if (keyCode == 1) {
                    this.batchMenuOpen = false;
                    this.batchTargetPicker = false;
                    this.batchRemoveAllConfirm = false;
                }
                return true;
            }
            if (this.memberSearchField != null && this.memberSearchField.isFocused() && !this.conditionMode) {
                if (keyCode == 1) {
                    this.memberSearchField.setText("");
                    this.memberSearchText = "";
                    this.memberSearchField.setFocused(false);
                } else {
                    this.memberSearchField.textboxKeyTyped(typedChar, keyCode);
                    this.memberSearchText = this.memberSearchField.getText();
                    this.itemRowsDirty = true;
                }
                return true;
            }
            if (this.conditionMode) {
                if (keyCode == 1) {
                    this.conditionMode = false;
                    this.releaseNativeInput();
                    this.message = null;
                    return true;
                }
                if (keyCode == 28) {
                    this.syncNativeInput();
                    this.applyCondition();
                    return true;
                }
                if (this.nativeInput != null) {
                    this.ensureNativeInput(60, 56);
                    this.nativeInput.textboxKeyTyped(typedChar, keyCode);
                    this.syncNativeInput();
                    return true;
                }
                if (keyCode == 203) {
                    if (this.conditionCursor > 0) {
                        --this.conditionCursor;
                    }
                    return true;
                }
                if (keyCode == 205) {
                    if (this.conditionCursor < this.conditionText.length()) {
                        ++this.conditionCursor;
                    }
                    return true;
                }
                if (keyCode == 14) {
                    if (this.conditionCursor > 0) {
                        this.conditionText = this.conditionText.substring(0, this.conditionCursor - 1) + this.conditionText.substring(this.conditionCursor);
                        --this.conditionCursor;
                    }
                    return true;
                }
                if (keyCode == 211) {
                    if (this.conditionCursor < this.conditionText.length()) {
                        this.conditionText = this.conditionText.substring(0, this.conditionCursor) + this.conditionText.substring(this.conditionCursor + 1);
                    }
                    return true;
                }
                if (this.isPasteCombo(keyCode)) {
                    this.pasteClipboard(60);
                    return true;
                }
                if (typedChar >= ' ' && typedChar != '\u007f' && this.conditionText.length() < 60) {
                    this.conditionText = this.conditionText.substring(0, this.conditionCursor) + typedChar + this.conditionText.substring(this.conditionCursor);
                    ++this.conditionCursor;
                }
                return true;
            }
            if (keyCode == 1) {
                this.itemMode = false;
            } else if (keyCode == 18) {
                this.close();
            }
            return true;
        }
        if (this.inputActive) {
            if (keyCode == 1) {
                this.inputActive = false;
                this.inputMode = InputMode.NONE;
                this.inputText = "";
                this.inputCursor = 0;
                this.releaseNativeInput();
                return true;
            }
            if (keyCode == 28) {
                this.syncNativeInput();
                this.commitInput();
                return true;
            }
            if (this.nativeInput != null) {
                this.ensureNativeInput(40, 38);
                this.nativeInput.textboxKeyTyped(typedChar, keyCode);
                this.syncNativeInput();
                return true;
            }
            if (keyCode == 203) {
                if (this.inputCursor > 0) {
                    --this.inputCursor;
                }
                return true;
            }
            if (keyCode == 205) {
                if (this.inputCursor < this.inputText.length()) {
                    ++this.inputCursor;
                }
                return true;
            }
            if (keyCode == 199) {
                this.inputCursor = 0;
                return true;
            }
            if (keyCode == 207) {
                this.inputCursor = this.inputText.length();
                return true;
            }
            if (keyCode == 14) {
                if (this.inputCursor > 0) {
                    this.inputText = this.inputText.substring(0, this.inputCursor - 1) + this.inputText.substring(this.inputCursor);
                    --this.inputCursor;
                }
                return true;
            }
            if (keyCode == 211) {
                if (this.inputCursor < this.inputText.length()) {
                    this.inputText = this.inputText.substring(0, this.inputCursor) + this.inputText.substring(this.inputCursor + 1);
                }
                return true;
            }
            if (this.isPasteCombo(keyCode)) {
                this.pasteClipboard(40);
                return true;
            }
            if (typedChar >= ' ' && typedChar != '\u007f' && this.inputText.length() < 40) {
                long now = System.currentTimeMillis();
                if (typedChar < '\u0080' && typedChar == this.lastInputChar && keyCode == this.lastInputKey && now - this.lastInputAt < 30L) {
                    return true;
                }
                this.lastInputChar = typedChar;
                this.lastInputKey = keyCode;
                this.lastInputAt = now;
                this.inputText = this.inputText.substring(0, this.inputCursor) + typedChar + this.inputText.substring(this.inputCursor);
                ++this.inputCursor;
            }
            return true;
        }
        if (keyCode == 1) {
            if (this.deleteConfirm || this.moveMode) {
                this.deleteConfirm = false;
                this.moveMode = false;
                this.message = null;
            } else {
                this.close();
            }
            return true;
        }
        if (keyCode == 18) {
            this.close();
            return true;
        }
        return true;
    }

    public boolean contains(int mouseX, int mouseY) {
        return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
    }

    public boolean mouseWheel(int wheel) {
        if (!this.open || this.deleteConfirm || this.inputActive) {
            return true;
        }
        if (this.itemMode) {
            if (this.batchTargetPicker) {
                this.batchTargetScroll -= wheel;
                return true;
            }
            if (!this.conditionMode) {
                this.itemScroll -= wheel;
                this.clampItemScroll();
            }
            return true;
        }
        this.scroll -= wheel;
        this.clampScroll();
        return true;
    }

    private void drawItemMode(FontRenderer font, int mouseX, int mouseY) {
        if (this.itemRowsDirty) {
            this.buildItemRows();
        }
        if (this.memberSearchField == null) {
            this.memberSearchField = new GuiTextField(font, this.x + 10, this.listTop, this.width - 20, 16);
            this.memberSearchField.setMaxStringLength(80);
        }
        this.memberSearchField.xPosition = this.x + 10;
        this.memberSearchField.yPosition = this.listTop;
        this.memberSearchField.width = this.width - 20;
        Ae2NativeTheme.inset(this.x + 8, this.listTop - 2, this.width - 16, 20);
        this.memberSearchField.drawTextBox();
        this.clampItemScroll();
        ItemRow hoverRow = this.itemRowAt(mouseX, mouseY);
        if (hoverRow != null && !hoverRow.groupHeader) {
            this.lookupHoverKey = hoverRow.key;
            this.lookupHoverLabel = hoverRow.label;
        }
        int rowX = this.x + 10;
        int rowW = this.width - 20;
        int rowTop = this.listTop + 22;
        int rowY = rowTop;
        for (int i = this.itemScroll; i < Math.min(this.displayRows.size(), this.itemScroll + this.visibleRows); ++i) {
            ItemRow row = this.displayRows.get(i);
            if ((i - this.itemScroll) % 2 == 0) {
                Ae2NativeTheme.header(rowX, rowY, rowW, 16);
            }
            int removeX = rowX + rowW - 52;
            String label = (this.removeMode ? (this.removeSelection.contains(row.key) || row.groupHeader && allSelected(row.variants) ? "[\u221a] " : "[ ] ") : "")
                    + row.label;
            font.drawString(this.clipped(font, label, rowW - (row.groupHeader ? 28 : 96)), rowX + 4, rowY + 4, Ae2NativeTheme.TEXT);
            if (!row.groupHeader) {
                font.drawString(row.source, removeX - 42, rowY + 4, Ae2NativeTheme.TEXT);
                Ae2NativeTheme.buttonFrame(removeX, rowY, 48, 15);
                font.drawString(Text.tr("\u79fb\u9664"), removeX + 5, rowY + 3, Ae2NativeTheme.TEXT);
            }
            rowY += 18;
        }
        if (this.displayRows.isEmpty()) {
            String empty = this.memberSearchText.trim().isEmpty() ? Text.tr("\u5f53\u524d\u5206\u7c7b\u6ca1\u6709\u53ef\u663e\u793a\u7684\u7269\u54c1") : Text.tr("\u6ca1\u6709\u5339\u914d\u7684\u6210\u5458");
            if (this.domain == CategoryDomain.FLUID) empty = Text.tr("当前分类没有可显示的流体");
            if (this.domain == CategoryDomain.ESSENTIA) empty = Text.tr("当前分类没有可显示的源质");
            font.drawString(empty, rowX + 4, rowTop + 4, Ae2NativeTheme.TEXT);
        }
        if (this.displayRows.size() > this.visibleRows) {
            font.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), this.x + this.width - 58, this.y + this.height - 92, Ae2NativeTheme.TEXT);
        }
        java.util.Set<CategoryKey> visibleKeys = new LinkedHashSet<CategoryKey>();
        for (ItemRow resultRow : this.currentResultRows()) visibleKeys.add(resultRow.key);
        int hiddenSelection = 0;
        for (CategoryKey selectedKey : this.removeSelection) if (!visibleKeys.contains(selectedKey)) hiddenSelection++;
        font.drawString(Text.tr("\u7ed3\u679c ") + visibleKeys.size() + Text.tr(" \u00b7 \u5df2\u9009 ")
                + this.removeSelection.size() + Text.tr(" \u00b7 \u9690\u85cf ") + hiddenSelection,
                this.x + 10, this.y + this.height - 92, Ae2NativeTheme.TEXT);
        if (this.message != null && !this.message.isEmpty()) {
            font.drawString(this.clipped(font, this.message, this.width - 20), this.x + 10, this.y + this.height - (this.conditionMode ? 86 : 72), this.messageError ? -34953 : Ae2NativeTheme.TEXT);
        } else if (this.duplicateNames) {
            font.drawString(Text.tr("\u5b58\u5728\u540c\u540d\u4e0d\u540c\u53d8\u4f53\uff1a\u70b9\u51fb\u540c\u540d\u884c\u53ef\u5c55\u5f00\u67e5\u770b"), this.x + 10, this.y + this.height - 72, Ae2NativeTheme.TEXT);
        }
        if (this.conditionMode) {
            font.drawString(Text.tr("\u540d\u79f0/\u6ce8\u518c\u540d\u5305\u542b\uff08\u4e00\u6b21\u6027\uff09"), this.x + 10, this.y + this.height - 70, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.focusInset(this.x + 10, this.y + this.height - 56, this.width - 20, 18);
            this.ensureNativeInput(60, 56);
            if (this.nativeInput != null) {
                this.nativeInput.drawTextBox();
            }
            this.drawTwoButtons(font, Text.tr("\u5e94\u7528"), Text.tr("\u53d6\u6d88"));
        } else {
            int buttonW = (this.width - 20 - 28) / 8;
            int by = this.y + this.height - 30;
            String[] labels = new String[]{Text.tr("\u6dfb\u52a0\u6210\u5458"),
                    Text.tr("\u6279\u91cf\u64cd\u4f5c"),
                    Text.tr("\u5f52\u5c5e"), Text.tr("\u5168\u9009"), Text.tr("\u53cd\u9009"), Text.tr("\u6e05\u7a7a"),
                    Text.tr("\u5c5e\u6027\u9009\u62e9"), Text.tr("\u8fd4\u56de\u5206\u7c7b")};
            for (int i = 0; i < labels.length; i++) {
                int bx = this.x + 10 + i * (buttonW + 4);
                Ae2NativeTheme.buttonFrame(bx, by, buttonW, 18);
                Ae2NativeTheme.centerText(font, labels[i], bx, by, buttonW, 18, Ae2NativeTheme.TEXT);
            }
        }
        if (this.addSourceMode) this.drawAddSource(font);
        if (this.batchMenuOpen) this.drawBatchMenu(font);
    }

    private void drawAddSource(FontRenderer font) {
        int pw = 320;
        int ph = 150;
        int px = this.x + (this.width - pw) / 2;
        int py = this.y + (this.height - ph) / 2;
        Ae2NativeTheme.panel(px, py, pw, ph);
        Ae2NativeTheme.header(px + 4, py + 4, pw - 8, 22);
        font.drawString(Text.tr("\u6dfb\u52a0\u6210\u5458"), px + 10, py + 9, Ae2NativeTheme.TEXT);
        int by = py + 38;
        int bw = 140;
        if (this.domain == CategoryDomain.ITEM) {
            Ae2NativeTheme.buttonFrame(px + 10, by, bw, 20);
            Ae2NativeTheme.centerText(font, Text.tr("\u7ec8\u7aef\u6dfb\u52a0"), px + 10, by, bw, 20, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.buttonFrame(px + 160, by, bw, 20);
            Ae2NativeTheme.centerText(font, Text.tr("NEI \u6dfb\u52a0"), px + 160, by, bw, 20, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.buttonFrame(px + 10, by + 26, bw, 20);
            Ae2NativeTheme.centerText(font, Text.tr("\u5c5e\u6027\u6dfb\u52a0"), px + 10, by + 26, bw, 20, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.buttonFrame(px + 160, by + 26, bw, 20);
            Ae2NativeTheme.centerText(font, Text.tr("\u53d6\u6d88"), px + 160, by + 26, bw, 20, Ae2NativeTheme.TEXT);
        } else {
            Ae2NativeTheme.buttonFrame(px + 10, by, bw, 20);
            Ae2NativeTheme.centerText(font, Text.tr("\u7ec8\u7aef\u6dfb\u52a0"), px + 10, by, bw, 20, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.buttonFrame(px + 160, by, bw, 20);
            Ae2NativeTheme.centerText(font, Text.tr("NEI \u6dfb\u52a0"), px + 160, by, bw, 20, Ae2NativeTheme.TEXT);
            if (this.domain == CategoryDomain.FLUID) {
                Ae2NativeTheme.buttonFrame(px + 10, by + 26, bw, 20);
                Ae2NativeTheme.centerText(font, Text.tr("\u5c5e\u6027\u6dfb\u52a0"), px + 10, by + 26, bw, 20,
                        Ae2NativeTheme.TEXT);
            }
            Ae2NativeTheme.buttonFrame(px + 160, by + 26, bw, 20);
            Ae2NativeTheme.centerText(font, Text.tr("\u53d6\u6d88"), px + 160, by + 26, bw, 20, Ae2NativeTheme.TEXT);
        }
    }

    private boolean clickAddSource(int mouseX, int mouseY) {
        int pw = 320, ph = 150;
        int px = this.x + (this.width - pw) / 2;
        int py = this.y + (this.height - ph) / 2;
        int by = py + 38;
        int bw = 140;
        if (this.domain == CategoryDomain.ITEM) {
            if (mouseY >= by && mouseY < by + 20) {
                if (mouseX >= px + 10 && mouseX < px + 150) { this.pendingAddCategoryId = this.selectedId; this.addSourceMode = false; return true; }
                if (mouseX >= px + 160 && mouseX < px + 300) { this.pendingNeiCategoryId = this.selectedId; this.addSourceMode = false; return true; }
            } else if (mouseY >= by + 26 && mouseY < by + 46) {
                if (mouseX >= px + 10 && mouseX < px + 150) { this.pendingAttributeCategoryId = this.selectedId; this.addSourceMode = false; return true; }
                if (mouseX >= px + 160 && mouseX < px + 300) { this.addSourceMode = false; return true; }
            }
        } else {
            if (mouseY >= by && mouseY < by + 20) {
                if (mouseX >= px + 10 && mouseX < px + 150) { this.pendingAddCategoryId = this.selectedId; this.addSourceMode = false; return true; }
                if (mouseX >= px + 160 && mouseX < px + 300) { this.pendingNeiCategoryId = this.selectedId; this.addSourceMode = false; return true; }
            } else if (mouseY >= by + 26 && mouseY < by + 46) {
                if (mouseX >= px + 10 && mouseX < px + 150 && this.domain == CategoryDomain.FLUID) {
                    this.pendingAttributeCategoryId = this.selectedId;
                    this.addSourceMode = false;
                    return true;
                }
                if (mouseX >= px + 160 && mouseX < px + 300) { this.addSourceMode = false; return true; }
            }
        }
        return false;
    }

    private void clickItemMode(int mouseX, int mouseY) {
        if (this.batchMenuOpen) {
            this.clickBatchMenu(mouseX, mouseY);
            return;
        }
        if (this.conditionMode) {
            this.ensureNativeInput(60, 56);
            if (this.nativeInput != null) {
                this.nativeInput.mouseClicked(mouseX, mouseY, 0);
            }
            if (this.isOverTwoButton(mouseX, mouseY, 0)) {
                this.applyCondition();
            } else if (this.isOverTwoButton(mouseX, mouseY, 1)) {
                this.conditionMode = false;
                this.releaseNativeInput();
                this.message = null;
            }
            return;
        }
        if (this.addSourceMode) {
            this.clickAddSource(mouseX, mouseY);
            return;
        }
        if (this.memberSearchField != null && mouseX >= this.x + 10 && mouseX < this.x + this.width - 10
                && mouseY >= this.listTop && mouseY < this.listTop + 18) {
            this.memberSearchField.mouseClicked(mouseX, mouseY, 0);
            return;
        }
        this.memberSearchField.setFocused(false);
        int buttonW = (this.width - 20 - 28) / 8;
        int by = this.y + this.height - 30;
        if (mouseY >= by && mouseY < by + 18) {
            if (mouseX >= this.x + 10 && mouseX < this.x + 10 + buttonW) {
                GenericCategory<?> selected = this.node(this.selectedId);
                if (selected == null || selected.isSystem()) {
                    this.setError(Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
                } else {
                    this.addSourceMode = true;
                }
                return;
            }
            if (mouseX >= this.x + 14 + buttonW && mouseX < this.x + 14 + 2 * buttonW) {
                if (!this.removeMode) {
                    this.removeMode = true;
                    this.removeSelection.clear();
                } else if (this.removeSelection.isEmpty()) {
                    this.setError(Text.tr("\u8bf7\u5148\u52fe\u9009\u6210\u5458"));
                } else {
                    this.batchMenuOpen = true;
                    this.batchTargetPicker = false;
                    this.batchRemoveAllConfirm = false;
                    this.batchTargets.clear();
                }
                return;
            }
            if (mouseX >= this.x + 18 + 2 * buttonW && mouseX < this.x + 18 + 3 * buttonW) {
                if (this.removeMode && !this.removeSelection.isEmpty()) {
                    this.pendingLookupKeys = new ArrayList<CategoryKey>(this.removeSelection);
                    this.pendingLookupLabels = new ArrayList<String>();
                    for (CategoryKey selectedKey : this.removeSelection) {
                        this.pendingLookupLabels.add(this.selectionLabel(selectedKey));
                    }
                } else if (this.lookupHoverKey == null) {
                    this.setError(Text.tr("\u8bf7\u5148\u9009\u4e2d\u6210\u5458\u6216\u60ac\u505c\u5728\u4e00\u4e2a\u6210\u5458\u884c\u4e0a"));
                } else {
                    this.pendingLookupKey = this.lookupHoverKey;
                    this.pendingLookupLabel = this.lookupHoverLabel;
                }
                return;
            }
            if (mouseX >= this.x + 22 + 3 * buttonW && mouseX < this.x + 22 + 4 * buttonW) {
                this.selectAllCurrentResults();
                return;
            }
            if (mouseX >= this.x + 26 + 4 * buttonW && mouseX < this.x + 26 + 5 * buttonW) {
                this.invertCurrentResults();
                return;
            }
            if (mouseX >= this.x + 30 + 5 * buttonW && mouseX < this.x + 30 + 6 * buttonW) {
                this.removeSelection.clear();
                this.removeMode = false;
                this.batchMenuOpen = false;
                this.message = null;
                return;
            }
            if (mouseX >= this.x + 34 + 6 * buttonW && mouseX < this.x + 34 + 7 * buttonW) {
                if (this.domain != CategoryDomain.ITEM && this.domain != CategoryDomain.FLUID) {
                    this.setError(Text.tr("\u6e90\u8d28\u5206\u7c7b\u4e0d\u652f\u6301\u5c5e\u6027\u9009\u62e9"));
                } else {
                    GenericCategory<?> selected = this.node(this.selectedId);
                    if (selected == null || selected.isSystem()) {
                        this.setError(Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
                    } else {
                        this.pendingAttributeBatchCategoryId = this.selectedId;
                    }
                }
                return;
            }
            if (mouseX >= this.x + 38 + 7 * buttonW && mouseX < this.x + 38 + 8 * buttonW) {
                this.itemMode = false;
                this.removeMode = false;
                this.removeSelection.clear();
                this.message = null;
                return;
            }
        }
        ItemRow row = this.itemRowAt(mouseX, mouseY);
        if (row == null) return;
        if (this.removeMode) {
            if (row.groupHeader) {
                boolean all = this.allSelected(row.variants);
                for (ItemRow variant : row.variants) {
                    if (all) this.removeSelection.remove(variant.key);
                    else this.removeSelection.add(variant.key);
                }
            } else if (!this.removeSelection.add(row.key)) {
                this.removeSelection.remove(row.key);
            }
            return;
        }
        if (row.groupHeader) {
            String groupKey = row.groupKey == null ? row.baseLabel : row.groupKey;
            boolean opening = !this.expandedNameGroups.contains(groupKey);
            if (opening) this.expandedNameGroups.add(groupKey);
            else this.expandedNameGroups.remove(groupKey);
            if (opening && row.variants != null) {
                int index = this.displayRows.indexOf(row);
                if (index >= 0) {
                    int lastChild = index + row.variants.size();
                    if (lastChild >= this.itemScroll + this.visibleRows) {
                        this.itemScroll = Math.max(0, lastChild - this.visibleRows + 1);
                    }
                }
            }
            this.itemRowsDirty = true;
            return;
        }
        if (this.isOverRemove(mouseX, mouseY)) this.removeItem(row);
    }

    private void removeSelectedMembers() {
        if (this.domain == CategoryDomain.ITEM) {
            List<ItemKey> keys = new ArrayList<ItemKey>();
            for (CategoryKey key : this.removeSelection) {
                if (key instanceof ItemKey) keys.add((ItemKey) key);
            }
            BatchEditResult result = this.itemSession().removeFromCategories(keys,
                    Collections.singletonList(this.selectedId));
            this.removeSelection.clear();
            this.removeMode = false;
            this.applyBatchResult(result);
            return;
        }
        if (this.domain == CategoryDomain.FLUID) {
            List<FluidKey> keys = new ArrayList<FluidKey>();
            for (CategoryKey key : this.removeSelection) {
                if (key instanceof FluidKey) keys.add((FluidKey) key);
            }
            BatchEditResult result = this.fluidSession().removeFromCategories(keys,
                    Collections.singletonList(this.selectedId));
            this.removeSelection.clear();
            this.removeMode = false;
            this.applyBatchResult(result);
            return;
        }
        List<EssentiaKey> keys = new ArrayList<EssentiaKey>();
        for (CategoryKey key : this.removeSelection) {
            if (key instanceof EssentiaKey) keys.add((EssentiaKey) key);
        }
        BatchEditResult result = this.essentiaSession().removeFromCategories(keys,
                Collections.singletonList(this.selectedId));
        this.removeSelection.clear();
        this.removeMode = false;
        this.applyBatchResult(result);
    }

    private List<ItemRow> currentResultRows() {
        List<ItemRow> result = new ArrayList<ItemRow>();
        java.util.Set<CategoryKey> seen = new LinkedHashSet<CategoryKey>();
        for (ItemRow row : this.displayRows) {
            if (row.groupHeader && row.variants != null) {
                for (ItemRow variant : row.variants) {
                    if (seen.add(variant.key)) result.add(variant);
                }
            } else if (row.key != null && seen.add(row.key)) {
                result.add(row);
            }
        }
        return result;
    }

    private void selectAllCurrentResults() {
        this.currentResultRows();
        this.removeSelection.clear();
        for (ItemRow row : this.currentResultRows()) this.removeSelection.add(row.key);
        this.removeMode = true;
        this.message = Text.tr("\u5df2\u9009 ") + this.removeSelection.size() + Text.tr(" \u4e2a\u6210\u5458");
        this.messageError = false;
    }

    private void invertCurrentResults() {
        this.removeMode = true;
        for (ItemRow row : this.currentResultRows()) {
            if (!this.removeSelection.add(row.key)) this.removeSelection.remove(row.key);
        }
        this.message = Text.tr("\u5df2\u9009 ") + this.removeSelection.size() + Text.tr(" \u4e2a\u6210\u5458");
        this.messageError = false;
    }

    private boolean allSelected(List<ItemRow> rows) {
        if (rows == null || rows.isEmpty()) return false;
        for (ItemRow row : rows) if (!this.removeSelection.contains(row.key)) return false;
        return true;
    }

    private void drawBatchMenu(FontRenderer font) {
        int pw = 420, ph = 240;
        int px = this.x + (this.width - pw) / 2;
        int py = this.y + (this.height - ph) / 2;
        Ae2NativeTheme.panel(px, py, pw, ph);
        Ae2NativeTheme.header(px + 4, py + 4, pw - 8, 22);
        font.drawString(Text.tr("\u6279\u91cf\u64cd\u4f5c\uff08\u5df2\u9009 ") + this.removeSelection.size() + "\uff09",
                px + 10, py + 9, Ae2NativeTheme.TEXT);
        if (this.batchRemoveAllConfirm) {
            font.drawString(Text.tr("\u4ece\u5f53\u524d\u7a7a\u95f4\u6240\u6709\u666e\u901a\u5206\u7c7b\u79fb\u9664\uff1f"), px + 10, py + 54, Ae2NativeTheme.TEXT);
            font.drawString(Text.tr("\u53d7\u5f71\u54cd\u5206\u7c7b: ") + this.allCategories().size(),
                    px + 10, py + 74, Ae2NativeTheme.TEXT);
            this.drawTwoButtonsNamed(font, px, py + ph - 34, pw, Text.tr("\u786e\u8ba4"), Text.tr("\u53d6\u6d88"));
            return;
        }
        if (this.batchTargetPicker) {
            font.drawString(this.batchTargetMove ? Text.tr("\u79fb\u52a8\u76ee\u6807\uff08\u53ef\u591a\u9009\uff09")
                    : Text.tr("\u6dfb\u52a0\u76ee\u6807\uff08\u53ef\u591a\u9009\uff09"), px + 10, py + 32, Ae2NativeTheme.TEXT);
            List<? extends GenericCategory<?>> all = this.allCategories();
            int visible = 7;
            int max = Math.max(0, all.size() - visible);
            if (this.batchTargetScroll > max) this.batchTargetScroll = max;
            if (this.batchTargetScroll < 0) this.batchTargetScroll = 0;
            for (int i = 0; i < visible && this.batchTargetScroll + i < all.size(); i++) {
                GenericCategory<?> category = all.get(this.batchTargetScroll + i);
                int yy = py + 50 + i * 18;
                String check = this.batchTargets.contains(category.getId()) ? "[\u221a] " : "[ ] ";
                font.drawString(check + category.getName(), px + 12, yy + 3, Ae2NativeTheme.TEXT);
            }
            this.drawTwoButtonsNamed(font, px, py + ph - 34, pw, Text.tr("\u786e\u8ba4"), Text.tr("\u53d6\u6d88"));
            return;
        }
        String[] labels = new String[]{Text.tr("\u79fb\u9664\u5f53\u524d\u5206\u7c7b"), Text.tr("\u6dfb\u52a0\u5230\u5176\u4ed6\u5206\u7c7b"),
                Text.tr("\u79fb\u52a8\u5230\u5176\u4ed6\u5206\u7c7b"), Text.tr("\u4ece\u6240\u6709\u666e\u901a\u5206\u7c7b\u79fb\u9664"), Text.tr("\u53d6\u6d88")};
        for (int i = 0; i < labels.length; i++) {
            int yy = py + 38 + i * 28;
            Ae2NativeTheme.buttonFrame(px + 10, yy, pw - 20, 22);
            Ae2NativeTheme.centerText(font, labels[i], px + 10, yy, pw - 20, 22, Ae2NativeTheme.TEXT);
        }
    }

    private void clickBatchMenu(int mouseX, int mouseY) {
        int pw = 420, ph = 240;
        int px = this.x + (this.width - pw) / 2;
        int py = this.y + (this.height - ph) / 2;
        int bw = (pw - 24) / 2;
        if (this.batchRemoveAllConfirm) {
            if (mouseY >= py + ph - 34 && mouseY < py + ph - 16) {
                if (mouseX >= px + 10 && mouseX < px + 10 + bw) {
                    this.batchRemoveAllConfirm = false;
                    this.executeBatchRemoveAll();
                } else if (mouseX >= px + 14 + bw && mouseX < px + 14 + 2 * bw) {
                    this.batchRemoveAllConfirm = false;
                }
            }
            return;
        }
        if (this.batchTargetPicker) {
            List<? extends GenericCategory<?>> all = this.allCategories();
            int visible = 7;
            if (mouseY >= py + 50 && mouseY < py + 50 + visible * 18) {
                int index = this.batchTargetScroll + (mouseY - py - 50) / 18;
                if (index >= 0 && index < all.size()) {
                    String id = all.get(index).getId();
                    if (!id.equals(this.selectedId)) {
                        if (!this.batchTargets.add(id)) this.batchTargets.remove(id);
                    }
                }
                return;
            }
            if (mouseY >= py + ph - 34 && mouseY < py + ph - 16) {
                if (mouseX >= px + 10 && mouseX < px + 10 + bw) {
                    this.executeBatchTargets();
                } else if (mouseX >= px + 14 + bw && mouseX < px + 14 + 2 * bw) {
                    this.batchTargetPicker = false;
                }
            }
            return;
        }
        for (int i = 0; i < 5; i++) {
            int yy = py + 38 + i * 28;
            if (mouseX < px + 10 || mouseX >= px + pw - 10 || mouseY < yy || mouseY >= yy + 22) continue;
            if (i == 0) {
                this.removeSelectedMembers();
                this.batchMenuOpen = false;
            } else if (i == 1) {
                this.batchTargetMove = false;
                this.batchTargets.clear();
                this.batchTargetPicker = true;
            } else if (i == 2) {
                this.batchTargetMove = true;
                this.batchTargets.clear();
                this.batchTargetPicker = true;
            } else if (i == 3) {
                this.batchRemoveAllConfirm = true;
            } else {
                this.batchMenuOpen = false;
                this.batchTargetPicker = false;
            }
            return;
        }
    }

    private void executeBatchTargets() {
        if (this.batchTargets.isEmpty()) {
            this.setError(Text.tr("\u8bf7\u9009\u62e9\u81f3\u5c11\u4e00\u4e2a\u76ee\u6807\u5206\u7c7b"));
            return;
        }
        BatchEditResult result;
        if (this.domain == CategoryDomain.ITEM) {
            List<ItemKey> keys = new ArrayList<ItemKey>();
            for (CategoryKey key : this.removeSelection) if (key instanceof ItemKey) keys.add((ItemKey) key);
            result = this.batchTargetMove
                    ? this.itemSession().moveFromCategory(this.selectedId, keys, this.batchTargets)
                    : this.itemSession().addToCategories(keys, this.batchTargets);
        } else if (this.domain == CategoryDomain.FLUID) {
            List<FluidKey> keys = new ArrayList<FluidKey>();
            for (CategoryKey key : this.removeSelection) if (key instanceof FluidKey) keys.add((FluidKey) key);
            result = this.batchTargetMove
                    ? this.fluidSession().moveFromCategory(this.selectedId, keys, this.batchTargets)
                    : this.fluidSession().addToCategories(keys, this.batchTargets);
        } else {
            List<EssentiaKey> keys = new ArrayList<EssentiaKey>();
            for (CategoryKey key : this.removeSelection) if (key instanceof EssentiaKey) keys.add((EssentiaKey) key);
            result = this.batchTargetMove
                    ? this.essentiaSession().moveFromCategory(this.selectedId, keys, this.batchTargets)
                    : this.essentiaSession().addToCategories(keys, this.batchTargets);
        }
        this.applyBatchResult(result);
        if (result.changed()) {
            if (this.batchTargetMove) {
                boolean descendantTarget = false;
                for (String targetId : this.batchTargets) {
                    GenericCategory<?> cursor = this.node(targetId);
                    while (cursor != null && cursor.getParentId() != null) {
                        if (cursor.getParentId().equals(this.selectedId)) {
                            descendantTarget = true;
                            break;
                        }
                        cursor = this.node(cursor.getParentId());
                    }
                    if (descendantTarget) break;
                }
                if (descendantTarget) {
                    this.message += Text.tr("\uFF1B\u6ce8\u610f\uFF1A\u76EE\u6807\u4E3A\u6765\u6E90\u5B50\u5206\u7C7B\uFF0C\u7236\u7EA7\u6C47\u603B\u53EF\u80FD\u4E0D\u53EF\u89C1");
                }
            }
            this.removeSelection.clear();
            this.removeMode = false;
        }
        this.batchMenuOpen = false;
        this.batchTargetPicker = false;
    }

    private void executeBatchRemoveAll() {
        BatchEditResult result;
        if (this.domain == CategoryDomain.ITEM) {
            List<ItemKey> keys = new ArrayList<ItemKey>();
            for (CategoryKey key : this.removeSelection) if (key instanceof ItemKey) keys.add((ItemKey) key);
            result = this.itemSession().removeFromAllCategories(keys);
        } else if (this.domain == CategoryDomain.FLUID) {
            List<FluidKey> keys = new ArrayList<FluidKey>();
            for (CategoryKey key : this.removeSelection) if (key instanceof FluidKey) keys.add((FluidKey) key);
            result = this.fluidSession().removeFromAllCategories(keys);
        } else {
            List<EssentiaKey> keys = new ArrayList<EssentiaKey>();
            for (CategoryKey key : this.removeSelection) if (key instanceof EssentiaKey) keys.add((EssentiaKey) key);
            result = this.essentiaSession().removeFromAllCategories(keys);
        }
        this.applyBatchResult(result);
        if (result.changed()) {
            this.removeSelection.clear();
            this.removeMode = false;
        }
        this.batchMenuOpen = false;
    }

    private void applyCondition() {
        List<ItemView> universe;
        this.syncNativeInput();
        Category category = this.store.get(this.selectedId);
        if (category == null || category.isSystem()) {
            this.setError(Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            return;
        }
        String needle = this.conditionText.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            this.setError(Text.tr("\u8bf7\u8f93\u5165\u540d\u79f0\u6216\u6ce8\u518c\u540d\u7684\u4e00\u90e8\u5206"));
            return;
        }
        universe = this.universeProvider == null
                ? new ArrayList<ItemView>() : this.universeProvider.get();
        if (universe == null) {
            universe = new ArrayList<ItemView>();
        }
        LinkedHashSet<ItemKey> matches = new LinkedHashSet<ItemKey>();
        for (ItemView itemView : universe) {
            String registry;
            if (itemView == null) continue;
            String display = itemView.getDisplayName() == null ? "" : itemView.getDisplayName().toLowerCase(Locale.ROOT);
            String string = registry = itemView.getRegistryName() == null ? "" : itemView.getRegistryName().toLowerCase(Locale.ROOT);
            if (!display.contains(needle) && !registry.contains(needle)) continue;
            matches.add(itemView.getKey());
        }
        if (matches.isEmpty()) {
            this.setError(Text.tr("\u6ca1\u6709\u627e\u5230\u5339\u914d\u7269\u54c1"));
            return;
        }
        BatchEditResult membershipResult = this.itemSession().addToCategories(matches,
                Collections.singletonList(this.selectedId));
        this.applyBatchResult(membershipResult);
        if (membershipResult.changed()) {
            this.conditionMode = false;
            this.releaseNativeInput();
        }
    }

    private void removeItem(ItemRow row) {
        if (row.key == null) return;
        if (this.domain == CategoryDomain.FLUID) {
            BatchEditResult result = this.fluidSession().removeFromCategories(
                    Collections.<FluidKey>singletonList((FluidKey) row.key),
                    Collections.singletonList(this.selectedId));
            this.applyBatchResult(result);
            return;
        }
        if (this.domain == CategoryDomain.ESSENTIA) {
            BatchEditResult result = this.essentiaSession().removeFromCategories(
                    Collections.<EssentiaKey>singletonList((EssentiaKey) row.key),
                    Collections.singletonList(this.selectedId));
            this.applyBatchResult(result);
            return;
        }
        Category category = this.store.get(this.selectedId);
        if (category == null || category.isSystem()) {
            this.setError(Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u666e\u901a\u5206\u7c7b"));
            return;
        }
        BatchEditResult result = this.itemSession().removeFromCategories(
                Collections.singletonList((ItemKey) row.key),
                Collections.singletonList(this.selectedId));
        this.applyBatchResult(result);
    }

    private void buildItemRows() {
        List<ItemView> universe;
        this.itemRows.clear();
        this.itemRowsDirty = false;
        if (this.domain != CategoryDomain.ITEM) {
            this.buildMemberRows(this.genericStore());
            this.disambiguateLabels();
            this.rebuildDisplayRows();
            return;
        }
        Category category = this.store.get(this.selectedId);
        if (category == null || category.isSystem()) {
            return;
        }
        universe = this.universeProvider == null
                ? new ArrayList<ItemView>() : this.universeProvider.get();
        if (universe == null) {
            universe = new ArrayList<ItemView>();
        }
        LinkedHashSet<ItemKey> seen = new LinkedHashSet<ItemKey>();
        for (ItemView view : this.store.effectiveItems(this.selectedId, universe)) {
            if (view == null || !seen.add(view.getKey())) continue;
            String remembered = this.labels.get(view.getKey());
            this.itemRows.add(new ItemRow(view.getKey(), view,
                    remembered == null ? view.getDisplayName() : remembered,
                    this.sourceLabel(category, view)));
        }
        List<Category> subtree = new ArrayList<>();
        subtree.add(category);
        for (int i = 0; i < subtree.size(); i++) {
            Category owner = subtree.get(i);
            subtree.addAll(this.store.getChildren(owner.getId()));
            for (ItemKey key : owner.getManualItems()) {
                if (!seen.add(key)) continue;
                String display = this.labels.get(key);
                if (display == null) display = CategoryPanel.localizedName(key);
                ItemView fallback = new ItemView(key, display, "unknown", Collections.emptyMap(), Collections.emptySet());
                if (!this.store.accepts(this.selectedId, fallback)) continue;
                this.itemRows.add(new ItemRow(key, fallback, display, owner == category ? Text.tr("\u624b\u52a8") : Text.tr("子分类")));
            }
        }
        this.disambiguateLabels();
        this.rebuildDisplayRows();
    }

    private void rebuildDisplayRows() {
        this.displayRows.clear();
        this.duplicateNames = false;
        List<ItemRow> source = new ArrayList<ItemRow>();
        String query = this.memberSearchText == null ? "" : this.memberSearchText.trim().toLowerCase(Locale.ROOT);
        for (ItemRow row : this.itemRows) {
            if (query.isEmpty() || row.label.toLowerCase(Locale.ROOT).contains(query)
                    || row.baseLabel.toLowerCase(Locale.ROOT).contains(query)
                    || row.key.canonical().toLowerCase(Locale.ROOT).contains(query)) {
                source.add(row);
            }
        }
        java.util.Map<String, List<ItemRow>> groups = new java.util.LinkedHashMap<String, List<ItemRow>>();
        for (ItemRow row : source) {
            String key = row.baseLabel == null ? row.label : row.baseLabel;
            List<ItemRow> group = groups.get(key);
            if (group == null) {
                group = new ArrayList<ItemRow>();
                groups.put(key, group);
            }
            group.add(row);
        }
        for (java.util.Map.Entry<String, List<ItemRow>> entry : groups.entrySet()) {
            List<ItemRow> group = entry.getValue();
            if (group.size() == 1) {
                this.displayRows.add(group.get(0));
                continue;
            }
            this.duplicateNames = true;
            boolean expanded = this.expandedNameGroups.contains(entry.getKey());
            ItemRow first = group.get(0);
            ItemRow header = new ItemRow(first.key, first.view,
                    entry.getKey() + " (" + group.size() + ")" + (expanded ? " v" : " >"), Text.tr("\u540c\u540d"));
            header.groupHeader = true;
            header.groupKey = entry.getKey();
            header.variants = group;
            this.displayRows.add(header);
            if (expanded) this.displayRows.addAll(group);
        }
    }

    private void disambiguateLabels() {
        java.util.Map<String, Integer> counts = new java.util.HashMap<String, Integer>();
        for (ItemRow row : this.itemRows) {
            Integer count = counts.get(row.baseLabel);
            counts.put(row.baseLabel, count == null ? 1 : count + 1);
        }
        for (ItemRow row : this.itemRows) {
            if (counts.get(row.baseLabel) <= 1 || !(row.key instanceof ItemKey)) continue;
            ItemKey key = (ItemKey) row.key;
            String suffix = " [" + key.getRegistryName() + "@" + key.getMetadata();
            if (!key.getNbtFingerprint().isEmpty()) suffix += " NBT";
            row.label = row.label + suffix + "]";
        }
    }

    // Start with persisted keys, not the live inventory: descendants may be out of stock too.
    private <K extends CategoryKey> void buildMemberRows(GenericCategoryStore<K> tree) {
        GenericCategory<K> selected = tree.get(this.selectedId);
        if (selected == null) return;
        Set<K> keys = new LinkedHashSet<>(selected.getManualItems());
        for (GenericCategory<K> category : tree.getCategories()) keys.addAll(category.getManualItems());
        for (K key : keys) {
            if (!tree.accepts(this.selectedId, key)) continue;
            String label = this.labels.get(key);
            if (label == null && key instanceof FluidKey) {
                FluidKey fluid = (FluidKey) key;
                label = ResourceNames.fluid(fluid)
                        + (fluid.getNbtFingerprint().isEmpty() ? "" : " [NBT]");
            } else if (label == null && key instanceof EssentiaKey) {
                label = ResourceNames.essentia((EssentiaKey) key);
            }
            this.itemRows.add(new ItemRow(key, null, label == null ? key.canonical() : label,
                    selected.getManualItems().contains(key) ? Text.tr("手动") : Text.tr("子分类")));
        }
    }

    private static String localizedName(ItemKey key) {
        String indexed = dev.gtnh.aecategories.client.AttributeIndex.INSTANCE.displayName(key);
        if (indexed != null && !indexed.trim().isEmpty()) {
            return key.getNbtFingerprint().isEmpty() ? indexed : indexed + " [NBT]";
        }
        try {
            String name;
            Object value;
            String registry = key.getRegistryName();
            int colon = registry.indexOf(58);
            Item item = null;
            if (colon > 0) {
                item = GameRegistry.findItem((String)registry.substring(0, colon), (String)registry.substring(colon + 1));
            }
            if (item == null && (value = Item.itemRegistry.getObject(registry)) instanceof Item) {
                item = (Item)value;
            }
            if (item != null) {
                ItemStack stack = new ItemStack(item, 1, key.getMetadata());
                name = MinecraftItemAdapter.viewOf(stack).getDisplayName();
                if (name != null && !name.isEmpty()) {
                    return key.getNbtFingerprint().isEmpty() ? name : name + " [NBT]";
                }
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return key.getRegistryName() + "@" + key.getMetadata();
    }

    private String sourceLabel(Category category, ItemView view) {
        boolean rule;
        boolean manual = category.getManualItems().contains(view.getKey());
        boolean bl = rule = category.getRule() != null && category.getRule().matches(view);
        if (manual && rule) {
            return Text.tr("\u624b\u52a8+\u89c4\u5219");
        }
        if (manual) {
            return Text.tr("\u624b\u52a8");
        }
        if (rule) {
            return Text.tr("\u89c4\u5219");
        }
        return Text.tr("\u5b50\u5206\u7c7b");
    }

    private ItemRow itemRowAt(int mouseX, int mouseY) {
        int rowTop = this.listTop + 22;
        if (mouseX < this.x + 10 || mouseX >= this.x + this.width - 10 || mouseY < rowTop
                || mouseY >= this.listBottom || mouseY >= rowTop + this.visibleRows * 18) {
            return null;
        }
        int index = this.itemScroll + (mouseY - rowTop) / 18;
        return index >= 0 && index < this.displayRows.size() ? this.displayRows.get(index) : null;
    }

    private boolean isOverRemove(int mouseX, int mouseY) {
        return mouseX >= this.x + this.width - 62 && mouseX < this.x + this.width - 14;
    }

    private void clampItemScroll() {
        int max = Math.max(0, this.displayRows.size() - this.visibleRows);
        if (this.itemScroll < 0) {
            this.itemScroll = 0;
        } else if (this.itemScroll > max) {
            this.itemScroll = max;
        }
    }

    private int iconSlotX() { return this.x + this.width - 208; }
    private int iconSlotY() { return this.y + 4; }
    public boolean isOverIconSlot(int mouseX, int mouseY) {
        int x = this.iconSlotX();
        int y = this.iconSlotY();
        return mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
    }
    private void drawSelectedIconSlot(FontRenderer font) {
        GenericCategory<?> selected = this.node(this.selectedId);
        if (selected == null || selected.isSystem()) return;
        int x = this.iconSlotX();
        int y = this.iconSlotY();
        Ae2NativeTheme.inset(x, y, 18, 18);
        if (selected.getIcon() != null) {
            CategoryIconRenderer.render(font, selected.getIcon(), x + 1, y + 1, 16);
        }
    }
    public List<String> getIconTooltip() {
        this.refreshStore();
        ArrayList<String> lines = new ArrayList<String>();
        if (!this.isOverIconSlot(this.lastMouseX, this.lastMouseY)) return lines;
        lines.add(Text.tr("\u5206\u7c7b\u56fe\u6807"));
        lines.add(this.domain == CategoryDomain.FLUID
                ? Text.tr("\u9f20\u6807\u62ff\u7740\u6d41\u4f53\u5bb9\u5668\u65f6\u5de6\u952e\u70b9\u51fb\u8bbe\u7f6e")
                : this.domain == CategoryDomain.ESSENTIA
                ? Text.tr("\u9f20\u6807\u62ff\u7740\u6e90\u8d28\u5bb9\u5668\u65f6\u5de6\u952e\u70b9\u51fb\u8bbe\u7f6e")
                : Text.tr("\u9f20\u6807\u62ff\u7740\u7269\u54c1\u65f6\u5de6\u952e\u70b9\u51fb\u8bbe\u7f6e"));
        lines.add(Text.tr("\u7a7a\u624b\u5de6\u952e\u9009\u62e9\u7269\u54c1 / \u6d41\u4f53 / \u6e90\u8d28\u56fe\u6807"));
        lines.add(Text.tr("\u7a7a\u624b\u53f3\u952e\u6e05\u9664\u56fe\u6807"));
        GenericCategory<?> selected = this.node(this.selectedId);
        if (selected != null && selected.getIcon() != null) {
            String name = CategoryIconRenderer.displayName(selected.getIcon());
            if (name != null && !name.trim().isEmpty()) lines.add(name);
        }
        return lines;
    }

    private void drawRow(FontRenderer font, Row row, int rowX, int rowY, int rowW) {
        if (row.favoriteHeader) {
            Ae2NativeTheme.header(rowX, rowY, rowW, 16);
            font.drawString(row.headerText, rowX + 4, rowY + 4, Ae2NativeTheme.TEXT);
            return;
        }
        boolean selected = this.currentSelection().contains(row.category.getId());
        if (selected) {
            Ae2NativeTheme.selectedRow(rowX, rowY, rowW, 16);
        }
        if (selected && this.currentSelection().size() > 1) {
            font.drawString("[x]", rowX + rowW - 26, rowY + 4, -3104179);
        }
        int textX = rowX + 28 + row.depth * 10;
        if (row.hasChildren) {
            font.drawString(this.expanded.contains(row.category.getId()) ? "v" : ">", rowX + 3, rowY + 4, -3104179);
        }
        if (!row.category.isSystem() && row.category.getIcon() != null) {
            CategoryIconRenderer.render(font, row.category.getIcon(), textX - 15, rowY + 3, 12);
        }
        String name = (row.favorite ? Text.tr("[\u6536] ") : "") + row.category.getName()
                + " (" + this.getCategoryCount(row.category.getId()) + ")";
        font.drawString(this.clipped(font, name, rowW - (textX - rowX) - 6), textX, rowY + 4, Ae2NativeTheme.TEXT);
    }

    private void drawFooter(FontRenderer font, int mouseX, int mouseY) {
        if (this.deleteConfirm) {
            String question = Text.tr("\u5220\u9664 \u201c") + this.nameOf(this.deleteId) + "\u201d ?";
            font.drawString(this.clipped(font, question, this.width - 20), this.x + 10, this.y + this.height - 58, Ae2NativeTheme.TEXT);
            this.drawTwoButtons(font, Text.tr("\u786e\u8ba4\u5220\u9664"), Text.tr("\u53d6\u6d88"));
            return;
        }
        if (this.moveMode) {
            String hint = this.message == null || this.message.isEmpty() ? Text.tr("\u9009\u62e9\u65b0\u7236\u5206\u7c7b") : this.message;
            font.drawString(this.clipped(font, hint, this.width - 20), this.x + 10, this.y + this.height - 58, this.messageError ? -34953 : Ae2NativeTheme.TEXT);
            this.drawTwoButtons(font, Text.tr("\u79fb\u5230\u6839\u7ea7"), Text.tr("\u53d6\u6d88"));
            return;
        }
        if (this.inputActive) {
            font.drawString(this.inputLabel(), this.x + 10, this.y + this.height - 58, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.focusInset(this.x + 10, this.y + this.height - 38, this.width - 20, 18);
            this.ensureNativeInput(40, 38);
            if (this.nativeInput != null) {
                this.nativeInput.drawTextBox();
            }
            font.drawString(Text.tr("Enter \u786e\u8ba4 / Esc \u53d6\u6d88"), this.x + 10, this.y + this.height - 18, Ae2NativeTheme.TEXT);
            return;
        }
        String[] labels = new String[]{Text.tr("\u65b0\u5efa"), Text.tr("\u5b50\u7c7b"), Text.tr("\u6539\u540d"), Text.tr("\u5220\u9664"), Text.tr("\u79fb\u52a8"), Text.tr("\u6210\u5458"),
                Text.tr("\u6536\u85cf"), Text.tr("\u6392\u5e8f"), Text.tr("\u64a4\u9500"), Text.tr("\u91cd\u505a")};
        int buttonW = (this.width - 20 - 36) / 10;
        for (int i = 0; i < labels.length; ++i) {
            int bx = this.x + 10 + i * (buttonW + 4);
            int by = this.y + this.height - 30;
            Ae2NativeTheme.buttonFrame(bx, by, buttonW, 18);
            Ae2NativeTheme.centerText(font, labels[i], bx, by, buttonW, 18, Ae2NativeTheme.TEXT);
        }
    }

    private void drawTwoButtons(FontRenderer font, String left, String right) {
        int buttonW = (this.width - 24) / 2;
        int by = this.y + this.height - 32;
        Ae2NativeTheme.buttonFrame(this.x + 10, by, buttonW, 18);
        Ae2NativeTheme.centerText(font, left, this.x + 10, by, buttonW, 18, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(this.x + 14 + buttonW, by, buttonW, 18);
        Ae2NativeTheme.centerText(font, right, this.x + 14 + buttonW, by, buttonW, 18, Ae2NativeTheme.TEXT);
    }

    private void drawFourButtons(FontRenderer font, String a, String b, String c, String d) {
        String[] labels = new String[]{a, b, c, d};
        int buttonW = (this.width - 20 - 12) / 4;
        int by = this.y + this.height - 32;
        for (int i = 0; i < labels.length; ++i) {
            int bx = this.x + 10 + i * (buttonW + 4);
            Ae2NativeTheme.buttonFrame(bx, by, buttonW, 18);
            Ae2NativeTheme.centerText(font, labels[i], bx, by, buttonW, 18, Ae2NativeTheme.TEXT);
        }
    }

    private boolean isOverFourButton(int mouseX, int mouseY, int index) {
        int buttonW = (this.width - 20 - 12) / 4;
        int by = this.y + this.height - 32;
        int bx = this.x + 10 + index * (buttonW + 4);
        return mouseY >= by && mouseY < by + 18 && mouseX >= bx && mouseX < bx + buttonW;
    }

    private String inputLabel() {
        if (this.inputMode == InputMode.RENAME) {
            return Text.tr("\u91cd\u547d\u540d\u5206\u7c7b");
        }
        if (this.inputMode == InputMode.CHILD) {
            return Text.tr("\u65b0\u5efa\u5b50\u5206\u7c7b");
        }
        return Text.tr("\u65b0\u5efa\u6839\u5206\u7c7b");
    }

    private int actionAt(int mouseX, int mouseY) {
        int buttonW = (this.width - 20 - 36) / 10;
        int by = this.y + this.height - 30;
        if (mouseY < by || mouseY >= by + 18) {
            return -1;
        }
        for (int i = 0; i < 10; ++i) {
            int bx = this.x + 10 + i * (buttonW + 4);
            if (mouseX < bx || mouseX >= bx + buttonW) continue;
            return i;
        }
        return -1;
    }

    private boolean isOverTwoButton(int mouseX, int mouseY, int index) {
        int buttonW = (this.width - 24) / 2;
        int by = this.y + this.height - 32;
        int bx = this.x + 10 + index * (buttonW + 4);
        return mouseY >= by && mouseY < by + 18 && mouseX >= bx && mouseX < bx + buttonW;
    }

    private boolean isOverClose(int mouseX, int mouseY) {
        return mouseX >= this.x + this.width - 22 && mouseX < this.x + this.width - 8 && mouseY >= this.y + 8 && mouseY < this.y + 22;
    }

    private boolean isOverGroupButton(int mouseX, int mouseY) {
        return mouseX >= this.x + this.width - 180 && mouseX < this.x + this.width - 32
                && mouseY >= this.y + 5 && mouseY < this.y + 23;
    }

    private boolean isOverArrow(int mouseX, int mouseY, Row row) {
        int index = this.rows.indexOf(row);
        if (index < this.scroll) {
            return false;
        }
        int rowY = this.listTop + (index - this.scroll) * 18;
        return mouseX >= this.x + 10 && mouseX < this.x + 24 && mouseY >= rowY && mouseY < rowY + 16;
    }

    private Row rowAt(int mouseX, int mouseY) {
        if (mouseX < this.x + 10 || mouseX >= this.x + this.width - 10 || mouseY < this.listTop || mouseY >= this.listBottom || mouseY >= this.listTop + this.visibleRows * ROW_HEIGHT) {
            return null;
        }
        int index = this.scroll + (mouseY - this.listTop) / 18;
        return index >= 0 && index < this.rows.size() ? this.rows.get(index) : null;
    }

    private void ensureNativeInput(int maxLength, int yOffset) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        if (font == null) {
            return;
        }
        if (this.nativeInput == null) {
            this.nativeInput = new GuiTextField(font, this.x + 10, this.y + this.height - yOffset, this.width - 20, 18);
            this.nativeInput.setEnableBackgroundDrawing(false);
        }
        this.nativeInput.xPosition = this.x + 10;
        this.nativeInput.yPosition = this.y + this.height - yOffset + (18 - font.FONT_HEIGHT) / 2;
        this.nativeInput.width = this.width - 20;
        this.nativeInput.height = font.FONT_HEIGHT;
        this.nativeInput.setMaxStringLength(maxLength);
        this.nativeInput.setVisible(true);
        this.nativeInput.setFocused(true);
    }

    private void syncNativeInput() {
        if (this.nativeInput == null) {
            return;
        }
        if (this.conditionMode) {
            this.conditionText = this.nativeInput.getText();
            this.conditionCursor = this.conditionText.length();
        } else if (this.inputActive) {
            this.inputText = this.nativeInput.getText();
            this.inputCursor = this.inputText.length();
        }
    }

    private void releaseNativeInput() {
        if (this.nativeInput != null) {
            this.nativeInput.setFocused(false);
        }
    }

    private void beginInput(InputMode mode, String parentId, String renameId) {
        GenericCategory<?> category;
        this.inputMode = mode;
        this.inputParentId = parentId;
        this.inputRenameId = renameId;
        this.inputActive = true;
        this.message = null;
        this.inputText = mode == InputMode.RENAME ? ((category = this.node(renameId)) == null ? "" : category.getName()) : "";
        this.inputCursor = this.inputText.length();
        this.lastInputAt = 0L;
        this.ensureNativeInput(40, 38);
        if (this.nativeInput != null) {
            this.nativeInput.setText(this.inputText);
            this.nativeInput.setCursorPositionEnd();
            this.nativeInput.setFocused(true);
        }
    }

    private void commitInput() {
        String name = this.inputText.trim();
        if (name.isEmpty()) {
            this.setError(Text.tr("\u540d\u79f0\u4e0d\u80fd\u4e3a\u7a7a"));
            return;
        }
        if (this.inputMode == InputMode.ROOT) {
            this.createCategory(name, null);
        } else if (this.inputMode == InputMode.CHILD) {
            this.createCategory(name, this.inputParentId);
        } else if (this.inputMode == InputMode.RENAME) {
            GenericCategory<?> category = this.node(this.inputRenameId);
            if (category == null || category.isSystem()) {
                this.setError(Text.tr("\u5206\u7c7b\u4e0d\u5b58\u5728\u6216\u4e0d\u53ef\u91cd\u547d\u540d"));
            } else {
                Object before = this.captureDomainSnapshot();
                if (this.domain == CategoryDomain.ITEM) category.setName(name);
                else this.genericStore().renameCategory(category.getId(), name);
                if (!this.saveOrError(Text.tr("\u5206\u7c7b\u5df2\u91cd\u547d\u540d"))) {
                    this.restoreDomainSnapshot(before);
                } else {
                    this.recordDomainEdit(before);
                }
            }
        }
        this.inputActive = false;
        this.inputMode = InputMode.NONE;
        this.inputText = "";
        this.inputCursor = 0;
        this.releaseNativeInput();
    }

    private void createCategory(String name, String parentId) {
        GenericCategory<?> parent;
        if (parentId != null && ((parent = this.node(parentId)) == null || parent.isSystem())) {
            this.setError(Text.tr("\u7236\u5206\u7c7b\u65e0\u6548"));
            return;
        }
        String id = "cat:" + UUID.randomUUID();
        int order = 1;
        for (GenericCategory<?> sibling : this.children(parentId)) {
            order = Math.max(order, sibling.getOrder() + 1);
        }
        try {
            Object before = this.captureDomainSnapshot();
            if (this.domain == CategoryDomain.ITEM) this.store.addCategory(id, name, parentId, order);
            else this.genericStore().addCategory(id, name, parentId, order);
            if (!this.saveOrError(Text.tr("\u5206\u7c7b\u5df2\u521b\u5efa"))) {
                this.restoreDomainSnapshot(before);
                return;
            }
            this.recordDomainEdit(before);
            this.setSingleSelection(id);
            this.ensureExpanded(id);
            this.ensureSelectedRowVisible();
        }
        catch (IllegalArgumentException error) {
            this.setError(Text.tr("\u521b\u5efa\u5931\u8d25: ") + error.getMessage());
        }
    }

    private void confirmDelete() {
        GenericCategory<?> category = this.node(this.deleteId);
        if (category == null || category.isSystem()) {
            this.deleteConfirm = false;
            this.setError(Text.tr("\u5206\u7c7b\u4e0d\u5b58\u5728\u6216\u4e0d\u53ef\u5220\u9664"));
            return;
        }
        String parentId = category.getParentId();
        this.deleteConfirm = false;
        Object before = this.captureDomainSnapshot();
        boolean saved = this.domain == CategoryDomain.ITEM ? this.deleteItemCategory(category)
                : this.deleteGenericCategory(this.genericStore());
        if (!saved) {
            this.restoreDomainSnapshot(before);
            this.buildRows();
            return;
        }
        this.recordDomainEdit(before);
        this.expanded.remove(this.deleteId);
        this.setSingleSelection(parentId != null && this.node(parentId) != null ? parentId : CategoryStore.SYSTEM_ALL);
        this.ensureSelectedRowVisible();
    }

    private boolean deleteItemCategory(GenericCategory<?> category) {
        List<Category> children = this.store.getChildren(this.deleteId);
        CategoryStore.RemovalResult result = this.store.removeCategory(this.deleteId);
        if (!result.removed) {
            this.setError(Text.tr("\u5220\u9664\u5931\u8d25: ") + result.reason);
            return false;
        }
        if (this.saveOrError(Text.tr("\u5df2\u5220\u9664\uff1b\u5feb\u7167\u7269\u54c1 ") + result.removedManualItems.size() + Text.tr(" \u4e2a\uff0c\u89c4\u5219") + (result.removedRule == null ? Text.tr("\u65e0") : Text.tr("\u5df2\u4fdd\u7559\u5feb\u7167")))) return true;
        Category restored = this.store.addCategory(result.id, result.removedName, result.previousParentId, category.getOrder());
        for (ItemKey key : result.removedManualItems) restored.addManualItem(key);
        for (ItemKey key : result.removedExcludedItems) restored.addExcludedItem(key);
        restored.setRule(result.removedRule);
        for (Category child : children) this.store.moveCategory(child.getId(), result.id);
        return false;
    }

    private <K extends CategoryKey> boolean deleteGenericCategory(GenericCategoryStore<K> tree) {
        List<GenericCategory<K>> children = tree.getChildren(this.deleteId);
        GenericCategoryStore.RemovalSnapshot<K> snapshot = tree.removeCategory(this.deleteId);
        if (snapshot == null) {
            this.setError(Text.tr("分类不存在或不可删除"));
            return false;
        }
        if (this.saveOrError(Text.tr("已删除"))) return true;
        GenericCategory<K> old = snapshot.category;
        GenericCategory<K> restored = tree.addCategory(old.getId(), old.getName(), old.getParentId(), old.getOrder());
        for (K key : snapshot.manualItems) restored.addManualItem(key);
        for (K key : snapshot.excludedItems) restored.addExcludedItem(key);
        for (GenericCategory<K> child : children) tree.moveCategory(child.getId(), old.getId());
        return false;
    }

    private void moveTo(String targetId) {
        GenericCategory<?> target;
        GenericCategory<?> moved = this.node(this.moveId);
        if (moved == null || moved.isSystem()) {
            this.moveMode = false;
            this.setError(Text.tr("\u5206\u7c7b\u4e0d\u5b58\u5728\u6216\u4e0d\u53ef\u79fb\u52a8"));
            return;
        }
        if (targetId != null && ((target = this.node(targetId)) == null || target.isSystem())) {
            this.setError(Text.tr("\u4e0d\u80fd\u79fb\u52a8\u5230\u7cfb\u7edf\u5206\u7c7b"));
            return;
        }
        try {
            String previous = moved.getParentId();
            Object before = this.captureDomainSnapshot();
            this.moveCategory(targetId);
            if (!this.saveOrError(Text.tr("\u5206\u7c7b\u5df2\u79fb\u52a8"))) {
                this.restoreDomainSnapshot(before);
                return;
            }
            this.recordDomainEdit(before);
            this.moveMode = false;
            this.ensureExpanded(this.moveId);
            this.ensureSelectedRowVisible();
        }
        catch (IllegalArgumentException error) {
            this.setError(Text.tr("\u79fb\u52a8\u5931\u8d25: ") + error.getMessage());
        }
    }

    private void moveCategory(String targetId) {
        // Both stores reject self and descendant targets before changing the parent.
        if (this.domain == CategoryDomain.ITEM) this.store.moveCategory(this.moveId, targetId);
        else this.genericStore().moveCategory(this.moveId, targetId);
    }

    private boolean saveOrError(String success) {
        if (!this.storage.save()) {
            this.setError(this.storage.getSaveError());
            return false;
        }
        this.message = success;
        this.messageError = false;
        return true;
    }

    public void close() {
        if (!this.storage.save()) {
            this.setError(this.storage.getSaveError());
            return;
        }
        this.open = false;
        this.inputActive = false;
        this.deleteConfirm = false;
        this.moveMode = false;
        this.categorySearchText = "";
        if (this.categorySearchField != null) this.categorySearchField.setText("");
        this.message = null;
    }

    private void setError(String error) {
        this.message = error;
        this.messageError = true;
    }

    private String nameOf(String id) {
        GenericCategory<?> category = this.node(id);
        return category == null ? "?" : category.getName();
    }

    private GenericCategoryStore<?> genericStore() {
        if (this.domain == CategoryDomain.FLUID) return this.group.getFluid();
        if (this.domain == CategoryDomain.ESSENTIA) return this.group.getEssentia();
        throw new IllegalStateException("Item uses CategoryStore");
    }

    private GenericCategory<?> node(String id) {
        if (this.domain == CategoryDomain.ITEM) return this.store.get(id);
        if (CategoryStore.SYSTEM_ALL.equals(id)) return this.allNode;
        if (CategoryStore.SYSTEM_UNCATEGORIZED.equals(id)) return this.uncategorizedNode;
        return this.genericStore().get(id);
    }

    private List<? extends GenericCategory<?>> children(String id) {
        if (this.domain == CategoryDomain.ITEM) return this.store.getChildren(id);
        return this.genericStore().getChildren(id);
    }

    private void refreshStore() {
        CategoryGroup current = this.storage.getCurrentGroup();
        String context = this.storage.getGroupContextKey();
        boolean spaceChanged = this.group != current || !contextEquals(this.treeContext, context);
        if (spaceChanged) {
            this.group = current;
            this.store = current.getItem();
            this.treeContext = context;
            this.selections.clear();
            this.selectedSets.clear();
            this.selectionAnchors.clear();
            this.intersectionModes.clear();
            this.labels.clear();
        }
        if (spaceChanged || this.treeDomain != this.domain) {
            this.treeDomain = this.domain;
            this.resetTree();
        }
        this.ensureSelectionState();
    }

    private void ensureSelectionState() {
        LinkedHashSet<String> selected = this.selectedSets.get(this.domain);
        if (selected == null) {
            selected = new LinkedHashSet<String>();
            String primary = this.selections.get(this.domain);
            if (primary == null && this.domain == CategoryDomain.ITEM) {
                primary = this.storage.getSelectedCategoryId();
            }
            if (primary != null && this.node(primary) != null) selected.add(primary);
            if (selected.isEmpty()) selected.add(CategoryStore.SYSTEM_ALL);
            this.selectedSets.put(this.domain, selected);
        }
        java.util.Iterator<String> iterator = selected.iterator();
        while (iterator.hasNext()) {
            String id = iterator.next();
            if (this.node(id) == null) iterator.remove();
        }
        if (selected.size() > 1 && selected.contains(CategoryStore.SYSTEM_ALL)) {
            selected.remove(CategoryStore.SYSTEM_ALL);
        }
        if (selected.isEmpty()) selected.add(CategoryStore.SYSTEM_ALL);
        String primary = this.selections.get(this.domain);
        if (primary == null || !selected.contains(primary)) {
            primary = selected.iterator().next();
            this.selections.put(this.domain, primary);
        }
        this.selectedId = primary;
        if (this.domain == CategoryDomain.ITEM && primary != null
                && !primary.equals(this.storage.getSelectedCategoryId())) {
            this.storage.setSelectedCategoryId(primary);
        }
    }

    private void resetTree() {
        this.rows.clear();
        this.expanded.clear();
        if (this.domain == CategoryDomain.ITEM) {
            for (Category category : this.store.getNormalCategories()) this.expanded.add(category.getId());
        } else {
            this.allNode = new GenericCategory<CategoryKey>(CategoryStore.SYSTEM_ALL,
                    this.domain == CategoryDomain.FLUID ? Text.tr("全部流体") : Text.tr("全部源质"), null, Integer.MIN_VALUE, true);
            this.uncategorizedNode = new GenericCategory<CategoryKey>(CategoryStore.SYSTEM_UNCATEGORIZED,
                    Text.tr("未分类"), null, Integer.MAX_VALUE, true);
            for (GenericCategory<?> category : this.genericStore().getCategories()) this.expanded.add(category.getId());
        }
        this.scroll = 0;
        this.itemMode = this.conditionMode = this.inputActive = this.deleteConfirm = this.moveMode = false;
        this.addSourceMode = false;
        this.sortMode = false;
        this.sortConfirmName = false;
        this.batchMenuOpen = false;
        this.batchTargetPicker = false;
        this.batchRemoveAllConfirm = false;
        this.batchTargets.clear();
        this.removeMode = false;
        this.removeSelection.clear();
        this.expandedNameGroups.clear();
        this.memberSearchText = "";
        if (this.memberSearchField != null) this.memberSearchField.setText("");
        this.displayRows.clear();
        this.itemRows.clear();
        this.itemScroll = 0;
        this.itemRowsDirty = true;
        this.lookupHoverKey = null;
        this.lookupHoverLabel = null;
        this.pendingLookupKeys = null;
        this.pendingLookupLabels = null;
        this.pendingAddCategoryId = this.pendingNeiCategoryId = this.pendingAttributeCategoryId = null;
        this.pendingAttributeBatchCategoryId = null;
        this.pendingIconPickerCategoryId = null;
        this.pendingGroupPicker = false;
        this.inputParentId = this.inputRenameId = this.deleteId = this.moveId = null;
        this.inputMode = InputMode.NONE;
        this.inputText = this.conditionText = "";
        this.inputCursor = this.conditionCursor = 0;
        this.releaseNativeInput();
        this.nativeInput = null;
        this.message = null;
        this.messageError = false;
    }

    private void buildRows() {
        this.rows.clear();
        String search = this.open && this.categorySearchText != null
                ? this.categorySearchText.trim().toLowerCase(Locale.ROOT) : "";
        if (!search.isEmpty()) {
            for (GenericCategory<?> category : this.allCategories()) {
                String name = category.getName() == null ? "" : category.getName().toLowerCase(Locale.ROOT);
                // Never search internal IDs here: generated IDs may contain
                // arbitrary digits and make every numeric query match all rows.
                if (name.contains(search)) {
                    this.rows.add(new Row(category, 0, false));
                }
            }
            return;
        }
        List<GenericCategory<?>> favorites = new ArrayList<GenericCategory<?>>();
        for (GenericCategory<?> category : this.allCategories()) if (category.isFavorite()) favorites.add(category);
        if (!favorites.isEmpty()) {
            java.util.Collections.sort(favorites, new java.util.Comparator<GenericCategory<?>>() {
                @Override public int compare(GenericCategory<?> a, GenericCategory<?> b) {
                    int value = Integer.compare(a.getFavoriteOrder(), b.getFavoriteOrder());
                    return value != 0 ? value : a.getName().compareToIgnoreCase(b.getName());
                }
            });
            this.rows.add(Row.header(Text.tr("\u6536\u85cf (") + favorites.size() + ")" + (this.favoritesCollapsed ? " >" : " v")));
            if (!this.favoritesCollapsed) {
                for (GenericCategory<?> favorite : favorites) this.rows.add(new Row(favorite, 0, false, true));
            }
        }
        this.rows.add(new Row(this.node(CategoryStore.SYSTEM_ALL), 0, false));
        this.rows.add(new Row(this.node(CategoryStore.SYSTEM_UNCATEGORIZED), 0, false));
        this.addChildren(null, 0);
    }

    private void addChildren(String parentId, int depth) {
        for (GenericCategory<?> category : this.children(parentId)) {
            boolean hasChildren = !this.children(category.getId()).isEmpty();
            this.rows.add(new Row(category, depth, hasChildren));
            if (hasChildren && this.expanded.contains(category.getId())) this.addChildren(category.getId(), depth + 1);
        }
    }

    private void ensureExpanded(String id) {
        GenericCategory<?> category = this.node(id);
        while (category != null && category.getParentId() != null) {
            this.expanded.add(category.getParentId());
            category = this.node(category.getParentId());
        }
    }

    private void ensureSelectedRowVisible() {
        int view;
        this.buildRows();
        int index = -1;
        for (int i = 0; i < this.rows.size(); ++i) {
            if (this.rows.get((int)i).category == null || !this.selectedId.equals(this.rows.get((int)i).category.getId())) continue;
            index = i;
            break;
        }
        if (index < 0) {
            return;
        }
        int n = view = this.visibleRows > 0 ? this.visibleRows : Math.max(1, (this.listBottom - this.listTop) / 18);
        if (view <= 0) {
            view = 6;
        }
        if (index < this.scroll) {
            this.scroll = index;
        } else if (index >= this.scroll + view) {
            this.scroll = index - view + 1;
        }
        this.clampScroll();
    }

    private void clampScroll() {
        int max = Math.max(0, this.rows.size() - this.visibleRows);
        if (this.scroll < 0) {
            this.scroll = 0;
        } else if (this.scroll > max) {
            this.scroll = max;
        }
    }

    private static boolean contextEquals(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private boolean isPasteCombo(int keyCode) {
        return keyCode == 47 && (Keyboard.isKeyDown((int)29) || Keyboard.isKeyDown((int)157));
    }

    private void pasteClipboard(int maxLength) {
        int room;
        String clipboard = GuiScreen.getClipboardString();
        if (clipboard == null || clipboard.isEmpty()) {
            return;
        }
        StringBuilder clean = new StringBuilder();
        for (int i = 0; i < clipboard.length() && clean.length() < maxLength; ++i) {
            char c = clipboard.charAt(i);
            if (c == '\r' || c == '\n' || c == '\t') {
                clean.append(' ');
                continue;
            }
            if (c < ' ') continue;
            clean.append(c);
        }
        if (clean.length() == 0) {
            return;
        }
        if (this.conditionMode) {
            room = Math.max(0, maxLength - this.conditionText.length());
            String insert = clean.substring(0, Math.min(room, clean.length()));
            this.conditionText = this.conditionText.substring(0, this.conditionCursor) + insert + this.conditionText.substring(this.conditionCursor);
            this.conditionCursor += insert.length();
        } else if (this.inputActive) {
            room = Math.max(0, maxLength - this.inputText.length());
            String insert = clean.substring(0, Math.min(room, clean.length()));
            this.inputText = this.inputText.substring(0, this.inputCursor) + insert + this.inputText.substring(this.inputCursor);
            this.inputCursor += insert.length();
        }
    }

    private String clipped(FontRenderer font, String text, int maxWidth) {
        String result;
        String string = result = text == null ? "" : text;
        while (result.length() > 0 && font.getStringWidth(result) > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    public static final class Row {
        public final GenericCategory<?> category;
        public final int depth;
        public final boolean hasChildren;
        public final boolean favorite;
        public final boolean favoriteHeader;
        public final String headerText;

        Row(GenericCategory<?> category, int depth, boolean hasChildren) {
            this(category, depth, hasChildren, false, false, null);
        }

        Row(GenericCategory<?> category, int depth, boolean hasChildren, boolean favorite) {
            this(category, depth, hasChildren, favorite, false, null);
        }

        private Row(GenericCategory<?> category, int depth, boolean hasChildren, boolean favorite,
                boolean favoriteHeader, String headerText) {
            this.category = category;
            this.depth = depth;
            this.hasChildren = hasChildren;
            this.favorite = favorite;
            this.favoriteHeader = favoriteHeader;
            this.headerText = headerText;
        }

        static Row header(String text) {
            return new Row(null, 0, false, false, true, text);
        }
    }

    private static final class ItemRow {
        final CategoryKey key;
        final ItemView view;
        final String baseLabel;
        String label;
        final String source;
        boolean groupHeader;
        String groupKey;
        java.util.List<ItemRow> variants;

        ItemRow(CategoryKey key, ItemView view, String label, String source) {
            this.key = key;
            this.view = view;
            this.baseLabel = label;
            this.label = label;
            this.source = source;
        }
    }

    public static interface UniverseProvider {
        public List<ItemView> get();
    }

    private static enum InputMode {
        NONE,
        ROOT,
        CHILD,
        RENAME;

    }
}

