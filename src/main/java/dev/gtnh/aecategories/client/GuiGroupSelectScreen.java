package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.List;

/** Explicit group picker: row click selects, create/rename use separate controls. */
@SideOnly(Side.CLIENT)
public final class GuiGroupSelectScreen extends GuiScreen {

    private final GuiScreen returnScreen;
    private int x;
    private int y;
    private int panelWidth;
    private int panelHeight;
    private int scroll;
    private String message;
    private GuiTextField nameField;
    private String deleteId;
    private String deleteName;
    private int deleteReferences;
    private boolean deleteWireless;

    private static final int DELETE_WIDTH = 44;

    public GuiGroupSelectScreen(GuiScreen returnScreen) {
        this.returnScreen = returnScreen;
    }

    @Override
    public void initGui() {
        this.panelWidth = Math.min(420, this.width - (this.width < 220 ? 8 : 32));
        this.panelHeight = Math.min(420, this.height - (this.height < 200 ? 8 : 32));
        this.x = (this.width - this.panelWidth) / 2;
        this.y = (this.height - this.panelHeight) / 2;
        int fieldY = this.y + this.panelHeight - 64;
        this.nameField = new GuiTextField(this.fontRendererObj, this.x + 10, fieldY,
                this.panelWidth - 120, 18);
        this.nameField.setMaxStringLength(40);
        this.nameField.setText(Text.groupName(CategoryClientStorage.get().getCurrentGroupName()));
    }

    private int listTop() { return this.y + 36; }
    private int listBottom() { return this.y + this.panelHeight - 86; }
    private int visibleRows() { return Math.max(1, (listBottom() - listTop()) / 24); }
    private int buttonY() { return this.y + this.panelHeight - 30; }
    private int fieldY() { return this.y + this.panelHeight - 64; }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        Ae2NativeTheme.panel(this.x, this.y, this.panelWidth, this.panelHeight);
        Ae2NativeTheme.header(this.x + 4, this.y + 4, this.panelWidth - 8, 24);
        this.fontRendererObj.drawString(Text.tr("\u9009\u62e9\u5206\u7c7b\u7a7a\u95f4"), this.x + 10, this.y + 9, Ae2NativeTheme.TEXT);
        if (this.deleteId != null) {
            drawDeleteConfirmation();
            return;
        }
        CategoryClientStorage storage = CategoryClientStorage.get();
        List<CategoryGroup> groups = storage.getGroups();
        String current = storage.getCurrentGroupId();
        int visible = visibleRows();
        int maxScroll = Math.max(0, groups.size() - visible);
        if (this.scroll < 0) this.scroll = 0;
        else if (this.scroll > maxScroll) this.scroll = maxScroll;
        for (int i = this.scroll; i < groups.size() && i < this.scroll + visible; i++) {
            CategoryGroup group = groups.get(i);
            int rowY = listTop() + (i - this.scroll) * 24;
            boolean canDelete = !storage.isDefaultGroup(group.getId());
            int rowWidth = rowWidth(canDelete);
            if (group.getId().equals(current)) {
                Ae2NativeTheme.selectedRow(this.x + 10, rowY, rowWidth, 20);
            } else {
                Ae2NativeTheme.buttonFrame(this.x + 10, rowY, rowWidth, 20);
            }
            String name = Text.groupName(group.getName()) + (group.getId().equals(current) ? Text.tr("  (\u5f53\u524d)") : "");
            Ae2NativeTheme.centerText(this.fontRendererObj, name, this.x + 10, rowY,
                    rowWidth, 20, Ae2NativeTheme.TEXT);
            if (canDelete) {
                drawButton(deleteX(), rowY, DELETE_WIDTH, Text.tr("\u5220\u9664"), Ae2NativeTheme.ERROR);
            }
        }
        this.fontRendererObj.drawString(Text.tr("\u5f53\u524d\u7ec4\u540d"), this.x + 10, fieldY() - 12, Ae2NativeTheme.TEXT);
        this.nameField.updateCursorCounter();
        this.nameField.drawTextBox();
        Ae2NativeTheme.buttonFrame(this.x + this.panelWidth - 104, fieldY(), 94, 18);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u4fdd\u5b58\u6539\u540d"), this.x + this.panelWidth - 104,
                fieldY(), 94, 18, Ae2NativeTheme.TEXT);
        int buttonY = buttonY();
        drawButton(this.x + 10, buttonY, 80, Text.tr("\u65b0\u5efa\u7ec4"), Ae2NativeTheme.TEXT);
        drawButton(this.x + 94, buttonY, 80, Text.tr("\u5bfc\u51fa\u65b9\u6848"), Ae2NativeTheme.TEXT);
        drawButton(this.x + 178, buttonY, 80, Text.tr("\u5bfc\u5165\u65b9\u6848"), Ae2NativeTheme.TEXT);
        drawButton(this.x + this.panelWidth - 70, buttonY, 60, Text.tr("\u5173\u95ed"), Ae2NativeTheme.TEXT);
        if (this.message != null) {
            this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(this.message, this.panelWidth - 20),
                    this.x + 10, fieldY() + 21, Ae2NativeTheme.TEXT);
        }
        if (groups.size() > visible) {
            this.fontRendererObj.drawString(Text.tr("\u6eda\u8f6e\u7ffb\u9875"), this.x + this.panelWidth - 58,
                    this.y + 9, Ae2NativeTheme.TEXT);
        }
    }

    private int rowWidth(boolean canDelete) { return this.panelWidth - 20 - (canDelete ? DELETE_WIDTH + 6 : 0); }
    private int deleteX() { return this.x + this.panelWidth - 10 - DELETE_WIDTH; }

    private void drawButton(int left, int top, int width, String label, int color) {
        Ae2NativeTheme.buttonFrame(left, top, width, 20);
        Ae2NativeTheme.centerText(this.fontRendererObj, label, left, top, width, 20, color);
    }

    private void beginDelete(CategoryGroup group) {
        CategoryClientStorage storage = CategoryClientStorage.get();
        if (storage.isDefaultGroup(group.getId())) return;
        this.deleteId = group.getId();
        this.deleteName = group.getName();
        this.deleteReferences = storage.countReferences(this.deleteId);
        this.deleteWireless = this.deleteId.equals(storage.getWirelessLastGroupId());
        this.message = null;
    }

    private void drawDeleteConfirmation() {
        int top = listTop();
        int left = this.x + 10;
        int width = this.panelWidth - 20;
        // The wireless memory occupies one reference slot, not a physical terminal.
        int physical = Math.max(0, this.deleteReferences - (this.deleteWireless ? 1 : 0));
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u5220\u9664\u4ee5\u4e0b\u5206\u7c7b\u7a7a\u95f4\uff1f"), left, top, width, 14, Ae2NativeTheme.ERROR);
        String firstLine = this.fontRendererObj.trimStringToWidth(this.deleteName, width - 4);
        Ae2NativeTheme.centerText(this.fontRendererObj, firstLine, left, top + 16, width, 14, Ae2NativeTheme.TEXT);
        if (firstLine.length() < this.deleteName.length()) {
            Ae2NativeTheme.centerText(this.fontRendererObj, this.deleteName.substring(firstLine.length()),
                    left, top + 30, width, 14, Ae2NativeTheme.TEXT);
        }
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u53d7\u5f71\u54cd\u7269\u7406\u7ec8\u7aef\uff1a") + physical,
                left, top + 48, width, 14, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u65e0\u7ebf\u8bb0\u5fc6\uff1a") + (this.deleteWireless ? Text.tr("\u53d7\u5f71\u54cd") : Text.tr("\u4e0d\u53d7\u5f71\u54cd")),
                left, top + 64, width, 14, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("\u53d7\u5f71\u54cd\u7684\u7ed1\u5b9a\u5c06\u56de\u5230\u9ed8\u8ba4\u7ec4"), left, top + 80, width, 14, Ae2NativeTheme.TEXT);
        drawButton(left, buttonY(), 90, Text.tr("\u786e\u8ba4\u5220\u9664"), Ae2NativeTheme.ERROR);
        drawButton(this.x + this.panelWidth - 70, buttonY(), 60, Text.tr("\u53d6\u6d88"), Ae2NativeTheme.TEXT);
    }

    private void confirmDelete() {
        CategoryClientStorage storage = CategoryClientStorage.get();
        String id = this.deleteId;
        this.deleteId = null;
        if (storage.isDefaultGroup(id) || this.deleteReferences != storage.countReferences(id)
                || this.deleteWireless != id.equals(storage.getWirelessLastGroupId()) || !storage.removeGroup(id)) {
            this.message = Text.tr("\u5220\u9664\u5931\u8d25");
            return;
        }
        this.close();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        if (this.deleteId != null) {
            if (mouseY >= buttonY() && mouseY < buttonY() + 20) {
                if (mouseX >= this.x + 10 && mouseX < this.x + 100) confirmDelete();
                else if (mouseX >= this.x + this.panelWidth - 70 && mouseX < this.x + this.panelWidth - 10) {
                    this.deleteId = null;
                }
            }
            return;
        }
        if (mouseX >= this.x + 10 && mouseX < this.x + this.panelWidth - 110
                && mouseY >= fieldY() && mouseY < fieldY() + 18) {
            this.nameField.mouseClicked(mouseX, mouseY, button);
            return;
        }
        if (mouseX >= this.x + this.panelWidth - 104 && mouseX < this.x + this.panelWidth - 10
                && mouseY >= fieldY() && mouseY < fieldY() + 18) {
            this.tryRename();
            return;
        }
        List<CategoryGroup> groups = CategoryClientStorage.get().getGroups();
        int visible = visibleRows();
        if (mouseY >= listTop() && mouseY < listBottom() && mouseX >= this.x + 10
                && mouseX < this.x + this.panelWidth - 10) {
            int index = this.scroll + (mouseY - listTop()) / 24;
            if (index >= 0 && index < groups.size() && index < this.scroll + visible
                    && (mouseY - listTop()) % 24 < 20) {
                CategoryGroup group = groups.get(index);
                boolean canDelete = !CategoryClientStorage.get().isDefaultGroup(group.getId());
                if (canDelete && mouseX >= deleteX()) {
                    beginDelete(group);
                    return;
                }
                if (mouseX >= this.x + 10 + rowWidth(canDelete)) return;
                if (CategoryClientStorage.get().switchGroup(group.getId())) {
                    this.close();
                } else {
                    this.message = Text.tr("\u5207\u6362\u5931\u8d25");
                }
            }
            return;
        }
        int buttonY = buttonY();
        if (mouseY >= buttonY && mouseY < buttonY + 20) {
            if (mouseX >= this.x + 10 && mouseX < this.x + 90) {
                createGroup();
                return;
            }
            if (mouseX >= this.x + 94 && mouseX < this.x + 174) {
                this.mc.displayGuiScreen(new GuiSchemeExportScreen(this));
                return;
            }
            if (mouseX >= this.x + 178 && mouseX < this.x + 258) {
                this.mc.displayGuiScreen(new GuiSchemeImportScreen(this));
                return;
            }
            if (mouseX >= this.x + this.panelWidth - 70 && mouseX < this.x + this.panelWidth - 10) {
                this.close();
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private void createGroup() {
        CategoryClientStorage storage = CategoryClientStorage.get();
        String name = Text.tr("\u7ec4 ") + (storage.getGroups().size() + 1);
        CategoryGroup group = storage.createGroup(name);
        if (group == null) {
            this.message = Text.tr("\u65b0\u5efa\u5931\u8d25");
            return;
        }
        if (storage.switchGroup(group.getId())) {
            this.close();
        } else {
            this.message = Text.tr("\u5df2\u65b0\u5efa\uff0c\u4f46\u5207\u6362\u5931\u8d25");
        }
    }

    private void tryRename() {
        String name = this.nameField.getText() == null ? "" : this.nameField.getText().trim();
        if (name.isEmpty()) {
            this.message = Text.tr("\u7ec4\u540d\u4e0d\u80fd\u4e3a\u7a7a");
            return;
        }
        if (!CategoryClientStorage.get().renameGroup(CategoryClientStorage.get().getCurrentGroupId(), name)) {
            this.message = Text.tr("\u9ed8\u8ba4\u7ec4\u4e0d\u80fd\u6539\u540d\u6216\u4fdd\u5b58\u5931\u8d25");
            return;
        }
        this.close();
    }

    private void close() {
        this.mc.displayGuiScreen(this.returnScreen);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (this.deleteId != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) this.deleteId = null;
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.close();
        } else if (this.nameField != null && this.nameField.isFocused()) {
            if (keyCode == Keyboard.KEY_RETURN) this.tryRename();
            else this.nameField.textboxKeyTyped(typedChar, keyCode);
        } else {
            super.keyTyped(typedChar, keyCode);
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta == 0 || this.deleteId != null) return;
        int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        if (mouseX >= this.x && mouseX < this.x + this.panelWidth
                && mouseY >= listTop() && mouseY < listBottom()) {
            this.scroll += delta > 0 ? -1 : 1;
        }
    }
}
