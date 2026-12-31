/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiScreen
 *  net.minecraft.client.gui.GuiTextField
 *  net.minecraft.item.ItemStack
 *  org.lwjgl.input.Mouse
 */
package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.client.AttributeIndex;
import dev.gtnh.aecategories.client.GuiCategoryTerminal;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.attribute.AttributeQuery;
import dev.gtnh.aecategories.core.category.ItemKey;
import dev.gtnh.aecategories.core.category.ItemView;
import dev.gtnh.aecategories.core.category.MembershipResult;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;

public final class GuiAttributeFilterScreen
extends GuiScreen {
    private final CategoryTerminalHost parent;
    private final GuiScreen returnScreen;
    private final String categoryId;
    private final String categoryName;
    private boolean batchSelect;
    private AttributeQuery.Record sample;
    private final List<ItemStack> sampleChoices;
    private boolean samplePickerOpen;
    private int samplePickerScroll;
    private GuiTextField sampleSearchField;
    private String sampleSearchText = "";
    private final List<ItemStack> sampleFiltered = new ArrayList<ItemStack>();
    private final List<Condition> conditions = new ArrayList<Condition>();
    private static final String[] KEYS = new String[]{"name", "registry", "mod", "meta", "nbt", "ore", "stack", "durability", "stackable", "damageable", "block", "food", "smelt", "fuel", "crush", "centrifuge", "electrolyze", "wash", "sift", "extract", "melt", "crushOut", "centrifugeOut", "electrolyzeOut", "washOut", "siftOut", "extractOut", "meltOut"};
    private static final String[] LABELS = new String[]{Text.tr("\u663e\u793a\u540d\u79f0"), Text.tr("\u6ce8\u518c\u540d"), Text.tr("\u6240\u5c5eMod"), "Metadata", Text.tr("\u5b8c\u6574NBT"), Text.tr("\u77ff\u8f9e"), Text.tr("\u6700\u5927\u5806\u53e0"), Text.tr("\u6700\u5927\u8010\u4e45"), Text.tr("\u53ef\u5806\u53e0"), Text.tr("\u53ef\u635f\u8017"), Text.tr("\u65b9\u5757\u7269\u54c1"), Text.tr("\u98df\u7269\u7269\u54c1"), Text.tr("\u7194\u7089\u53ef\u70e7\u5236"), Text.tr("\u7194\u7089\u71c3\u6599"), Text.tr("GT\u7c89\u788e\u767b\u8bb0\u8f93\u5165"), Text.tr("GT\u79bb\u5fc3\u767b\u8bb0\u8f93\u5165"), Text.tr("GT\u7535\u89e3\u767b\u8bb0\u8f93\u5165"), Text.tr("GT\u6d17\u77ff\u767b\u8bb0\u8f93\u5165"), Text.tr("GT\u7b5b\u5206\u767b\u8bb0\u8f93\u5165"), Text.tr("GT\u63d0\u53d6\u767b\u8bb0\u8f93\u5165"), Text.tr("GT\u6d41\u4f53\u63d0\u53d6\u8f93\u5165"), Text.tr("GT\u7c89\u788e\u767b\u8bb0\u8f93\u51fa"), Text.tr("GT\u79bb\u5fc3\u767b\u8bb0\u8f93\u51fa"), Text.tr("GT\u7535\u89e3\u767b\u8bb0\u8f93\u51fa"), Text.tr("GT\u6d17\u77ff\u767b\u8bb0\u8f93\u51fa"), Text.tr("GT\u7b5b\u5206\u767b\u8bb0\u8f93\u51fa"), Text.tr("GT\u63d0\u53d6\u767b\u8bb0\u8f93\u51fa"), Text.tr("GT\u6d41\u4f53\u63d0\u53d6\u8f93\u51fa")};
    private static final String[] OPS = new String[]{"=", "contains", ">", "<", ">=", "<="};
    private int x;
    private int y;
    private int w;
    private int h;
    private int scroll;
    private int active;
    private int previewScroll;
    private boolean all = true;
    private boolean inverse = false;
    private boolean preview = false;
    private final boolean[] groupAll = new boolean[]{true, true, true, true};
    private final boolean[] groupInverse = new boolean[4];
    private GuiTextField field;
    private String message = "";
    private AttributeQuery.Index previewIndex;
    private BitSet matched = new BitSet();
    private BitSet selected = new BitSet();
    private boolean showAll;
    private String lastSearch = null;
    private int[] visibleIds = new int[0];
    private int picker = -1;
    private int pickerScroll;
    private final String[] groupNames = new String[]{Text.tr("\u7ec4 1"), Text.tr("\u7ec4 2"), Text.tr("\u7ec4 3"), Text.tr("\u7ec4 4")};
    private GuiTextField pickerNameField;
    private final List<Candidate> candidates = new ArrayList<Candidate>();
    private boolean candidateOpen;
    private int candidateScroll;
    private GuiTextField candidateSearchField;
    private String candidateSearchText = "";
    private final List<Candidate> candidateFiltered = new ArrayList<Candidate>();
    private boolean charSelectOpen;
    private int charStart = -1;
    private int charEnd = -1;

    private static final class Candidate {
        final String label;
        final int key;
        final int op;
        final String value;
        final String customKey;
        boolean selected;
        Candidate(String label, int key, int op, String value) {
            this(label, key, op, value, null);
        }
        Candidate(String label, int key, int op, String value, String customKey) {
            this.label = label; this.key = key; this.op = op; this.value = value; this.customKey = customKey;
        }
    }

    public GuiAttributeFilterScreen(CategoryTerminalHost parent, String id, String name, ItemStack stack, List<ItemView> ignored) {
        this(parent, null, id, name, stack, ignored, null);
    }

    public GuiAttributeFilterScreen(CategoryTerminalHost parent, GuiScreen returnScreen,
            String id, String name, ItemStack stack, List<ItemView> ignored) {
        this(parent, returnScreen, id, name, stack, ignored, null);
    }

    public GuiAttributeFilterScreen(CategoryTerminalHost parent, GuiScreen returnScreen,
            String id, String name, ItemStack stack, List<ItemView> ignored,
            List<ItemStack> sampleChoices) {
        this.parent = parent;
        this.returnScreen = returnScreen;
        this.categoryId = id;
        this.categoryName = name;
        this.sampleChoices = sampleChoices == null ? new ArrayList<ItemStack>() : sampleChoices;
        AttributeQuery.Record r = null;
        if (stack != null) {
            try {
                r = AttributeIndex.read(stack);
            }
            catch (RuntimeException runtimeException) {
                // empty catch block
            }
        }
        this.sample = r;
        if (this.sample != null) this.buildCandidates();
    }

    public void setBatchSelect(boolean value) { this.batchSelect = value; }

    private void buildCandidates() {
        this.candidates.clear();
        if (this.sample == null) return;
        java.util.Map<String, String> values = this.sample.values;
        String name = values.get("name");
        addCandidate(Text.tr("\u663e\u793a\u540d\u79f0\u7b49\u4e8e\uff1a") + name, 0, 0, name);
        if (name != null) {
            String[] tokens = name.split("[\\s()\\[\\]{}:,_\\-]+");
            java.util.Set<String> seen = new java.util.LinkedHashSet<String>();
            for (String token : tokens) {
                String value = token.trim();
                if (value.isEmpty() || value.equalsIgnoreCase(name) || !seen.add(value.toLowerCase(Locale.ROOT))) continue;
                addCandidate(Text.tr("\u663e\u793a\u540d\u79f0\u5305\u542b\uff1a") + value, 0, 1, value);
                if (seen.size() >= 8) break;
            }
        }
        addCandidate(Text.tr("\u6ce8\u518c\u540d\u7b49\u4e8e\uff1a") + values.get("registry"), 1, 0, values.get("registry"));
        addCandidate(Text.tr("\u6240\u5c5e Mod \u7b49\u4e8e\uff1a") + values.get("mod"), 2, 0, values.get("mod"));
        addCandidate(Text.tr("Metadata \u7b49\u4e8e\uff1a") + values.get("meta"), 3, 0, values.get("meta"));
        addCandidate(Text.tr("\u6700\u5927\u5806\u53e0\u7b49\u4e8e\uff1a") + values.get("stack"), 6, 0, values.get("stack"));
        addCandidate(Text.tr("\u6700\u5927\u8010\u4e45\u7b49\u4e8e\uff1a") + values.get("durability"), 7, 0, values.get("durability"));
        String[] booleanLabels = new String[]{Text.tr("\u53ef\u5806\u53e0"), Text.tr("\u53ef\u635f\u8017"), Text.tr("\u65b9\u5757\u7269\u54c1"), Text.tr("\u98df\u7269\u7269\u54c1"), Text.tr("\u7194\u7089\u53ef\u70e7\u5236"), Text.tr("\u7194\u7089\u71c3\u6599")};
        String[] booleanKeys = new String[]{"stackable", "damageable", "block", "food", "smelt", "fuel"};
        for (int i = 0; i < booleanKeys.length; i++) {
            String value = values.get(booleanKeys[i]);
            if (value != null) addCandidate(booleanLabels[i] + Text.tr("\u7b49\u4e8e\uff1a") + value, 8 + i, 0, value);
        }
        boolean dynamic = false;
        for (java.util.Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            if (!Boolean.TRUE.toString().equals(entry.getValue())) continue;
            if (key.startsWith("recipeIn:")) {
                String id = key.substring("recipeIn:".length());
                addCandidate(Text.tr("\u53ef\u7528\u4f5c ") + GtRecipeIndex.INSTANCE.name(id) + Text.tr(" \u8f93\u5165"),
                        0, 0, "true", key);
                dynamic = true;
            } else if (key.startsWith("recipeOut:")) {
                String id = key.substring("recipeOut:".length());
                addCandidate(Text.tr("\u53ef\u4f5c\u4e3a ") + GtRecipeIndex.INSTANCE.name(id) + Text.tr(" \u8f93\u51fa"),
                        0, 0, "true", key);
                dynamic = true;
            }
        }
        // Fallback for an index built before GT recipe data became available.
        if (!dynamic) {
            for (int i = 14; i < KEYS.length; i++) {
                if (Boolean.TRUE.toString().equals(values.get(KEYS[i]))) {
                    addCandidate(LABELS[i] + Text.tr("\u7b49\u4e8e\uff1atrue"), i, 0, "true");
                }
            }
        }
        this.candidateSearchText = "";
        if (this.candidateSearchField != null) this.candidateSearchField.setText("");
        this.refreshCandidateFiltered();
    }

    private void addCandidate(String label, int key, int op, String value) {
        addCandidate(label, key, op, value, null);
    }

    private void addCandidate(String label, int key, int op, String value, String customKey) {
        if (value == null || value.trim().isEmpty()) return;
        this.candidates.add(new Candidate(label, key, op, value, customKey));
    }

    private void refreshCandidateFiltered() {
        this.candidateFiltered.clear();
        String query = this.candidateSearchText == null ? "" : this.candidateSearchText.trim().toLowerCase(Locale.ROOT);
        for (Candidate candidate : this.candidates) {
            if (query.isEmpty() || candidate.label.toLowerCase(Locale.ROOT).contains(query)) {
                this.candidateFiltered.add(candidate);
            }
        }
        this.candidateScroll = 0;
    }

    public void initGui() {
        this.w = Math.min(560, this.width - 16);
        this.h = Math.min(440, this.height - 16);
        this.x = (this.width - this.w) / 2;
        this.y = (this.height - this.h) / 2;
        this.field = new GuiTextField(this.fontRendererObj, this.x + 12, this.y + this.h - 58, this.w - 24, 18);
        this.field.setMaxStringLength(4096);
        this.field.setEnableBackgroundDrawing(true);
        this.loadField();
        this.candidateOpen = this.sample != null && !this.candidates.isEmpty();
    }

    private void loadField() {
        if (this.field != null) {
            this.field.setText(this.preview ? "" : (this.conditions.isEmpty() ? "" : this.conditions.get((int)this.active).value));
            this.field.setFocused(false);
            this.lastSearch = null;
        }
    }

    private void sync() {
        if (!this.preview && this.field != null && !this.conditions.isEmpty()) {
            this.conditions.get((int)this.active).value = this.field.getText();
        }
    }

    private int rows() {
        return Math.max(1, (this.h - 146) / 16);
    }

    private void text(String s, int xx, int yy, int ww, int hh) {
        Ae2NativeTheme.centerText(this.fontRendererObj, s, xx, yy, ww, hh, Ae2NativeTheme.TEXT);
    }

    private void button(String s, int xx, int yy, int ww, int hh) {
        Ae2NativeTheme.buttonFrame(xx, yy, ww, hh);
        this.text(s, xx, yy, ww, hh);
    }

    private boolean hit(int mx, int my, int xx, int yy, int ww, int hh) {
        return mx >= xx && mx < xx + ww && my >= yy && my < yy + hh;
    }

    private String label(Condition c) {
        if (c.customLabel != null) return c.customLabel;
        return c.customKey == null ? LABELS[c.key] : c.customKey;
    }

    public void drawScreen(int mx, int my, float pt) {
        this.drawDefaultBackground();
        Ae2NativeTheme.panel(this.x, this.y, this.w, this.h);
        Ae2NativeTheme.header(this.x + 4, this.y + 4, this.w - 8, 20);
        this.text((this.batchSelect ? Text.tr("\u5c5e\u6027\u6279\u91cf\u9009\u62e9") : Text.tr("\u5c5e\u6027\u7b5b\u9009\uff08\u4e00\u6b21\u6027\uff09"))
                + " \u00b7 " + this.categoryName, this.x + 4, this.y + 4, this.w - 8, 20);
        this.text(this.preview ? Text.tr("\u5339\u914d ") + this.matched.cardinality() + Text.tr(" / \u5df2\u9009 ") + this.selected.cardinality() : Text.tr("NEI \u5168\u7269\u54c1 \u00b7 ") + AttributeIndex.INSTANCE.progress(), this.x + 8, this.y + 25, this.w - 16, 14);
        this.button(Text.tr("\u9009\u6837\u672c"), this.x + this.w - 68, this.y + 4, 60, 18);
        int bw = (this.w - 28) / 4;
        if (this.preview) {
            this.refreshVisible();
            this.button(Text.tr("\u5168\u9009"), this.x + 8, this.y + 42, bw, 16);
            this.button(Text.tr("\u5168\u4e0d\u9009"), this.x + 12 + bw, this.y + 42, bw, 16);
            this.button(Text.tr("\u53cd\u9009"), this.x + 16 + 2 * bw, this.y + 42, bw, 16);
            this.button(this.showAll ? Text.tr("\u4ec5\u5339\u914d") : Text.tr("\u5168\u7269\u54c1"), this.x + 20 + 3 * bw, this.y + 42, bw, 16);
            List<AttributeQuery.Record> records = this.previewIndex.records();
            for (int i = 0; i < this.rows() && this.previewScroll + i < this.visibleIds.length; ++i) {
                int n = this.visibleIds[this.previewScroll + i];
                int yy = this.y + 62 + i * 16;
                if (this.selected.get(n)) {
                    Ae2NativeTheme.selectedRow(this.x + 8, yy, this.w - 16, 15);
                }
                this.text((this.selected.get(n) ? "[\u221a] " : "[ ] ") + records.get((int)n).view.getDisplayName() + " \u00b7 " + records.get((int)n).view.getRegistryName() + "@" + records.get((int)n).view.getMetadata(), this.x + 8, yy, this.w - 16, 15);
            }
            this.text(Text.tr("\u641c\u7d22\u7269\u54c1\uff08\u5168\u7269\u54c1\u53ef\u8865\u9009\uff09"), this.x + 8, this.y + this.h - 80, this.w - 16, 16);
            this.field.drawTextBox();
        } else {
            this.button(this.all ? Text.tr("\u603b\u7ec4 AND") : Text.tr("\u603b\u7ec4 OR"), this.x + 8, this.y + 42, bw, 16);
            this.button(this.inverse ? Text.tr("\u603b\u7ec4\u53cd\u76f8") : Text.tr("\u603b\u7ec4\u6b63\u5411"), this.x + 12 + bw, this.y + 42, bw, 16);
            this.button(Text.tr("\u65b0\u589e\u6761\u4ef6"), this.x + 16 + 2 * bw, this.y + 42, bw, 16);
            this.button(Text.tr("\u5220\u9664\u6761\u4ef6"), this.x + 20 + 3 * bw, this.y + 42, bw, 16);
            for (int i = this.scroll; i < Math.min(this.conditions.size(), this.scroll + this.rows()); ++i) {
                Condition c = this.conditions.get(i);
                int yy = this.y + 62 + (i - this.scroll) * 16;
                if (i == this.active) {
                    Ae2NativeTheme.selectedRow(this.x + 8, yy, this.w - 16, 15);
                }
                this.text(this.groupNames[c.group] + " \u00b7 " + (c.inverse ? "NOT " : "") + this.label(c)
                        + " \u00b7 " + OPS[c.op] + " \u00b7 " + c.value, this.x + 8, yy, this.w - 16, 15);
            }
            if (!this.conditions.isEmpty()) {
                Condition c = this.conditions.get(this.active);
                int yy = this.y + this.h - 80;
                int sw = (this.w - 26) / 6;
                this.button(Text.tr("\u5c5e\u6027 >"), this.x + 8, yy, sw, 16);
                this.button(OPS[c.op], this.x + 10 + sw, yy, sw, 16);
                this.button(c.inverse ? Text.tr("\u53cd\u76f8") : Text.tr("\u6b63\u5411"), this.x + 12 + 2 * sw, yy, sw, 16);
                this.button(this.groupNames[c.group], this.x + 14 + 3 * sw, yy, sw, 16);
                this.button(this.groupAll[c.group] ? Text.tr("\u7ec4AND") : Text.tr("\u7ec4OR"), this.x + 16 + 4 * sw, yy, sw, 16);
                this.button(this.groupInverse[c.group] ? Text.tr("\u7ec4\u53cd") : Text.tr("\u7ec4\u6b63"), this.x + 18 + 5 * sw, yy, sw, 16);
                this.field.drawTextBox();
            }
        }
        this.text(this.message, this.x + 8, this.y + this.h - 38, this.w - 16, 12);
        int half = (this.w - 20) / 2;
        this.button(this.preview ? (this.batchSelect ? Text.tr("\u52a0\u5165\u6279\u91cf\u9009\u62e9") : Text.tr("\u786e\u8ba4\u52a0\u5165"))
                : Text.tr("\u9884\u89c8\u5339\u914d"), this.x + 8, this.y + this.h - 23, half, 16);
        this.button(Text.tr("\u8fd4\u56de"), this.x + 12 + half, this.y + this.h - 23, half, 16);
        if (this.picker >= 0) this.drawPicker();
        if (this.candidateOpen) this.drawCandidatePicker();
        if (this.charSelectOpen) this.drawCharSelector();
        if (this.samplePickerOpen) this.drawSamplePicker();
    }

    private int pickerHeight() { return Math.min(300, this.h - 40); }
    private int pickerX() { return this.x + (this.w - 280) / 2; }
    private int pickerY() { return this.y + (this.h - this.pickerHeight()) / 2; }
    private int pickerVisible() { return Math.max(1, (this.pickerHeight() - 36) / 16); }

    private int sampleHeight() { return Math.min(320, this.h - 40); }
    private int sampleX() { return this.x + (this.w - 380) / 2; }
    private int sampleY() { return this.y + (this.h - this.sampleHeight()) / 2; }
    private int sampleVisible() { return Math.max(1, (this.sampleHeight() - 76) / 18); }

    private String sampleLabel(ItemStack stack) {
        try {
            return MinecraftItemAdapter.viewOf(stack).getDisplayName();
        } catch (Throwable error) {
            return stack.getDisplayName();
        }
    }

    private void refreshSampleFiltered() {
        this.sampleFiltered.clear();
        String query = this.sampleSearchText == null ? "" : this.sampleSearchText.trim().toLowerCase(Locale.ROOT);
        for (ItemStack stack : this.sampleChoices) {
            String label = this.sampleLabel(stack);
            String registry = "";
            try { registry = MinecraftItemAdapter.viewOf(stack).getRegistryName(); } catch (Throwable ignored) {}
            if (query.isEmpty() || label.toLowerCase(Locale.ROOT).contains(query)
                    || registry.toLowerCase(Locale.ROOT).contains(query)) this.sampleFiltered.add(stack);
        }
    }

    private void openSamplePicker() {
        if (this.sampleChoices.isEmpty()) {
            this.message = Text.tr("\u5f53\u524d\u7ec8\u7aef\u6ca1\u6709\u53ef\u7528\u7269\u54c1\u4f5c\u4e3a\u6837\u672c");
            return;
        }
        this.samplePickerOpen = true;
        this.samplePickerScroll = 0;
        this.sampleSearchText = "";
        int px = this.sampleX();
        int py = this.sampleY();
        this.sampleSearchField = new GuiTextField(this.fontRendererObj, px + 10, py + 28, 360, 16);
        this.sampleSearchField.setMaxStringLength(80);
        this.sampleSearchField.setFocused(true);
        this.refreshSampleFiltered();
    }

    private void drawSamplePicker() {
        int px = this.sampleX();
        int py = this.sampleY();
        int ph = this.sampleHeight();
        Ae2NativeTheme.panel(px, py, 380, ph);
        Ae2NativeTheme.header(px + 4, py + 4, 372, 22);
        this.fontRendererObj.drawString(Text.tr("\u9009\u62e9\u6837\u672c\u7269\u54c1"), px + 10, py + 9, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.inset(px + 8, py + 26, 364, 18);
        this.sampleSearchField.xPosition = px + 10;
        this.sampleSearchField.yPosition = py + 28;
        this.sampleSearchField.width = 360;
        this.sampleSearchField.drawTextBox();
        int top = py + 48;
        int visible = this.sampleVisible();
        int max = Math.max(0, this.sampleFiltered.size() - visible);
        if (this.samplePickerScroll < 0) this.samplePickerScroll = 0;
        else if (this.samplePickerScroll > max) this.samplePickerScroll = max;
        for (int i = 0; i < visible && this.samplePickerScroll + i < this.sampleFiltered.size(); i++) {
            ItemStack stack = this.sampleFiltered.get(this.samplePickerScroll + i);
            int yy = top + i * 18;
            Ae2NativeTheme.buttonFrame(px + 8, yy, 364, 16);
            this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(this.sampleLabel(stack), 340),
                    px + 12, yy + 3, Ae2NativeTheme.TEXT);
        }
        if (this.sampleFiltered.isEmpty()) {
            this.fontRendererObj.drawString(Text.tr("\u6ca1\u6709\u5339\u914d\u7684\u6837\u672c"), px + 12, top + 4, Ae2NativeTheme.TEXT);
        }
        if (this.sampleFiltered.size() > visible) {
            this.fontRendererObj.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), px + 308, py + ph - 28, Ae2NativeTheme.TEXT);
        }
        Ae2NativeTheme.buttonFrame(px + 290, py + ph - 26, 80, 18);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u5173\u95ed"), px + 290, py + ph - 26, 80, 18, Ae2NativeTheme.TEXT);
    }

    private void clickSamplePicker(int mx, int my) {
        int px = this.sampleX();
        int py = this.sampleY();
        int ph = this.sampleHeight();
        if (mx < px || mx >= px + 380 || my < py || my >= py + ph) return;
        if (my >= py + 26 && my < py + 46 && mx >= px + 8 && mx < px + 372) {
            this.sampleSearchField.mouseClicked(mx, my, 0);
            return;
        }
        this.sampleSearchField.setFocused(false);
        int top = py + 48;
        if (my >= top && my < top + this.sampleVisible() * 18) {
            int index = this.samplePickerScroll + (my - top) / 18;
            if (index >= 0 && index < this.sampleFiltered.size()) {
                try {
                    this.sample = AttributeIndex.read(this.sampleFiltered.get(index));
                    this.buildCandidates();
                    this.samplePickerOpen = false;
                    this.candidateOpen = this.sample != null && !this.candidates.isEmpty();
                    this.candidateScroll = 0;
                    this.message = "";
                } catch (RuntimeException error) {
                    this.message = Text.tr("\u6837\u672c\u8bfb\u53d6\u5931\u8d25");
                }
            }
            return;
        }
        if (my >= py + ph - 26 && mx >= px + 290 && mx < px + 370) this.samplePickerOpen = false;
    }
    private String[] pickerOptions() {
        if (this.picker == 0) return LABELS;
        if (this.picker == 1) return OPS;
        return this.groupNames;
    }
    private int pickerCurrent() {
        Condition c = this.conditions.get(this.active);
        return this.picker == 0 ? c.key : this.picker == 1 ? c.op : c.group;
    }

    private void drawPicker() {
        int px = this.pickerX();
        int py = this.pickerY();
        int ph = this.pickerHeight();
        Ae2NativeTheme.panel(px, py, 280, ph);
        Ae2NativeTheme.header(px + 4, py + 4, 272, 22);
        if (this.picker == 3) {
            this.fontRendererObj.drawString(Text.tr("\u91cd\u547d\u540d\u6761\u4ef6\u7ec4"), px + 10, py + 9, Ae2NativeTheme.TEXT);
            this.pickerNameField.updateCursorCounter();
            this.pickerNameField.drawTextBox();
            Ae2NativeTheme.buttonFrame(px + 12, py + ph - 30, 120, 20);
            Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u4fdd\u5b58\u540d\u79f0"), px + 12, py + ph - 30, 120, 20, Ae2NativeTheme.TEXT);
            Ae2NativeTheme.buttonFrame(px + 148, py + ph - 30, 120, 20);
            Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u8fd4\u56de"), px + 148, py + ph - 30, 120, 20, Ae2NativeTheme.TEXT);
            return;
        }
        String[] options = this.pickerOptions();
        String title = this.picker == 0 ? Text.tr("\u9009\u62e9\u5c5e\u6027") : this.picker == 1 ? Text.tr("\u9009\u62e9\u8fd0\u7b97\u7b26") : Text.tr("\u9009\u62e9\u7ec4");
        this.fontRendererObj.drawString(title, px + 10, py + 9, Ae2NativeTheme.TEXT);
        int top = py + 30;
        int max = Math.max(0, options.length - this.pickerVisible());
        if (this.pickerScroll < 0) this.pickerScroll = 0;
        else if (this.pickerScroll > max) this.pickerScroll = max;
        for (int i = 0; i < this.pickerVisible() && this.pickerScroll + i < options.length; i++) {
            int index = this.pickerScroll + i;
            int yy = top + i * 16;
            if (index == this.pickerCurrent()) Ae2NativeTheme.selectedRow(px + 8, yy, 264, 15);
            else Ae2NativeTheme.buttonFrame(px + 8, yy, 264, 15);
            this.fontRendererObj.drawString(options[index], px + 12, yy + 3, Ae2NativeTheme.TEXT);
        }
        if (this.picker == 2) {
            Ae2NativeTheme.buttonFrame(px + 12, py + ph - 28, 120, 18);
            Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u91cd\u547d\u540d\u5f53\u524d\u7ec4"),
                    px + 12, py + ph - 28, 120, 18, Ae2NativeTheme.TEXT);
        }
        if (options.length > this.pickerVisible()) {
            this.fontRendererObj.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), px + 208, py + ph - 14, Ae2NativeTheme.TEXT);
        }
    }

    private void openGroupRenamePicker() {
        Condition c = this.conditions.get(this.active);
        this.picker = 3;
        int px = this.pickerX();
        int py = this.pickerY();
        this.pickerNameField = new GuiTextField(this.fontRendererObj, px + 12, py + 42, 256, 18);
        this.pickerNameField.setMaxStringLength(40);
        this.pickerNameField.setText(this.groupNames[c.group]);
        this.pickerNameField.setFocused(true);
        this.pickerScroll = 0;
    }

    private void saveGroupRename() {
        Condition c = this.conditions.get(this.active);
        String name = this.pickerNameField == null ? "" : this.pickerNameField.getText().trim();
        if (name.isEmpty()) {
            this.message = Text.tr("\u7ec4\u540d\u4e0d\u80fd\u4e3a\u7a7a");
            return;
        }
        this.groupNames[c.group] = name;
        this.picker = 2;
    }

    private int candidateHeight() { return Math.min(360, this.h - 40); }
    private int candidateX() { return this.x + (this.w - 380) / 2; }
    private int candidateY() { return this.y + (this.h - this.candidateHeight()) / 2; }
    private int candidateVisible() { return Math.max(1, (this.candidateHeight() - 98) / 18); }

    private void drawCandidatePicker() {
        int px = this.candidateX();
        int py = this.candidateY();
        int ph = this.candidateHeight();
        Ae2NativeTheme.panel(px, py, 380, ph);
        Ae2NativeTheme.header(px + 4, py + 4, 372, 22);
        this.fontRendererObj.drawString(Text.tr("\u4ece\u6837\u672c\u7269\u54c1\u751f\u6210\u6761\u4ef6"), px + 10, py + 9, Ae2NativeTheme.TEXT);
        if (this.candidateSearchField == null) {
            this.candidateSearchField = new GuiTextField(this.fontRendererObj, px + 10, py + 28, 360, 16);
            this.candidateSearchField.setMaxStringLength(80);
            this.candidateSearchField.setText(this.candidateSearchText == null ? "" : this.candidateSearchText);
            this.refreshCandidateFiltered();
        }
        this.candidateSearchField.xPosition = px + 10;
        this.candidateSearchField.yPosition = py + 28;
        this.candidateSearchField.width = 360;
        Ae2NativeTheme.inset(px + 8, py + 26, 364, 18);
        this.candidateSearchField.drawTextBox();
        int top = py + 48;
        int visible = this.candidateVisible();
        int max = Math.max(0, this.candidateFiltered.size() - visible);
        if (this.candidateScroll < 0) this.candidateScroll = 0;
        else if (this.candidateScroll > max) this.candidateScroll = max;
        for (int i = 0; i < visible && this.candidateScroll + i < this.candidateFiltered.size(); i++) {
            Candidate c = this.candidateFiltered.get(this.candidateScroll + i);
            int yy = top + i * 18;
            if (c.selected) Ae2NativeTheme.selectedRow(px + 8, yy, 364, 16);
            else Ae2NativeTheme.buttonFrame(px + 8, yy, 364, 16);
            this.fontRendererObj.drawString((c.selected ? "[\u221a] " : "[ ] ")
                    + this.fontRendererObj.trimStringToWidth(c.label, 338), px + 12, yy + 3, Ae2NativeTheme.TEXT);
        }
        if (this.candidateFiltered.isEmpty()) {
            this.fontRendererObj.drawString(Text.tr("\u6ca1\u6709\u5339\u914d\u7684\u5c5e\u6027"), px + 12, top + 4, Ae2NativeTheme.TEXT);
        }
        int buttonY = py + ph - 28;
        Ae2NativeTheme.buttonFrame(px + 10, buttonY, 150, 20);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u52a0\u5165\u9009\u4e2d\u6761\u4ef6"), px + 10, buttonY, 150, 20, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(px + 170, buttonY, 110, 20);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u6309\u540d\u79f0\u9009\u5b57"), px + 170, buttonY, 110, 20, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(px + 290, buttonY, 80, 20);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u53d6\u6d88"), px + 290, buttonY, 80, 20, Ae2NativeTheme.TEXT);
        if (this.candidateFiltered.size() > visible) {
            this.fontRendererObj.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), px + 310, py + ph - 46, Ae2NativeTheme.TEXT);
        }
    }

    private void clickCandidatePicker(int mx, int my) {
        int px = this.candidateX();
        int py = this.candidateY();
        int ph = this.candidateHeight();
        if (mx < px || mx >= px + 380 || my < py || my >= py + ph) return;
        if (my >= py + 26 && my < py + 46 && mx >= px + 8 && mx < px + 372) {
            if (this.candidateSearchField != null) this.candidateSearchField.mouseClicked(mx, my, 0);
            return;
        }
        if (this.candidateSearchField != null) this.candidateSearchField.setFocused(false);
        int top = py + 48;
        int visible = this.candidateVisible();
        if (my >= top && my < top + visible * 18) {
            int index = this.candidateScroll + (my - top) / 18;
            if (index >= 0 && index < this.candidateFiltered.size()) {
                this.candidateFiltered.get(index).selected = !this.candidateFiltered.get(index).selected;
            }
            return;
        }
        int buttonY = py + ph - 28;
        if (my >= buttonY && my < buttonY + 20) {
            if (mx >= px + 10 && mx < px + 160) this.addSelectedCandidates();
            else if (mx >= px + 170 && mx < px + 280) {
                this.candidateOpen = false;
                this.charSelectOpen = true;
                this.charStart = this.charEnd = -1;
            } else if (mx >= px + 290 && mx < px + 370) this.candidateOpen = false;
        }
    }

    private void addSelectedCandidates() {
        int added = 0;
        for (Candidate candidate : this.candidates) {
            if (!candidate.selected) continue;
            Condition condition = new Condition();
            condition.key = candidate.key;
            condition.op = candidate.op;
            condition.value = candidate.value;
            condition.customKey = candidate.customKey;
            condition.customLabel = candidate.customKey == null ? null : candidate.label;
            condition.group = 0;
            this.conditions.add(condition);
            added++;
        }
        if (added == 0) {
            this.message = Text.tr("\u8bf7\u81f3\u5c11\u9009\u62e9\u4e00\u4e2a\u6761\u4ef6");
            return;
        }
        this.candidateOpen = false;
        this.active = this.conditions.size() - 1;
        this.scroll = Math.max(0, this.active - this.rows() + 1);
        this.loadField();
        this.message = Text.tr("\u5df2\u4ece\u6837\u672c\u6dfb\u52a0 ") + added + Text.tr(" \u4e2a\u6761\u4ef6");
    }

    private String sampleName() {
        return this.sample == null || this.sample.view == null || this.sample.view.getDisplayName() == null
                ? "" : this.sample.view.getDisplayName();
    }

    private int charPanelHeight() { return Math.min(300, this.h - 40); }
    private int charColumns() { return 28; }
    private int charCellX(int index) { return this.candidateX() + 12 + (index % this.charColumns()) * 12; }
    private int charCellY(int index) { return this.candidateY() + 50 + (index / this.charColumns()) * 18; }
    private boolean charSelected(int index) {
        return this.charStart >= 0 && index >= Math.min(this.charStart, this.charEnd)
                && index <= Math.max(this.charStart, this.charEnd);
    }

    private void drawCharSelector() {
        int px = this.candidateX();
        int py = this.candidateY();
        int ph = this.charPanelHeight();
        Ae2NativeTheme.panel(px, py, 380, ph);
        Ae2NativeTheme.header(px + 4, py + 4, 372, 22);
        this.fontRendererObj.drawString(Text.tr("\u6309\u540d\u79f0\u9009\u5b57"), px + 10, py + 9, Ae2NativeTheme.TEXT);
        String name = this.sampleName();
        int columns = this.charColumns();
        for (int i = 0; i < name.length(); i++) {
            int x = this.charCellX(i);
            int y = this.charCellY(i);
            if (y + 16 > py + ph - 52) break;
            if (this.charSelected(i)) Ae2NativeTheme.selectedRow(x - 1, y, 12, 16);
            else Ae2NativeTheme.buttonFrame(x - 1, y, 12, 16);
            char ch = name.charAt(i);
            String shown = ch == ' ' ? "\u00b7" : String.valueOf(ch);
            this.fontRendererObj.drawString(shown, x + 2, y + 4, Ae2NativeTheme.TEXT);
        }
        String selected = this.charStart < 0 ? "" : name.substring(
                Math.min(this.charStart, this.charEnd), Math.max(this.charStart, this.charEnd) + 1);
        this.fontRendererObj.drawString(Text.tr("\u5df2\u9009\uff1a") + selected, px + 10, py + ph - 48, Ae2NativeTheme.TEXT);
        int buttonY = py + ph - 28;
        Ae2NativeTheme.buttonFrame(px + 10, buttonY, 170, 20);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u52a0\u5165\u540d\u79f0\u6761\u4ef6"), px + 10, buttonY, 170, 20, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(px + 200, buttonY, 170, 20);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u8fd4\u56de\u6837\u672c"), px + 200, buttonY, 170, 20, Ae2NativeTheme.TEXT);
    }

    private void clickCharSelector(int mx, int my) {
        int px = this.candidateX();
        int py = this.candidateY();
        int ph = this.charPanelHeight();
        if (mx < px || mx >= px + 380 || my < py || my >= py + ph) return;
        String name = this.sampleName();
        for (int i = 0; i < name.length(); i++) {
            int x = this.charCellX(i);
            int y = this.charCellY(i);
            if (y + 16 > py + ph - 52) break;
            if (mx >= x - 1 && mx < x + 11 && my >= y && my < y + 16) {
                if (this.charStart < 0) {
                    this.charStart = this.charEnd = i;
                } else if (this.charStart == this.charEnd) {
                    this.charEnd = i;
                } else {
                    this.charStart = this.charEnd = i;
                }
                return;
            }
        }
        int buttonY = py + ph - 28;
        if (my >= buttonY && my < buttonY + 20) {
            if (mx >= px + 10 && mx < px + 180) this.addCharCondition();
            else if (mx >= px + 200 && mx < px + 370) {
                this.charSelectOpen = false;
                this.candidateOpen = true;
            }
        }
    }

    private void addCharCondition() {
        String name = this.sampleName();
        if (this.charStart < 0 || this.charStart >= name.length() || this.charEnd < 0
                || this.charEnd >= name.length()) {
            this.message = Text.tr("\u8bf7\u5148\u9009\u62e9\u6587\u5b57");
            return;
        }
        String value = name.substring(Math.min(this.charStart, this.charEnd),
                Math.max(this.charStart, this.charEnd) + 1);
        Condition condition = new Condition();
        condition.key = 0;
        condition.op = 1;
        condition.value = value;
        condition.group = 0;
        this.conditions.add(condition);
        this.charSelectOpen = false;
        this.candidateOpen = false;
        this.active = this.conditions.size() - 1;
        this.scroll = Math.max(0, this.active - this.rows() + 1);
        this.loadField();
        this.message = Text.tr("\u5df2\u6dfb\u52a0\u540d\u79f0\u5305\u542b\u6761\u4ef6");
    }

    private void clickPicker(int mx, int my) {
        int px = this.pickerX();
        int py = this.pickerY();
        int ph = this.pickerHeight();
        if (mx < px || mx >= px + 280 || my < py || my >= py + ph) {
            this.picker = -1;
            return;
        }
        if (this.picker == 3) {
            if (this.hit(mx, my, px + 12, py + 42, 256, 18)) {
                this.pickerNameField.mouseClicked(mx, my, 0);
            } else if (this.hit(mx, my, px + 12, py + ph - 30, 120, 20)) {
                this.saveGroupRename();
            } else if (this.hit(mx, my, px + 148, py + ph - 30, 120, 20)) {
                this.picker = 2;
            }
            return;
        }
        if (this.picker == 2 && this.hit(mx, my, px + 12, py + ph - 28, 120, 18)) {
            this.openGroupRenamePicker();
            return;
        }
        int index = this.pickerScroll + (my - py - 30) / 16;
        String[] options = this.pickerOptions();
        if (my >= py + 30 && my < py + 30 + this.pickerVisible() * 16
                && index >= 0 && index < options.length) {
            Condition c = this.conditions.get(this.active);
            if (this.picker == 0) {
                c.key = index;
                c.customKey = null;
                c.customLabel = null;
                this.setDefault(c);
            } else if (this.picker == 1) {
                c.op = index;
            } else {
                c.group = index;
            }
        }
        this.picker = -1;
    }

    private void add() {
        this.sync();
        Condition c = new Condition();
        this.conditions.add(c);
        this.active = this.conditions.size() - 1;
        this.scroll = Math.max(0, this.active - this.rows() + 1);
        this.loadField();
    }

    private void setDefault(Condition c) {
        c.customKey = null;
        c.customLabel = null;
        String k = KEYS[c.key];
        c.op = 0;
        String string = c.value = this.sample == null ? "" : this.sample.values.getOrDefault(k, "");
        if (c.key == 0) {
            c.op = 1;
        }
        if (c.key >= 8) {
            c.value = "true";
        }
        if (k.equals("ore") && this.sample != null && !this.sample.view.getOreDictionary().isEmpty()) {
            c.value = this.sample.view.getOreDictionary().iterator().next();
        }
        this.loadField();
    }

    protected void mouseClicked(int mx, int my, int b) {
        if (b != 0) {
            return;
        }
        if (this.samplePickerOpen) {
            this.clickSamplePicker(mx, my);
            return;
        }
        if (this.charSelectOpen) {
            this.clickCharSelector(mx, my);
            return;
        }
        if (this.candidateOpen) {
            this.clickCandidatePicker(mx, my);
            return;
        }
        this.sync();
        if (this.picker >= 0) {
            this.clickPicker(mx, my);
            return;
        }
        if (this.hit(mx, my, this.x + this.w - 68, this.y + 4, 60, 18)) {
            this.openSamplePicker();
            return;
        }
        int bw = (this.w - 28) / 4;
        if (this.hit(mx, my, this.x + 8, this.y + this.h - 23, (this.w - 20) / 2, 16)) {
            if (this.preview) {
                this.apply();
            } else {
                this.buildPreview();
            }
            return;
        }
        if (this.hit(mx, my, this.x + 12 + (this.w - 20) / 2, this.y + this.h - 23, (this.w - 20) / 2, 16)) {
            if (this.preview) {
                this.preview = false;
                this.loadField();
            } else {
                this.back();
            }
            return;
        }
        for (int i = 0; i < 4; ++i) {
            if (!this.hit(mx, my, this.x + 8 + i * (bw + 4), this.y + 42, bw, 16)) continue;
            if (this.preview) {
                this.refreshVisible();
                if (i < 3) {
                    for (int n : this.visibleIds) {
                        if (i == 0) {
                            this.selected.set(n);
                        }
                        if (i == 1) {
                            this.selected.clear(n);
                        }
                        if (i != 2) continue;
                        this.selected.flip(n);
                    }
                }
                if (i == 3) {
                    this.showAll = !this.showAll;
                    this.lastSearch = null;
                    this.previewScroll = 0;
                    this.refreshVisible();
                }
            } else {
                if (i == 0) {
                    boolean bl = this.all = !this.all;
                }
                if (i == 1) {
                    boolean bl = this.inverse = !this.inverse;
                }
                if (i == 2) {
                    this.add();
                }
                if (i == 3 && !this.conditions.isEmpty()) {
                    this.conditions.remove(this.active);
                    this.active = Math.max(0, Math.min(this.active, this.conditions.size() - 1));
                    this.scroll = Math.max(0, Math.min(this.scroll, this.conditions.size() - this.rows()));
                    this.loadField();
                }
            }
            return;
        }
        if (this.hit(mx, my, this.x + 8, this.y + 62, this.w - 16, this.rows() * 16)) {
            int row = (my - this.y - 62) / 16;
            if (this.preview) {
                this.refreshVisible();
                int n = this.previewScroll + row;
                if (n < this.visibleIds.length) {
                    this.selected.flip(this.visibleIds[n]);
                }
            } else if (this.scroll + row < this.conditions.size()) {
                this.active = this.scroll + row;
                this.loadField();
            }
            return;
        }
        if (this.preview) {
            this.field.mouseClicked(mx, my, b);
            return;
        }
        if (!this.preview && !this.conditions.isEmpty()) {
            Condition c = this.conditions.get(this.active);
            int sw = (this.w - 26) / 6;
            for (int i = 0; i < 6; ++i) {
                if (!this.hit(mx, my, this.x + 8 + i * (sw + 2), this.y + this.h - 80, sw, 16)) continue;
                if (i == 0) {
                    this.picker = 0;
                    this.pickerScroll = 0;
                }
                if (i == 1) {
                    this.picker = 1;
                    this.pickerScroll = 0;
                }
                if (i == 2) {
                    boolean bl = c.inverse = !c.inverse;
                }
                if (i == 3) {
                    this.picker = 2;
                    this.pickerScroll = 0;
                }
                if (i == 4) {
                    boolean bl = this.groupAll[c.group] = !this.groupAll[c.group];
                }
                if (i == 5) {
                    this.groupInverse[c.group] = !this.groupInverse[c.group];
                }
                return;
            }
            this.field.mouseClicked(mx, my, b);
        }
    }

    protected void keyTyped(char c, int key) {
        if (this.samplePickerOpen) {
            if (key == 1) {
                this.samplePickerOpen = false;
            } else if (this.sampleSearchField != null && this.sampleSearchField.isFocused()) {
                this.sampleSearchField.textboxKeyTyped(c, key);
                this.sampleSearchText = this.sampleSearchField.getText();
                this.samplePickerScroll = 0;
                this.refreshSampleFiltered();
            }
            return;
        }
        if (this.charSelectOpen) {
            if (key == 1) {
                this.charSelectOpen = false;
                this.candidateOpen = true;
            } else if (key == 28) {
                this.addCharCondition();
            }
            return;
        }
        if (this.candidateOpen) {
            if (this.candidateSearchField != null && this.candidateSearchField.isFocused()) {
                if (key == 1) {
                    this.candidateOpen = false;
                } else if (key == 28) {
                    this.addSelectedCandidates();
                } else {
                    this.candidateSearchField.textboxKeyTyped(c, key);
                    this.candidateSearchText = this.candidateSearchField.getText();
                    this.refreshCandidateFiltered();
                }
                return;
            }
            if (key == 1) this.candidateOpen = false;
            else if (key == 28) this.addSelectedCandidates();
            return;
        }
        if (this.picker == 3) {
            if (key == 1) this.picker = 2;
            else if (key == 28) this.saveGroupRename();
            else if (this.pickerNameField != null) this.pickerNameField.textboxKeyTyped(c, key);
            return;
        }
        if (this.picker >= 0) {
            if (key == 1) this.picker = -1;
            return;
        }
        if (key == 1) {
            if (this.preview) {
                this.preview = false;
                this.loadField();
            } else {
                this.back();
            }
            return;
        }
        if (this.field != null && (this.preview || !this.conditions.isEmpty())) {
            this.field.textboxKeyTyped(c, key);
            this.sync();
        }
    }

    public void updateScreen() {
        if (this.field != null) {
            this.field.updateCursorCounter();
        }
        if (this.pickerNameField != null) {
            this.pickerNameField.updateCursorCounter();
        }
    }

    public void handleMouseInput() {
        int step;
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d == 0) {
            return;
        }
        int n = step = d > 0 ? -1 : 1;
        if (this.samplePickerOpen) {
            int max = Math.max(0, this.sampleFiltered.size() - this.sampleVisible());
            this.samplePickerScroll = Math.max(0, Math.min(max, this.samplePickerScroll + step));
            return;
        }
        if (this.charSelectOpen) return;
        if (this.candidateOpen) {
            int max = Math.max(0, this.candidateFiltered.size() - this.candidateVisible());
            this.candidateScroll = Math.max(0, Math.min(max, this.candidateScroll + step));
            return;
        }
        if (this.picker >= 0) {
            if (this.picker == 3) return;
            int max = Math.max(0, this.pickerOptions().length - this.pickerVisible());
            this.pickerScroll = Math.max(0, Math.min(max, this.pickerScroll + step));
            return;
        }
        if (this.preview) {
            this.previewScroll = Math.max(0, Math.min(Math.max(0, this.visibleIds.length - this.rows()), this.previewScroll + step));
        } else {
            this.scroll = Math.max(0, Math.min(Math.max(0, this.conditions.size() - this.rows()), this.scroll + step));
        }
    }

    private void buildPreview() {
        this.sync();
        AttributeQuery.Index index = AttributeIndex.INSTANCE.get();
        if (index == null) {
            this.message = Text.tr("\u7d22\u5f15\u5c1a\u672a\u5b8c\u6210");
            return;
        }
        if (this.conditions.isEmpty()) {
            this.message = Text.tr("\u81f3\u5c11\u6dfb\u52a0\u4e00\u4e2a\u6761\u4ef6");
            return;
        }
        ArrayList<BitSet[]> groups = new ArrayList<BitSet[]>();
        for (int g = 0; g < 4; ++g) {
            ArrayList<BitSet[]> ms = new ArrayList<BitSet[]>();
            for (Condition c : this.conditions) {
                BitSet[] bitSetArray;
                if (c.group != g) continue;
                if (c.value.isEmpty() && c.key != 4) {
                    this.message = Text.tr("\u6761\u4ef6\u503c\u4e0d\u80fd\u4e3a\u7a7a");
                    return;
                }
                boolean custom = c.customKey != null;
                String k = custom ? c.customKey : KEYS[c.key];
                String val = c.value;
                if (!custom && c.key >= 8 && (c.op != 0 || !val.equals("true") && !val.equals("false"))) {
                    this.message = Text.tr("\u5e03\u5c14\u5c5e\u6027\u4ec5\u63a5\u53d7 = true/false");
                    return;
                }
                if (!custom && (c.key == 3 || c.key == 6 || c.key == 7)) {
                    try {
                        Long.parseLong(val);
                    }
                    catch (NumberFormatException e) {
                        this.message = Text.tr("\u6570\u503c\u6761\u4ef6\u9700\u8981\u6574\u6570");
                        return;
                    }
                    if (c.op == 1) {
                        this.message = Text.tr("\u6570\u503c\u6761\u4ef6\u4e0d\u652f\u6301\u5305\u542b");
                        return;
                    }
                } else if (!custom && c.key < 8 && c.op > 1) {
                    this.message = Text.tr("\u6587\u672c\u6761\u4ef6\u4ec5\u652f\u6301\u7b49\u4e8e\u6216\u5305\u542b");
                    return;
                }
                if (!custom && c.key == 5 && c.op != 0) {
                    this.message = Text.tr("\u77ff\u8f9e\u8bf7\u4f7f\u7528\u7cbe\u786e\u7b49\u4e8e");
                    return;
                }
                if (!custom && k.equals("nbt") && val.startsWith("tag.") && val.contains("=")) {
                    int p = val.indexOf(61);
                    k = "nbt:" + val.substring(0, p);
                    val = val.substring(p + 1);
                }
                BitSet[] m = index.masks(k, OPS[c.op], val);
                if (c.inverse) {
                    BitSet[] bitSetArray2 = new BitSet[2];
                    bitSetArray2[0] = m[1];
                    bitSetArray = bitSetArray2;
                    bitSetArray2[1] = m[0];
                } else {
                    bitSetArray = m;
                }
                ms.add(bitSetArray);
            }
            if (ms.isEmpty()) continue;
            groups.add(index.combine(ms, this.groupAll[g], this.groupInverse[g]));
        }
        this.matched = index.combine(groups, this.all, this.inverse)[0];
        this.selected = (BitSet)this.matched.clone();
        this.previewIndex = index;
        this.previewScroll = 0;
        this.preview = true;
        this.showAll = false;
        this.loadField();
        this.message = Text.tr("\u4ec5\u660e\u786e\u5339\u914d\u7684\u7269\u54c1\u8fdb\u5165\u9884\u89c8");
    }

    private void refreshVisible() {
        String q = this.field.getText().trim().toLowerCase(Locale.ROOT);
        if (q.equals(this.lastSearch)) {
            return;
        }
        this.lastSearch = q;
        List<AttributeQuery.Record> records = this.previewIndex.records();
        int[] ids = new int[this.showAll ? records.size() : this.matched.cardinality()];
        int count = 0;
        for (int i = 0; i < records.size(); ++i) {
            if (!this.showAll && !this.matched.get(i)) continue;
            ItemView v = records.get((int)i).view;
            if (!q.isEmpty() && !v.getDisplayName().toLowerCase(Locale.ROOT).contains(q) && !v.getRegistryName().contains(q)) continue;
            ids[count++] = i;
        }
        this.visibleIds = Arrays.copyOf(ids, count);
        this.previewScroll = 0;
    }

    private void apply() {
        if (AttributeIndex.INSTANCE.get() != this.previewIndex) {
            this.preview = false;
            this.message = Text.tr("\u7d22\u5f15\u5df2\u66f4\u65b0\uff0c\u8bf7\u91cd\u65b0\u9884\u89c8");
            this.loadField();
            return;
        }
        if (this.selected.isEmpty()) {
            this.message = Text.tr("\u6ca1\u6709\u9009\u4e2d\u7269\u54c1");
            return;
        }
        ArrayList<ItemKey> keys = new ArrayList<ItemKey>();
        java.util.Map<ItemKey, String> names = new java.util.LinkedHashMap<ItemKey, String>();
        int n = this.selected.nextSetBit(0);
        while (n >= 0) {
            ItemView selectedView = this.previewIndex.records().get((int)n).view;
            keys.add(selectedView.getKey());
            names.put(selectedView.getKey(), selectedView.getDisplayName());
            n = this.selected.nextSetBit(n + 1);
        }
        if (this.batchSelect) {
            int added = this.parent.addAttributeBatchSelection(this.categoryId, keys, names);
            if (added <= 0) {
                this.message = Text.tr("没有匹配当前分类的成员，或这些成员已在批量选择中");
                return;
            }
            this.back();
            return;
        }
        dev.gtnh.aecategories.core.category.BatchEditResult result = this.parent.applyAttributeSnapshotResult(this.categoryId, keys, names);
        if (result == null) {
            this.message = Text.tr("\u6ca1\u6709\u65b0\u589e\u7269\u54c1\u6216\u4fdd\u5b58\u5931\u8d25\uff0c\u8bf7\u68c0\u67e5\u5206\u7c7b");
            return;
        }
        this.message = result.message;
        if (result.changed() && result.skipped == 0 && result.failed == 0) {
            this.back();
        } else if (result.changed()) {
            this.message = result.message + Text.tr("\uff08\u7ed3\u679c\u4fdd\u7559\u5728\u6b64\u9875\uff0c\u53ef\u67e5\u770b\u540e\u8fd4\u56de\uff09");
        }
    }

    private void back() {
        this.mc.displayGuiScreen(this.returnScreen == null ? this.parent.getHostScreen() : this.returnScreen);
    }

    private static final class Condition {
        int key;
        int op;
        int group;
        boolean inverse;
        String value = "";
        String customKey;
        String customLabel;

        private Condition() {
        }
    }
}

