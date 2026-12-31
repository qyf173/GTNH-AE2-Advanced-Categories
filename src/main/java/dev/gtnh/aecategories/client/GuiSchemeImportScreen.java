package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.scheme.CategoryScheme;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Scheme browser: built-in preset plus .aecat files in config/aecategories/schemes. */
public final class GuiSchemeImportScreen extends GuiScreen {
    private final GuiScreen parent;
    private final List<Entry> entries = new ArrayList<Entry>();
    private int x, y, w, h, scroll, selected;
    private String message = "";

    public GuiSchemeImportScreen(GuiScreen parent) { this.parent = parent; }

    @Override public void initGui() {
        w = Math.min(560, this.width - 20); h = Math.min(420, this.height - 20);
        x = (this.width - w) / 2; y = (this.height - h) / 2;
        refresh();
    }

    private void refresh() {
        entries.clear(); selected = 0;
        CategoryScheme builtin = SchemeFiles.builtin();
        if (builtin != null) entries.add(new Entry(builtin, null));
        for (File file : SchemeFiles.externalFiles()) {
            try {
                entries.add(new Entry(CategoryScheme.fromJson(SchemeFiles.readFile(file)), file));
            } catch (Throwable ignored) {
            }
        }
    }

    private int rowTop() { return y + 36; }
    private int rowBottom() { return y + h - 64; }
    private int visible() { return Math.max(1, (rowBottom() - rowTop()) / 42); }

    @Override public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground(); Ae2NativeTheme.panel(x, y, w, h);
        Ae2NativeTheme.header(x + 4, y + 4, w - 8, 24);
        this.fontRendererObj.drawString(Text.tr("导入分类方案"), x + 10, y + 9, Ae2NativeTheme.TEXT);
        int max = Math.max(0, entries.size() - visible());
        if (scroll < 0) scroll = 0; else if (scroll > max) scroll = max;
        for (int i = scroll; i < entries.size() && i < scroll + visible(); i++) {
            Entry e = entries.get(i); int ry = rowTop() + (i - scroll) * 42;
            if (i == selected) Ae2NativeTheme.selectedRow(x + 10, ry, w - 20, 38);
            else Ae2NativeTheme.buttonFrame(x + 10, ry, w - 20, 38);
            String title = (e.scheme.builtin ? Text.tr("[内置] ") : Text.tr("[外部] ")) + e.scheme.name;
            this.fontRendererObj.drawString(trim(title, w - 30), x + 14, ry + 4, Ae2NativeTheme.TEXT);
            String meta = Text.tr("物品 ") + e.scheme.itemCount() + Text.tr(" · 流体 ") + e.scheme.fluidCount()
                    + Text.tr(" · 源质 ") + e.scheme.essentiaCount() + Text.tr(" · 规则 ") + e.scheme.ruleCount()
                    + Text.tr(" · 图标 ") + e.scheme.iconCount();
            this.fontRendererObj.drawString(trim(meta, w - 30), x + 14, ry + 16, Ae2NativeTheme.TEXT);
            String sub = e.file == null ? Text.tr("GTNH 内置预设") : e.file.getName();
            this.fontRendererObj.drawString(trim(sub, w - 30), x + 14, ry + 27, Ae2NativeTheme.TEXT);
        }
        if (entries.isEmpty()) this.fontRendererObj.drawString(Text.tr("目录为空，可刷新后重试"), x + 10, rowTop() + 8, Ae2NativeTheme.TEXT);
        if (entries.size() > visible()) this.fontRendererObj.drawString(Text.tr("滚轮翻页"), x + w - 58, y + 9, Ae2NativeTheme.TEXT);
        button(Text.tr("导入为新空间"), x + 10, y + h - 30, 120);
        button(Text.tr("刷新"), x + 136, y + h - 30, 60);
        button(Text.tr("返回"), x + w - 70, y + h - 30, 60);
        if (!message.isEmpty()) this.fontRendererObj.drawString(trim(message, w - 20), x + 10, y + h - 50, Ae2NativeTheme.TEXT);
    }

    private String trim(String s, int width) { return this.fontRendererObj.trimStringToWidth(s, width); }
    private void button(String s, int bx, int by, int bw) {
        Ae2NativeTheme.buttonFrame(bx, by, bw, 20); Ae2NativeTheme.centerText(this.fontRendererObj, s, bx, by, bw, 20, Ae2NativeTheme.TEXT);
    }

    @Override protected void mouseClicked(int mx, int my, int button) {
        if (button != 0) return;
        if (my >= rowTop() && my < rowBottom() && mx >= x + 10 && mx < x + w - 10) {
            int index = scroll + (my - rowTop()) / 42;
            if (index >= 0 && index < entries.size()) { selected = index; return; }
        }
        if (my >= y + h - 30 && my < y + h - 10) {
            if (mx >= x + 10 && mx < x + 130) { importSelected(); return; }
            if (mx >= x + 136 && mx < x + 196) { refresh(); return; }
            if (mx >= x + w - 70 && mx < x + w - 10) { this.mc.displayGuiScreen(parent); return; }
        }
        super.mouseClicked(mx, my, button);
    }

    private void importSelected() {
        if (selected < 0 || selected >= entries.size()) return;
        try {
            CategoryScheme scheme = entries.get(selected).scheme;
            String name = CategoryClientStorage.get().uniqueGroupName(scheme.name);
            CategoryScheme fresh = CategoryScheme.fromJson(scheme.toJson());
            dev.gtnh.aecategories.core.group.CategoryGroup group =
                    fresh.createGroup(java.util.UUID.randomUUID().toString(), name);
            if (CategoryClientStorage.get().importGroup(group) == null) {
                message = Text.tr("导入失败：保存被拒绝");
                return;
            }
            message = Text.tr("已导入为「") + name + "」";
            this.mc.displayGuiScreen(parent);
        } catch (Throwable error) {
            String detail = error.getMessage();
            message = Text.tr("导入失败: ") + (detail == null || detail.trim().isEmpty()
                    ? error.getClass().getSimpleName() : detail);
        }
    }

    @Override protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) this.mc.displayGuiScreen(parent);
        else super.keyTyped(typedChar, keyCode);
    }

    @Override public void handleMouseInput() {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta == 0) return;
        int session = Mouse.getEventX() * this.width / this.mc.displayWidth;
        int sy = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        if (session >= x && session < x + w && sy >= rowTop() && sy < rowBottom()) scroll += delta > 0 ? -1 : 1;
    }

    private static final class Entry {
        final CategoryScheme scheme; final File file;
        Entry(CategoryScheme scheme, File file) { this.scheme = scheme; this.file = file; }
    }
}
