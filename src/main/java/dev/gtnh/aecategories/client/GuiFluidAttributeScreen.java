package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.BatchEditResult;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.FluidKey;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Sample-driven fluid attribute editor. A fluid sample supplies the attribute
 * candidates; conditions only select matching fluids and never define category
 * membership by themselves.
 */
public final class GuiFluidAttributeScreen extends GuiScreen {

    private final CategoryTerminalHost parent;
    private final GuiScreen returnScreen;
    private final String categoryId;
    private final String categoryName;
    private final List<FluidAttributeIndex.Entry> entries;
    private final List<FluidAttributeIndex.Entry> sampleFiltered = new ArrayList<FluidAttributeIndex.Entry>();
    private final List<Candidate> candidates = new ArrayList<Candidate>();
    private final List<Condition> conditions = new ArrayList<Condition>();
    private final List<FluidAttributeIndex.Entry> matches = new ArrayList<FluidAttributeIndex.Entry>();
    private final Set<FluidKey> selected = new LinkedHashSet<FluidKey>();

    private FluidAttributeIndex.Entry sample;
    private int x;
    private int y;
    private int w;
    private int h;
    private int scroll;
    private int sampleScroll;
    private int candidateScroll;
    private boolean samplePickerOpen;
    private boolean candidatePickerOpen;
    private GuiTextField sampleSearchField;
    private String sampleSearchText = "";
    private GuiTextField candidateSearchField;
    private String candidateSearchText = "";
    private final List<Candidate> candidateFiltered = new ArrayList<Candidate>();
    private String message = "";
    private boolean batchSelect;

    public GuiFluidAttributeScreen(CategoryTerminalHost parent, GuiScreen returnScreen,
            String categoryId, String categoryName) {
        this.parent = parent;
        this.returnScreen = returnScreen;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.entries = FluidAttributeIndex.INSTANCE.entries();
    }

    public void setBatchSelect(boolean value) {
        this.batchSelect = value;
    }

    @Override
    public void initGui() {
        this.w = Math.min(560, this.width - 16);
        this.h = Math.min(440, this.height - 16);
        this.x = (this.width - this.w) / 2;
        this.y = (this.height - this.h) / 2;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        Ae2NativeTheme.panel(this.x, this.y, this.w, this.h);
        Ae2NativeTheme.header(this.x + 4, this.y + 4, this.w - 8, 20);
        this.fontRendererObj.drawString((this.batchSelect ? Text.tr("\u6d41\u4f53\u5c5e\u6027\u6279\u91cf\u9009\u62e9: ")
                : Text.tr("\u6d41\u4f53\u5c5e\u6027\u6dfb\u52a0: ")) + this.categoryName,
                this.x + 10, this.y + 10, Ae2NativeTheme.TEXT);

        String sampleText = this.sample == null ? Text.tr("\u6837\u672c: \u672a\u9009\u62e9")
                : Text.tr("\u6837\u672c: ") + this.sample.name + " [" + this.sample.registryName + "]";
        this.fontRendererObj.drawString(this.clip(sampleText, this.w - 230),
                this.x + 10, this.y + 33, Ae2NativeTheme.TEXT);
        this.button(Text.tr("\u9009\u62e9\u6837\u672c"), this.x + this.w - 100, this.y + 28, 90, 18);
        this.button(Text.tr("\u63d0\u53d6\u5c5e\u6027"), this.x + this.w - 200, this.y + 28, 90, 18);

        String conditionsText = this.conditions.isEmpty() ? Text.tr("\u6761\u4ef6: \u5c1a\u672a\u63d0\u53d6")
                : Text.tr("\u6761\u4ef6: ") + this.conditionSummary();
        this.fontRendererObj.drawString(this.clip(conditionsText, this.w - 120),
                this.x + 10, this.y + 58, Ae2NativeTheme.TEXT);
        if (!this.conditions.isEmpty()) {
            this.button(Text.tr("\u6e05\u7a7a\u6761\u4ef6"), this.x + this.w - 100, this.y + 53, 90, 18);
        }

        this.drawMatches(mouseX, mouseY);
        if (!this.message.isEmpty()) {
            this.fontRendererObj.drawString(this.clip(this.message, this.w - 20),
                    this.x + 10, this.y + this.h - 45, Ae2NativeTheme.TEXT);
        }
        int by = this.y + this.h - 30;
        this.button(Text.tr("\u5168\u9009"), this.x + 10, by, 80, 18);
        this.button(Text.tr("\u6e05\u7a7a"), this.x + 94, by, 80, 18);
        this.button(this.batchSelect ? Text.tr("\u52a0\u5165\u6279\u91cf\u9009\u62e9") : Text.tr("\u6dfb\u52a0\u5df2\u9009"),
                this.x + 178, by, 110, 18);
        this.button(Text.tr("\u8fd4\u56de"), this.x + this.w - 100, by, 90, 18);

        if (this.samplePickerOpen) this.drawSamplePicker();
        else if (this.candidatePickerOpen) this.drawCandidatePicker();
    }

    private int listTop() { return this.y + 78; }
    private int listBottom() { return this.y + this.h - 52; }
    private int rows() { return Math.max(1, (this.listBottom() - this.listTop()) / 18); }

    private void drawMatches(int mouseX, int mouseY) {
        Ae2NativeTheme.inset(this.x + 8, this.listTop() - 2, this.w - 16, this.listBottom() - this.listTop() + 2);
        if (this.conditions.isEmpty()) {
            this.fontRendererObj.drawString(Text.tr("\u8bf7\u5148\u9009\u62e9\u6d41\u4f53\u6837\u672c\u5e76\u63d0\u53d6\u5c5e\u6027\u6761\u4ef6"),
                    this.x + 14, this.listTop() + 4, Ae2NativeTheme.TEXT);
            return;
        }
        if (this.matches.isEmpty()) {
            this.fontRendererObj.drawString(Text.tr("\u6ca1\u6709\u5339\u914d\u7684\u6d41\u4f53"),
                    this.x + 14, this.listTop() + 4, Ae2NativeTheme.TEXT);
            return;
        }
        int first = Math.max(0, Math.min(this.scroll, this.matches.size() - this.rows()));
        for (int i = 0; i < this.rows() && first + i < this.matches.size(); i++) {
            FluidAttributeIndex.Entry entry = this.matches.get(first + i);
            int rowY = this.listTop() + i * 18;
            boolean on = this.selected.contains(entry.key);
            if (on) Ae2NativeTheme.selectedRow(this.x + 10, rowY, this.w - 20, 16);
            String text = (on ? "[\u221a] " : "[ ] ") + entry.name + " [" + entry.registryName + "] T="
                    + entry.temperature + " D=" + entry.density + (entry.gaseous ? " G" : "")
                    + Text.tr(" \u5165:") + recipeSummary(entry.recipesIn) + Text.tr(" \u51fa:") + recipeSummary(entry.recipesOut);
            this.fontRendererObj.drawString(this.clip(text, this.w - 30), this.x + 14, rowY + 4,
                    Ae2NativeTheme.TEXT);
        }
        if (this.matches.size() > this.rows()) {
            this.fontRendererObj.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), this.x + this.w - 72,
                    this.y + 58, Ae2NativeTheme.TEXT);
        }
    }

    private String conditionSummary() {
        StringBuilder text = new StringBuilder();
        for (Condition condition : this.conditions) {
            if (text.length() > 0) text.append(" \u00b7 ");
            text.append(condition.label());
        }
        return text.toString();
    }

    private void button(String text, int bx, int by, int bw, int bh) {
        Ae2NativeTheme.buttonFrame(bx, by, bw, bh);
        Ae2NativeTheme.centerText(this.fontRendererObj, text, bx, by, bw, bh, Ae2NativeTheme.TEXT);
    }

    private String clip(String text, int width) {
        return this.fontRendererObj.trimStringToWidth(text, Math.max(1, width));
    }

    private String recipeSummary(Set<String> recipes) {
        if (recipes.isEmpty()) return Text.tr("\u65e0");
        String first = recipes.iterator().next();
        return GtRecipeIndex.INSTANCE.name(first) + (recipes.size() > 1 ? " +" + (recipes.size() - 1) : "");
    }

    private void openSamplePicker() {
        this.samplePickerOpen = true;
        this.candidatePickerOpen = false;
        this.sampleScroll = 0;
        this.sampleSearchText = "";
        int px = this.pickerX();
        int py = this.pickerY();
        this.sampleSearchField = new GuiTextField(this.fontRendererObj, px + 10, py + 28, 360, 16);
        this.sampleSearchField.setMaxStringLength(128);
        this.sampleSearchField.setFocused(true);
        this.refreshSampleFiltered();
    }

    private int pickerX() { return this.x + (this.w - 380) / 2; }
    private int pickerY() { return this.y + 40; }
    private int pickerHeight() { return Math.min(300, this.h - 50); }
    private int pickerVisible() { return Math.max(1, (this.pickerHeight() - 58) / 18); }
    private int candidateVisible() { return Math.max(1, (this.pickerHeight() - 84) / 18); }

    private void drawSamplePicker() {
        int px = this.pickerX();
        int py = this.pickerY();
        int ph = this.pickerHeight();
        Ae2NativeTheme.panel(px, py, 380, ph);
        Ae2NativeTheme.header(px + 4, py + 4, 372, 20);
        this.fontRendererObj.drawString(Text.tr("\u9009\u62e9\u6d41\u4f53\u6837\u672c"), px + 10, py + 10, Ae2NativeTheme.TEXT);
        this.sampleSearchField.drawTextBox();
        int top = py + 48;
        int max = Math.max(0, this.sampleFiltered.size() - this.pickerVisible());
        if (this.sampleScroll > max) this.sampleScroll = max;
        for (int i = 0; i < this.pickerVisible() && this.sampleScroll + i < this.sampleFiltered.size(); i++) {
            FluidAttributeIndex.Entry entry = this.sampleFiltered.get(this.sampleScroll + i);
            int yy = top + i * 18;
            Ae2NativeTheme.buttonFrame(px + 8, yy, 364, 16);
            if (entry == this.sample) Ae2NativeTheme.selectedRow(px + 9, yy + 1, 362, 14);
            this.fontRendererObj.drawString(this.clip(entry.name + " [" + entry.registryName + "]",
                    340), px + 12, yy + 3, Ae2NativeTheme.TEXT);
        }
        this.button(Text.tr("\u5173\u95ed"), px + 290, py + ph - 26, 80, 18);
    }

    private void refreshSampleFiltered() {
        this.sampleFiltered.clear();
        String query = this.sampleSearchText == null ? "" : this.sampleSearchText.trim().toLowerCase(Locale.ROOT);
        for (FluidAttributeIndex.Entry entry : this.entries) {
            if (query.isEmpty() || entry.name.toLowerCase(Locale.ROOT).contains(query)
                    || entry.registryName.toLowerCase(Locale.ROOT).contains(query)) {
                this.sampleFiltered.add(entry);
            }
        }
        this.sampleScroll = 0;
    }

    private void clickSamplePicker(int mouseX, int mouseY) {
        int px = this.pickerX();
        int py = this.pickerY();
        int ph = this.pickerHeight();
        if (mouseX < px || mouseX >= px + 380 || mouseY < py || mouseY >= py + ph) return;
        if (mouseY >= py + ph - 26 && mouseY < py + ph - 8 && mouseX >= px + 290 && mouseX < px + 370) {
            this.samplePickerOpen = false;
            return;
        }
        int top = py + 48;
        if (mouseY >= top && mouseY < top + this.pickerVisible() * 18) {
            int index = this.sampleScroll + (mouseY - top) / 18;
            if (index >= 0 && index < this.sampleFiltered.size()) {
                this.sample = this.sampleFiltered.get(index);
                this.samplePickerOpen = false;
                this.buildCandidates();
                this.candidatePickerOpen = true;
                this.candidateScroll = 0;
                this.message = Text.tr("\u5df2\u9009\u62e9\u6837\u672c: ") + this.sample.name;
            }
        }
    }

    private void drawCandidatePicker() {
        int px = this.pickerX();
        int py = this.pickerY();
        int ph = this.pickerHeight();
        Ae2NativeTheme.panel(px, py, 380, ph);
        Ae2NativeTheme.header(px + 4, py + 4, 372, 20);
        this.fontRendererObj.drawString(Text.tr("\u4ece\u6837\u672c\u63d0\u53d6\u5c5e\u6027"), px + 10, py + 10, Ae2NativeTheme.TEXT);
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
        int max = Math.max(0, this.candidateFiltered.size() - this.candidateVisible());
        if (this.candidateScroll > max) this.candidateScroll = max;
        for (int i = 0; i < this.candidateVisible() && this.candidateScroll + i < this.candidateFiltered.size(); i++) {
            Candidate candidate = this.candidateFiltered.get(this.candidateScroll + i);
            int yy = top + i * 18;
            Ae2NativeTheme.buttonFrame(px + 8, yy, 364, 16);
            if (candidate.selected) Ae2NativeTheme.selectedRow(px + 9, yy + 1, 362, 14);
            this.fontRendererObj.drawString(this.clip((candidate.selected ? "[\u221a] " : "[ ] ")
                    + candidate.label, 340), px + 12, yy + 3, Ae2NativeTheme.TEXT);
        }
        if (this.candidateFiltered.isEmpty()) {
            this.fontRendererObj.drawString(Text.tr("\u6ca1\u6709\u5339\u914d\u7684\u5c5e\u6027"), px + 12, top + 4, Ae2NativeTheme.TEXT);
        }
        this.button(Text.tr("\u6dfb\u52a0\u6761\u4ef6"), px + 10, py + ph - 26, 120, 18);
        this.button(Text.tr("\u5173\u95ed"), px + 290, py + ph - 26, 80, 18);
    }

    private void clickCandidatePicker(int mouseX, int mouseY) {
        int px = this.pickerX();
        int py = this.pickerY();
        int ph = this.pickerHeight();
        if (mouseX < px || mouseX >= px + 380 || mouseY < py || mouseY >= py + ph) return;
        int buttonY = py + ph - 26;
        if (mouseY >= buttonY && mouseY < buttonY + 18) {
            if (mouseX >= px + 10 && mouseX < px + 130) {
                this.addSelectedCandidates();
            } else if (mouseX >= px + 290 && mouseX < px + 370) {
                this.candidatePickerOpen = false;
            }
            return;
        }
        if (mouseY >= py + 26 && mouseY < py + 46 && mouseX >= px + 8 && mouseX < px + 372) {
            if (this.candidateSearchField != null) this.candidateSearchField.mouseClicked(mouseX, mouseY, 0);
            return;
        }
        if (this.candidateSearchField != null) this.candidateSearchField.setFocused(false);
        int top = py + 48;
        if (mouseY >= top && mouseY < top + this.candidateVisible() * 18) {
            int index = this.candidateScroll + (mouseY - top) / 18;
            if (index >= 0 && index < this.candidateFiltered.size()) {
                this.candidateFiltered.get(index).selected = !this.candidateFiltered.get(index).selected;
            }
        }
    }

    private void buildCandidates() {
        this.candidates.clear();
        if (this.sample == null) return;
        this.addCandidate(Text.tr("\u540d\u79f0\u7b49\u4e8e\uff1a") + this.sample.name, "name", "=", this.sample.name);
        String[] tokens = this.sample.name.split("[\\s()\\[\\]{}:,_\\-]+");
        Set<String> seen = new LinkedHashSet<String>();
        for (String token : tokens) {
            String value = token.trim();
            if (value.isEmpty() || value.equalsIgnoreCase(this.sample.name)
                    || !seen.add(value.toLowerCase(Locale.ROOT))) continue;
            this.addCandidate(Text.tr("\u540d\u79f0\u5305\u542b\uff1a") + value, "name", "contains", value);
            if (seen.size() >= 8) break;
        }
        this.addCandidate(Text.tr("\u6ce8\u518c\u540d\u7b49\u4e8e\uff1a") + this.sample.registryName, "registry", "=",
                this.sample.registryName);
        this.addCandidate(Text.tr("\u6e29\u5ea6\u7b49\u4e8e\uff1a") + this.sample.temperature, "temperature", "=",
                String.valueOf(this.sample.temperature));
        this.addCandidate(Text.tr("\u5bc6\u5ea6\u7b49\u4e8e\uff1a") + this.sample.density, "density", "=",
                String.valueOf(this.sample.density));
        this.addCandidate(Text.tr("\u6c14\u4f53\u7b49\u4e8e\uff1a") + this.sample.gaseous, "gaseous", "=",
                String.valueOf(this.sample.gaseous));
        for (String map : this.sample.recipesIn) {
            this.addCandidate(Text.tr("\u53ef\u7528\u4f5c ") + GtRecipeIndex.INSTANCE.name(map) + Text.tr(" \u8f93\u5165"),
                    "recipeIn", "=", map);
        }
        for (String map : this.sample.recipesOut) {
            this.addCandidate(Text.tr("\u53ef\u4f5c\u4e3a ") + GtRecipeIndex.INSTANCE.name(map) + Text.tr(" \u8f93\u51fa"),
                    "recipeOut", "=", map);
        }
        this.candidateSearchText = "";
        if (this.candidateSearchField != null) this.candidateSearchField.setText("");
        this.refreshCandidateFiltered();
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

    private void addCandidate(String label, String key, String op, String value) {
        this.candidates.add(new Candidate(label, key, op, value));
    }

    private void addSelectedCandidates() {
        int added = 0;
        for (Candidate candidate : this.candidates) {
            if (!candidate.selected) continue;
            this.conditions.add(new Condition(candidate.key, candidate.op, candidate.value));
            candidate.selected = false;
            added++;
        }
        if (added == 0) {
            this.message = Text.tr("\u8bf7\u81f3\u5c11\u9009\u62e9\u4e00\u4e2a\u5c5e\u6027");
            return;
        }
        this.candidatePickerOpen = false;
        this.message = Text.tr("\u5df2\u63d0\u53d6 ") + added + Text.tr(" \u4e2a\u5c5e\u6027\u6761\u4ef6");
        this.updateMatches();
    }

    private void updateMatches() {
        this.matches.clear();
        if (this.conditions.isEmpty()) return;
        for (FluidAttributeIndex.Entry entry : this.entries) {
            boolean ok = true;
            for (Condition condition : this.conditions) {
                if (!condition.matches(entry)) {
                    ok = false;
                    break;
                }
            }
            if (ok) this.matches.add(entry);
        }
        if (this.scroll > Math.max(0, this.matches.size() - this.rows())) this.scroll = 0;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (this.samplePickerOpen) {
            if (keyCode == 1) {
                this.samplePickerOpen = false;
            } else {
                this.sampleSearchField.textboxKeyTyped(typedChar, keyCode);
                this.sampleSearchText = this.sampleSearchField.getText();
                this.refreshSampleFiltered();
            }
            return;
        }
        if (this.candidatePickerOpen) {
            if (this.candidateSearchField != null && this.candidateSearchField.isFocused()) {
                if (keyCode == 1) {
                    this.candidatePickerOpen = false;
                } else {
                    this.candidateSearchField.textboxKeyTyped(typedChar, keyCode);
                    this.candidateSearchText = this.candidateSearchField.getText();
                    this.refreshCandidateFiltered();
                }
                return;
            }
            if (keyCode == 1) this.candidatePickerOpen = false;
            return;
        }
        if (keyCode == 1) {
            if (this.returnScreen != null) this.mc.displayGuiScreen(this.returnScreen);
            else this.mc.displayGuiScreen(this.parent.getHostScreen());
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        if (this.samplePickerOpen) {
            this.sampleSearchField.mouseClicked(mouseX, mouseY, button);
            this.clickSamplePicker(mouseX, mouseY);
            return;
        }
        if (this.candidatePickerOpen) {
            this.clickCandidatePicker(mouseX, mouseY);
            return;
        }
        if (this.hit(mouseX, mouseY, this.x + this.w - 100, this.y + 28, 90, 18)) {
            this.openSamplePicker();
            return;
        }
        if (this.hit(mouseX, mouseY, this.x + this.w - 200, this.y + 28, 90, 18)) {
            if (this.sample == null) {
                this.message = Text.tr("\u8bf7\u5148\u9009\u62e9\u4e00\u4e2a\u6d41\u4f53\u6837\u672c");
            } else {
                this.candidatePickerOpen = true;
                this.candidateScroll = 0;
            }
            return;
        }
        if (!this.conditions.isEmpty() && this.hit(mouseX, mouseY,
                this.x + this.w - 100, this.y + 53, 90, 18)) {
            this.conditions.clear();
            this.matches.clear();
            this.message = Text.tr("\u5df2\u6e05\u7a7a\u6761\u4ef6");
            return;
        }
        int by = this.y + this.h - 30;
        if (mouseY >= by && mouseY < by + 18) {
            if (mouseX >= this.x + 10 && mouseX < this.x + 90) {
                for (FluidAttributeIndex.Entry entry : this.matches) this.selected.add(entry.key);
                return;
            }
            if (mouseX >= this.x + 94 && mouseX < this.x + 174) {
                this.selected.clear();
                return;
            }
            if (mouseX >= this.x + 178 && mouseX < this.x + 288) {
                this.addSelected();
                return;
            }
            if (mouseX >= this.x + this.w - 100 && mouseX < this.x + this.w - 10) {
                if (this.returnScreen != null) this.mc.displayGuiScreen(this.returnScreen);
                else this.mc.displayGuiScreen(this.parent.getHostScreen());
                return;
            }
        }
        if (mouseX >= this.x + 10 && mouseX < this.x + this.w - 10
                && mouseY >= this.listTop() && mouseY < this.listBottom()) {
            int index = (mouseY - this.listTop()) / 18 + this.scroll;
            if (index >= 0 && index < this.matches.size()) {
                FluidKey key = this.matches.get(index).key;
                if (!this.selected.remove(key)) this.selected.add(key);
            }
        }
    }

    private boolean hit(int mx, int my, int bx, int by, int bw, int bh) {
        return mx >= bx && mx < bx + bw && my >= by && my < by + bh;
    }

    private void addSelected() {
        if (this.conditions.isEmpty()) {
            this.message = Text.tr("\u8bf7\u5148\u63d0\u53d6\u5c5e\u6027\u6761\u4ef6");
            return;
        }
        if (this.selected.isEmpty()) {
            this.message = Text.tr("\u8bf7\u5148\u9009\u62e9\u6d41\u4f53");
            return;
        }
        if (this.batchSelect) {
            List<FluidKey> keys = new ArrayList<FluidKey>();
            Map<FluidKey, String> labels = new LinkedHashMap<FluidKey, String>();
            for (FluidAttributeIndex.Entry entry : this.matches) {
                if (!this.selected.contains(entry.key)) continue;
                keys.add(entry.key);
                labels.put(entry.key, entry.name);
            }
            int added = this.parent.selectFluidAttributeBatch(this.categoryId, keys, labels);
            this.message = added > 0
                    ? Text.tr("\u5df2\u52a0\u5165 ") + added + Text.tr(" \u4e2a\u6279\u91cf\u9009\u4e2d\u6d41\u4f53")
                    : Text.tr("\u6ca1\u6709\u5f53\u524d\u5206\u7c7b\u4e2d\u7684\u5339\u914d\u6d41\u4f53") + keys.size() + Text.tr(" \u4e2a");
            return;
        }
        CategoryPanel panel = this.parent.getCategoryPanel();
        if (panel.getDomain() != CategoryDomain.FLUID) panel.setDomain(CategoryDomain.FLUID);
        int changed = 0;
        int skipped = 0;
        for (FluidAttributeIndex.Entry entry : this.matches) {
            if (!this.selected.contains(entry.key)) continue;
            panel.rememberLabel(entry.key, entry.name);
            try {
                BatchEditResult result = panel.addDomainMember(CategoryDomain.FLUID,
                        this.categoryId, entry.key);
                if (result.changed()) changed++;
                else skipped++;
            } catch (Throwable ignored) {
                skipped++;
            }
        }
        this.parent.refreshCategoryFilter();
        this.message = Text.tr("\u5df2\u6dfb\u52a0 ") + changed + Text.tr(" \u4e2a\u6d41\u4f53")
                + (skipped > 0 ? Text.tr("\uff0c\u5df2\u5b58\u5728/\u5931\u8d25 ") + skipped : "");
        this.parent.setCategoryFeedback(this.message, changed == 0);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mouseX = Mouse.getEventX() * this.width / Math.max(1, this.mc.displayWidth);
        int mouseY = this.height - Mouse.getEventY() * this.height
                / Math.max(1, this.mc.displayHeight) - 1;
        int step = Integer.signum(wheel);
        if (this.samplePickerOpen) {
            this.sampleScroll = Math.max(0, Math.min(Math.max(0,
                    this.sampleFiltered.size() - this.pickerVisible()), this.sampleScroll - step * 3));
        } else if (this.candidatePickerOpen) {
            this.candidateScroll = Math.max(0, Math.min(Math.max(0,
                    this.candidateFiltered.size() - this.candidateVisible()), this.candidateScroll - step * 3));
        } else if (mouseX >= this.x + 10 && mouseX < this.x + this.w - 10
                && mouseY >= this.listTop() && mouseY < this.listBottom()) {
            this.scroll = Math.max(0, Math.min(Math.max(0, this.matches.size() - this.rows()),
                    this.scroll - step * 3));
        }
    }

    private static final class Candidate {
        final String label;
        final String key;
        final String op;
        final String value;
        boolean selected;

        Candidate(String label, String key, String op, String value) {
            this.label = label;
            this.key = key;
            this.op = op;
            this.value = value;
        }
    }

    private static final class Condition {
        final String key;
        final String op;
        final String value;

        Condition(String key, String op, String value) {
            this.key = key;
            this.op = op;
            this.value = value;
        }

        String label() {
            if ("name".equals(this.key)) {
                return Text.tr("\u540d\u79f0") + ("contains".equals(this.op) ? Text.tr("\u5305\u542b") : Text.tr("\u7b49\u4e8e"))
                        + "'" + this.value + "'";
            }
            if ("recipeIn".equals(this.key)) return Text.tr("\u53ef\u7528\u4f5c ") + GtRecipeIndex.INSTANCE.name(this.value) + Text.tr(" \u8f93\u5165");
            if ("recipeOut".equals(this.key)) return Text.tr("\u53ef\u4f5c\u4e3a ") + GtRecipeIndex.INSTANCE.name(this.value) + Text.tr(" \u8f93\u51fa");
            if ("registry".equals(this.key)) return Text.tr("\u6ce8\u518c\u540d='") + this.value + "'";
            if ("temperature".equals(this.key)) return Text.tr("\u6e29\u5ea6=") + this.value;
            if ("density".equals(this.key)) return Text.tr("\u5bc6\u5ea6=") + this.value;
            if ("gaseous".equals(this.key)) return Text.tr("\u6c14\u4f53=") + this.value;
            return this.key + "=" + this.value;
        }

        boolean matches(FluidAttributeIndex.Entry entry) {
            if ("name".equals(this.key)) {
                if ("contains".equals(this.op)) {
                    return entry.name.toLowerCase(Locale.ROOT)
                            .contains(this.value.toLowerCase(Locale.ROOT));
                }
                return entry.name.equalsIgnoreCase(this.value);
            }
            if ("registry".equals(this.key)) return entry.registryName.equalsIgnoreCase(this.value);
            if ("temperature".equals(this.key)) {
                return String.valueOf(entry.temperature).equals(this.value);
            }
            if ("density".equals(this.key)) {
                return String.valueOf(entry.density).equals(this.value);
            }
            if ("gaseous".equals(this.key)) {
                return String.valueOf(entry.gaseous).equalsIgnoreCase(this.value);
            }
            if ("recipeIn".equals(this.key)) return entry.recipesIn.contains(this.value);
            if ("recipeOut".equals(this.key)) return entry.recipesOut.contains(this.value);
            return false;
        }
    }
}
