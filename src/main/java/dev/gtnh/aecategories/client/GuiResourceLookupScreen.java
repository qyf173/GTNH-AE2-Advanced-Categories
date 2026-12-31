package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.BatchEditResult;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.GenericCategory;
import dev.gtnh.aecategories.core.category.ReverseMembership;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Simple text-list reverse membership lookup with one-save commit and undo. */
public final class GuiResourceLookupScreen extends GuiScreen {

    private final GuiScreen parent;
    private final CategoryPanel panel;
    private final CategoryDomain domain;
    private CategoryKey key;
    private String label;
    private final List<CategoryKey> batchKeys;
    private final List<String> batchLabels;
    private int batchIndex;
    private final List<Row> rows = new ArrayList<Row>();
    private final Map<String, Boolean> desired = new LinkedHashMap<String, Boolean>();
    private final java.util.Set<String> collapsed = new java.util.HashSet<String>();
    private GuiTextField search;
    private String searchText = "";
    private String message = "";
    private int scroll;
    private int x;
    private int y;
    private int w;
    private int h;

    public GuiResourceLookupScreen(GuiScreen parent, CategoryPanel panel, CategoryDomain domain,
            CategoryKey key, String label) {
        this.parent = parent;
        this.panel = panel;
        this.domain = domain;
        this.key = key;
        this.label = label == null ? String.valueOf(key) : label;
        this.batchKeys = null;
        this.batchLabels = null;
    }

    public GuiResourceLookupScreen(GuiScreen parent, CategoryPanel panel, CategoryDomain domain,
            List<CategoryKey> keys, List<String> labels) {
        this.parent = parent;
        this.panel = panel;
        this.domain = domain;
        this.batchKeys = keys == null ? new ArrayList<CategoryKey>() : new ArrayList<CategoryKey>(keys);
        this.batchLabels = labels == null ? null : new ArrayList<String>(labels);
        if (this.batchKeys.isEmpty()) throw new IllegalArgumentException("keys");
        this.batchIndex = 0;
        this.key = this.batchKeys.get(0);
        this.label = this.batchLabel(0);
    }

    private String batchLabel(int index) {
        if (this.batchLabels != null && index >= 0 && index < this.batchLabels.size()) {
            String value = this.batchLabels.get(index);
            if (value != null) return value;
        }
        CategoryKey value = this.batchKeys.get(index);
        return value == null ? "" : String.valueOf(value);
    }

    private boolean isBatch() { return this.batchKeys != null && this.batchKeys.size() > 1; }

    private void switchBatch(int delta) {
        if (!this.isBatch()) return;
        int next = this.batchIndex + delta;
        if (next < 0 || next >= this.batchKeys.size()) return;
        this.batchIndex = next;
        this.key = this.batchKeys.get(next);
        this.label = this.batchLabel(next);
        this.desired.clear();
        this.searchText = "";
        if (this.search != null) this.search.setText("");
        this.scroll = 0;
        this.message = Text.tr("切换物品会重置当前未保存的勾选");
        this.rebuild();
    }

    @Override
    public void initGui() {
        this.panel.setDomain(this.domain);
        this.w = Math.min(560, this.width - 16);
        this.h = Math.min(440, this.height - 16);
        this.x = (this.width - this.w) / 2;
        this.y = (this.height - this.h) / 2;
        this.search = new GuiTextField(this.fontRendererObj, this.x + 10, this.y + 28, this.w - 20, 16);
        this.search.setMaxStringLength(80);
        this.search.setFocused(true);
        this.rebuild();
    }

    private void rebuild() {
        this.rows.clear();
        this.addRows(null, 0, this.searchText.trim().toLowerCase(Locale.ROOT));
    }

    private void addRows(String parentId, int depth, String query) {
        Map<String, ReverseMembership.Status> statuses = this.statuses();
        List<GenericCategory<?>> categories = this.categories();
        for (GenericCategory<?> category : categories) {
            boolean isChild = parentId == null ? category.getParentId() == null
                    : parentId.equals(category.getParentId());
            if (!isChild) continue;
            boolean self = query.isEmpty() || category.getName() != null
                    && category.getName().toLowerCase(Locale.ROOT).contains(query);
            boolean descendants = this.hasMatchingChild(category, categories, query);
            if (!self && !descendants) continue;
            ReverseMembership.Status status = statuses.get(category.getId());
            if (status == null) status = ReverseMembership.Status.NONE;
            if (!this.desired.containsKey(category.getId())) {
                this.desired.put(category.getId(), status == ReverseMembership.Status.DIRECT
                        || status == ReverseMembership.Status.INHERITED);
            }
            boolean hasChildren = this.hasChild(category, categories);
            String inheritedSource = status == ReverseMembership.Status.INHERITED
                    ? this.inheritedSource(category, categories, statuses) : null;
            this.rows.add(new Row(category, status, this.desired.get(category.getId()), depth, hasChildren,
                    inheritedSource));
            if (hasChildren && (query.isEmpty() ? !this.collapsed.contains(category.getId()) : true)) {
                this.addRows(category.getId(), depth + 1, query);
            }
        }
    }

    private String inheritedSource(GenericCategory<?> parent, List<GenericCategory<?>> categories,
            Map<String, ReverseMembership.Status> statuses) {
        for (GenericCategory<?> other : categories) {
            if (other.getId().equals(parent.getId())) continue;
            if (!this.isDescendant(other, parent.getId(), categories)) continue;
            if (statuses.get(other.getId()) == ReverseMembership.Status.DIRECT) return other.getName();
        }
        return null;
    }

    private boolean isDescendant(GenericCategory<?> category, String ancestorId,
            List<GenericCategory<?>> categories) {
        java.util.Set<String> seen = new java.util.HashSet<String>();
        String parent = category.getParentId();
        while (parent != null && seen.add(parent)) {
            if (parent.equals(ancestorId)) return true;
            GenericCategory<?> node = null;
            for (GenericCategory<?> candidate : categories) {
                if (candidate.getId().equals(parent)) { node = candidate; break; }
            }
            if (node == null) return false;
            parent = node.getParentId();
        }
        return false;
    }

    private boolean hasChild(GenericCategory<?> category, List<GenericCategory<?>> categories) {
        for (GenericCategory<?> other : categories) {
            if (category.getId().equals(other.getParentId())) return true;
        }
        return false;
    }

    private boolean hasMatchingChild(GenericCategory<?> category, List<GenericCategory<?>> categories,
            String query) {
        if (query.isEmpty()) return this.hasChild(category, categories);
        for (GenericCategory<?> other : categories) {
            if (!category.getId().equals(other.getParentId())) continue;
            if (other.getName() != null && other.getName().toLowerCase(Locale.ROOT).contains(query)) return true;
            if (this.hasMatchingChild(other, categories, query)) return true;
        }
        return false;
    }

    private List<GenericCategory<?>> categories() {
        CollectionGuard guard = new CollectionGuard();
        return guard.categories();
    }

    private Map<String, ReverseMembership.Status> statuses() {
        CollectionGuard guard = new CollectionGuard();
        return guard.statuses();
    }

    private int depth(GenericCategory<?> category) {
        int depth = 0;
        GenericCategory<?> current = category;
        java.util.Set<String> seen = new java.util.HashSet<String>();
        while (current != null && current.getParentId() != null && seen.add(current.getId())) {
            current = this.panel.getNode(current.getParentId());
            depth++;
        }
        return depth;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        Ae2NativeTheme.panel(this.x, this.y, this.w, this.h);
        Ae2NativeTheme.header(this.x + 4, this.y + 4, this.w - 8, 20);
        String title = Text.tr("\u8d44\u6e90\u5f52\u5c5e") + (this.isBatch()
                ? " (" + (this.batchIndex + 1) + "/" + this.batchKeys.size() + ")" : "");
        this.fontRendererObj.drawString(title, this.x + 10, this.y + 9, Ae2NativeTheme.TEXT);
        int labelX = this.x + 10 + this.fontRendererObj.getStringWidth(title) + 12;
        this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(this.label,
                this.x + this.w - labelX - 8), labelX, this.y + 9, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.inset(this.x + 8, this.y + 26, this.w - 16, 20);
        this.search.xPosition = this.x + 10;
        this.search.yPosition = this.y + 28;
        this.search.width = this.w - 20;
        this.search.drawTextBox();
        this.fontRendererObj.drawString(Text.tr("\u52fe\u9009 = \u4fdd\u5b58\u540e\u662f\u5426\u5c5e\u4e8e\u6b64\u5206\u7c7b\uff1b\u884c\u5185\u6587\u5b57 = \u5f53\u524d\u5f52\u5c5e\u72b6\u6001"),
                this.x + 10, this.y + 49, Ae2NativeTheme.TEXT);
        int top = this.y + 64;
        int visible = this.visibleRows();
        int max = Math.max(0, this.rows.size() - visible);
        if (this.scroll > max) this.scroll = max;
        for (int i = 0; i < visible && this.scroll + i < this.rows.size(); i++) {
            Row row = this.rows.get(this.scroll + i);
            int yy = top + i * 16;
            if (row.chosen) Ae2NativeTheme.selectedRow(this.x + 8, yy, this.w - 16, 15);
            String current;
            if (row.status == ReverseMembership.Status.DIRECT) {
                current = Text.tr("\u5f53\u524d\uff1a\u76f4\u63a5\u5c5e\u4e8e\u6b64\u5206\u7c7b");
            } else if (row.status == ReverseMembership.Status.INHERITED) {
                current = row.inheritedSource == null
                        ? Text.tr("\u5f53\u524d\uff1a\u56e0\u5b50\u5206\u7c7b\u7ee7\u627f\u800c\u5728\u6b64\u663e\u793a")
                        : Text.tr("\u5f53\u524d\uff1a\u56e0\u5c5e\u4e8e\u5b50\u5206\u7c7b\u300c") + row.inheritedSource + Text.tr("\u300d\u800c\u5728\u6b64\u663e\u793a");
            } else if (row.status == ReverseMembership.Status.EXCLUDED) {
                current = Text.tr("\u5f53\u524d\uff1a\u672c\u7ea7\u6392\u9664\uff0c\u4e0d\u5728\u6b64\u5206\u7c7b\u663e\u793a");
            } else {
                current = Text.tr("\u5f53\u524d\uff1a\u4e0d\u5c5e\u4e8e\u6b64\u5206\u7c7b");
            }
            String after = row.chosen ? Text.tr("\u4fdd\u5b58\u540e\uff1a\u5c5e\u4e8e\u6b64\u5206\u7c7b") : Text.tr("\u4fdd\u5b58\u540e\uff1a\u4e0d\u5c5e\u4e8e\u6b64\u5206\u7c7b");
            String text = (row.chosen ? "[\u221a] " : "[ ] ") + row.category.getName()
                    + " \u2014 " + current + "\uff1b" + after;
            if (row.hasChildren) {
                this.fontRendererObj.drawString(this.collapsed.contains(row.category.getId())
                        && this.searchText.trim().isEmpty() ? ">" : "v",
                        this.x + 10 + row.depth * 8, yy + 3, Ae2NativeTheme.TEXT);
            }
            this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(text, this.w - 40),
                    this.x + 22 + row.depth * 8, yy + 3, Ae2NativeTheme.TEXT);
        }
        if (this.rows.isEmpty()) {
            this.fontRendererObj.drawString(Text.tr("\u6ca1\u6709\u5339\u914d\u5206\u7c7b"), this.x + 12, top + 4, Ae2NativeTheme.TEXT);
        }
        if (this.rows.size() > visible) {
            this.fontRendererObj.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), this.x + this.w - 58, this.y + this.h - 48,
                    Ae2NativeTheme.TEXT);
        }
        if (this.isBatch()) {
            int navY = this.y + this.h - 54;
            this.button(Text.tr("\u4e0a\u4e00\u4e2a"), this.x + 10, navY, 54);
            this.button(Text.tr("\u4e0b\u4e00\u4e2a"), this.x + 68, navY, 54);
            this.fontRendererObj.drawString((this.batchIndex + 1) + " / " + this.batchKeys.size(),
                    this.x + 130, navY + 4, Ae2NativeTheme.TEXT);
        }
        this.fontRendererObj.drawString(this.message == null ? "" : this.message, this.x + 10, this.y + this.h - 30,
                Ae2NativeTheme.TEXT);
        this.button(Text.tr("\u4fdd\u5b58"), this.x + 10, this.y + this.h - 20, (this.w - 24) / 2);
        this.button(Text.tr("\u8fd4\u56de"), this.x + 14 + (this.w - 24) / 2, this.y + this.h - 20, (this.w - 24) / 2);
    }

    private int visibleRows() {
        return Math.max(1, (this.h - 124) / 16);
    }

    private void button(String label, int bx, int by, int bw) {
        Ae2NativeTheme.buttonFrame(bx, by, bw, 16);
        Ae2NativeTheme.centerText(this.fontRendererObj, label, bx, by, bw, 16, Ae2NativeTheme.TEXT);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (this.isBatch() && mouseY >= this.y + this.h - 54 && mouseY < this.y + this.h - 38) {
            if (mouseX >= this.x + 10 && mouseX < this.x + 64) {
                this.switchBatch(-1);
                return;
            }
            if (mouseX >= this.x + 68 && mouseX < this.x + 122) {
                this.switchBatch(1);
                return;
            }
        }
        int bw = (this.w - 24) / 2;
        if (mouseX >= this.x + 10 && mouseX < this.x + 10 + bw && mouseY >= this.y + this.h - 20
                && mouseY < this.y + this.h - 4) {
            BatchEditResult result = this.panel.applyReverseMembership(this.key, this.desired);
            this.message = result.message;
            if (result.changed()) {
                // Keep the screen open so multiple reverse-lookups can be inspected.
                this.desired.clear();
                this.rebuild();
            }
            return;
        }
        if (mouseX >= this.x + 14 + bw && mouseX < this.x + 14 + 2 * bw && mouseY >= this.y + this.h - 20
                && mouseY < this.y + this.h - 4) {
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        if (mouseY >= this.y + 26 && mouseY < this.y + 46 && mouseX >= this.x + 8 && mouseX < this.x + this.w - 8) {
            this.search.mouseClicked(mouseX, mouseY, button);
            return;
        }
        this.search.setFocused(false);
        if (mouseY >= this.y + 64 && mouseY < this.y + 64 + this.visibleRows() * 16) {
            int index = this.scroll + (mouseY - this.y - 64) / 16;
            if (index >= 0 && index < this.rows.size()) {
                Row row = this.rows.get(index);
                if (row.hasChildren && mouseX >= this.x + 8 + row.depth * 8
                        && mouseX < this.x + 20 + row.depth * 8) {
                    if (!this.collapsed.add(row.category.getId())) this.collapsed.remove(row.category.getId());
                    this.rebuild();
                    return;
                }
                row.chosen = !row.chosen;
                this.desired.put(row.category.getId(), row.chosen);
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) {
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        if (this.search.isFocused()) {
            this.search.textboxKeyTyped(typedChar, keyCode);
            this.searchText = this.search.getText();
            this.scroll = 0;
            this.rebuild();
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta == 0) return;
        int max = Math.max(0, this.rows.size() - this.visibleRows());
        this.scroll = Math.max(0, Math.min(max, this.scroll + (delta > 0 ? -1 : 1)));
    }

    private static final class Row {
        final GenericCategory<?> category;
        final ReverseMembership.Status status;
        boolean chosen;
        final int depth;
        final boolean hasChildren;
        final String inheritedSource;
        Row(GenericCategory<?> category, ReverseMembership.Status status, boolean chosen, int depth,
                boolean hasChildren, String inheritedSource) {
            this.category = category;
            this.status = status;
            this.chosen = chosen;
            this.depth = depth;
            this.hasChildren = hasChildren;
            this.inheritedSource = inheritedSource;
        }
    }

    private final class CollectionGuard {
        List<GenericCategory<?>> categories() {
            if (GuiResourceLookupScreen.this.domain == CategoryDomain.ITEM) {
                return new ArrayList<GenericCategory<?>>(CategoryClientStorage.get().getCurrentGroup().getItem().getNormalCategories());
            }
            if (GuiResourceLookupScreen.this.domain == CategoryDomain.FLUID) {
                return new ArrayList<GenericCategory<?>>(CategoryClientStorage.get().getCurrentGroup().getFluid().getCategories());
            }
            return new ArrayList<GenericCategory<?>>(CategoryClientStorage.get().getCurrentGroup().getEssentia().getCategories());
        }

        @SuppressWarnings("unchecked")
        Map<String, ReverseMembership.Status> statuses() {
            if (GuiResourceLookupScreen.this.domain == CategoryDomain.ITEM && key instanceof dev.gtnh.aecategories.core.category.ItemKey) {
                return ReverseMembership.itemStatuses(CategoryClientStorage.get().getCurrentGroup().getItem(),
                        (dev.gtnh.aecategories.core.category.ItemKey) key);
            }
            if (GuiResourceLookupScreen.this.domain == CategoryDomain.FLUID && key instanceof dev.gtnh.aecategories.core.category.FluidKey) {
                return ReverseMembership.genericStatuses(CategoryClientStorage.get().getCurrentGroup().getFluid(),
                        (dev.gtnh.aecategories.core.category.FluidKey) key);
            }
            if (GuiResourceLookupScreen.this.domain == CategoryDomain.ESSENTIA && key instanceof dev.gtnh.aecategories.core.category.EssentiaKey) {
                return ReverseMembership.genericStatuses(CategoryClientStorage.get().getCurrentGroup().getEssentia(),
                        (dev.gtnh.aecategories.core.category.EssentiaKey) key);
            }
            return Collections.emptyMap();
        }
    }
}
