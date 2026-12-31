package dev.gtnh.aecategories.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

/**
 * Dedicated modal screen for category management.
 *
 * <p>Using a plain GuiScreen, rather than an overlay on the AE2 GuiContainer,
 * removes the underlying AE2/NEI item render, tooltip and input dispatch chain
 * entirely. The parent terminal and its Container stay alive; the parent's
 * onGuiClosed is suppressed only while this screen is being opened.</p>
 */
@SideOnly(Side.CLIENT)
public final class GuiCategoryManagerScreen extends GuiScreen {

    private final CategoryTerminalHost parent;
    private final CategoryPanel panel;
    private final GuiScreen returnScreen;

    public GuiCategoryManagerScreen(GuiCategoryTerminal parent, CategoryPanel panel) {
        this(parent, panel, null);
    }

    public GuiCategoryManagerScreen(CategoryTerminalHost parent, CategoryPanel panel, GuiScreen returnScreen) {
        this.parent = parent;
        this.panel = panel;
        this.returnScreen = returnScreen;
    }

    @Override
    public void initGui() {
        if (!this.panel.isOpen()) this.panel.open();
        else this.panel.getTreeRows();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        this.panel.draw(this.fontRendererObj, this.width, this.height, mouseX, mouseY);
        java.util.List<String> iconTooltip = this.panel.getIconTooltip();
        if (!iconTooltip.isEmpty()) {
            this.drawHoveringText(iconTooltip, mouseX, mouseY, this.fontRendererObj);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        this.panel.mouseClicked(mouseX, mouseY, button);
        String iconPickerId = this.panel.takePendingIconPickerCategoryId();
        if (iconPickerId != null) {
            dev.gtnh.aecategories.core.category.GenericCategory<?> node = this.panel.getNode(iconPickerId);
            if (node != null) {
                this.mc.displayGuiScreen(new GuiIconPickerScreen(this.parent, this,
                        iconPickerId, node.getName()));
            }
            return;
        }
        String lookupLabel = this.panel.getPendingLookupLabel();
        dev.gtnh.aecategories.core.category.CategoryKey lookupKey = this.panel.takePendingLookupKey();
        if (lookupKey != null) {
            this.parent.openResourceLookup(this.panel.getDomain(), lookupKey, lookupLabel, this);
            return;
        }
        java.util.List<dev.gtnh.aecategories.core.category.CategoryKey> lookupKeys =
                this.panel.takePendingLookupKeys();
        if (lookupKeys != null) {
            this.parent.openResourceLookup(this.panel.getDomain(), lookupKeys,
                    this.panel.getPendingLookupLabels(), this);
            return;
        }
        if (this.panel.takePendingGroupPicker()) {
            this.parent.openGroupSelector(this);
            return;
        }
        String attributeId = this.panel.takePendingAttributeCategoryId();
        if (attributeId != null) { this.parent.openAttributeEditor(attributeId, this); return; }
        String batchAttributeId = this.panel.takePendingAttributeBatchCategoryId();
        if (batchAttributeId != null) { this.parent.openAttributeBatchEditor(batchAttributeId, this); return; }
        String addCategoryId = this.panel.takePendingAddCategoryId();
        if (addCategoryId != null) {
            this.parent.beginAddItemMode(addCategoryId);
            this.panel.closeForResize();
            returnToParent();
            return;
        }
        String neiCategoryId = this.panel.takePendingNeiCategoryId();
        if (neiCategoryId != null) {
            this.parent.beginNeiHoverMode(neiCategoryId);
            this.panel.closeForResize();
            returnToParent();
            return;
        }
        if (!this.panel.isOpen()) {
            returnToParent();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        this.panel.keyTyped(typedChar, keyCode);
        String lookupLabel = this.panel.getPendingLookupLabel();
        dev.gtnh.aecategories.core.category.CategoryKey lookupKey = this.panel.takePendingLookupKey();
        if (lookupKey != null) {
            this.parent.openResourceLookup(this.panel.getDomain(), lookupKey, lookupLabel, this);
            return;
        }
        java.util.List<dev.gtnh.aecategories.core.category.CategoryKey> lookupKeys =
                this.panel.takePendingLookupKeys();
        if (lookupKeys != null) {
            this.parent.openResourceLookup(this.panel.getDomain(), lookupKeys,
                    this.panel.getPendingLookupLabels(), this);
            return;
        }
        if (!this.panel.isOpen()) {
            returnToParent();
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta == 0) {
            return;
        }
        int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        if (this.panel.contains(mouseX, mouseY)) {
            // GuiScreen does not forward wheel input to a panel; one notch is
            // one row, unlike the raw +/-120 DWheel value.
            this.panel.mouseWheel(delta > 0 ? 1 : -1);
        }
    }

    @Override
    public void onGuiClosed() {
        this.panel.saveQuietly();
    }

    private void returnToParent() {
        this.mc.displayGuiScreen(this.returnScreen == null ? this.parent.getHostScreen() : this.returnScreen);
    }
}
