package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.scheme.CategoryScheme;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.util.List;

/** Minimal export dialog for one complete group. */
public final class GuiSchemeExportScreen extends GuiScreen {
    private final GuiScreen parent;
    private GuiTextField name, author, version, description;
    private int x, y, w, h;
    private String message = "";

    public GuiSchemeExportScreen(GuiScreen parent) { this.parent = parent; }

    @Override public void initGui() {
        w = Math.min(440, this.width - 24); h = Math.min(260, this.height - 24);
        x = (this.width - w) / 2; y = (this.height - h) / 2;
        name = field(x + 10, y + 42, w - 20);
        author = field(x + 10, y + 80, (w - 26) / 2);
        version = field(x + 16 + (w - 26) / 2, y + 80, (w - 26) / 2);
        description = field(x + 10, y + 118, w - 20);
        name.setText(CategoryClientStorageProxy.currentName());
        name.setFocused(true);
        name.setCursorPositionEnd();
    }

    private GuiTextField field(int x, int y, int width) {
        GuiTextField f = new GuiTextField(this.fontRendererObj, x, y, width, 18);
        f.setMaxStringLength(200);
        return f;
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground(); Ae2NativeTheme.panel(x, y, w, h);
        Ae2NativeTheme.header(x + 4, y + 4, w - 8, 24);
        this.fontRendererObj.drawString(Text.tr("导出分类方案"), x + 10, y + 9, Ae2NativeTheme.TEXT);
        label(Text.tr("名称"), x + 10, y + 30); label(Text.tr("作者（可留空）"), x + 10, y + 68);
        label(Text.tr("版本（可留空）"), x + 16 + (w - 26) / 2, y + 68);
        label(Text.tr("简介（可留空）"), x + 10, y + 106);
        name.drawTextBox(); author.drawTextBox(); version.drawTextBox(); description.drawTextBox();
        button(Text.tr("确认导出"), x + 10, y + h - 30, 90);
        button(Text.tr("打开目录"), x + 106, y + h - 30, 80);
        button(Text.tr("取消"), x + w - 70, y + h - 30, 60);
        if (!message.isEmpty()) this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(message, w - 20), x + 10, y + 146, Ae2NativeTheme.TEXT);
    }

    private void label(String s, int px, int py) { this.fontRendererObj.drawString(s, px, py, Ae2NativeTheme.TEXT); }
    private void button(String s, int bx, int by, int bw) {
        Ae2NativeTheme.buttonFrame(bx, by, bw, 20); Ae2NativeTheme.centerText(this.fontRendererObj, s, bx, by, bw, 20, Ae2NativeTheme.TEXT);
    }

    @Override protected void mouseClicked(int mx, int my, int button) {
        for (GuiTextField f : new GuiTextField[]{name, author, version, description}) {
            if (mx >= f.xPosition && mx < f.xPosition + f.width && my >= f.yPosition && my < f.yPosition + 18) {
                blurFields();
                f.setFocused(true);
                f.mouseClicked(mx, my, button);
                return;
            }
        }
        if (my >= y + h - 30 && my < y + h - 10) {
            if (mx >= x + 10 && mx < x + 100) { blurFields(); export(); return; }
            if (mx >= x + 106 && mx < x + 186) { blurFields(); SchemeFiles.openDirectory(); return; }
            if (mx >= x + w - 70 && mx < x + w - 10) { this.mc.displayGuiScreen(parent); return; }
        }
        blurFields();
        super.mouseClicked(mx, my, button);
    }

    private void blurFields() {
        for (GuiTextField f : new GuiTextField[]{name, author, version, description}) f.setFocused(false);
    }

    private void export() {
        try {
            CategoryScheme scheme = CategoryScheme.fromGroup(name.getText(), CategoryClientStorageProxy.currentGroup());
            scheme.author = author.getText(); scheme.schemeVersion = version.getText(); scheme.description = description.getText();
            java.io.File file = SchemeFiles.write(scheme);
            message = Text.tr("已导出: ") + file.getName() + "  (" + SchemeFiles.directory().getAbsolutePath() + ")";
        } catch (Throwable error) {
            String detail = error.getMessage();
            message = Text.tr("导出失败: ") + (detail == null || detail.trim().isEmpty()
                    ? error.getClass().getSimpleName() : detail);
        }
    }

    @Override protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) { this.mc.displayGuiScreen(parent); return; }
        for (GuiTextField f : new GuiTextField[]{name, author, version, description}) if (f.isFocused()) { f.textboxKeyTyped(typedChar, keyCode); return; }
        super.keyTyped(typedChar, keyCode);
    }

    /** tiny bridge to avoid exposing storage in every screen */
    private static final class CategoryClientStorageProxy {
        static String currentName() { return dev.gtnh.aecategories.core.text.Text.groupName(dev.gtnh.aecategories.client.storage.CategoryClientStorage.get().getCurrentGroupName()); }
        static dev.gtnh.aecategories.core.group.CategoryGroup currentGroup() { return dev.gtnh.aecategories.client.storage.CategoryClientStorage.get().getCurrentGroup(); }
    }
}
