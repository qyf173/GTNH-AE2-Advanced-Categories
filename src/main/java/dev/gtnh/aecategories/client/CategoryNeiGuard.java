package dev.gtnh.aecategories.client;

import codechicken.nei.guihook.GuiContainerManager;
import codechicken.nei.guihook.IContainerInputHandler;
import codechicken.nei.guihook.IContainerTooltipHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NEI handler guard for the modal category drawer.
 *
 * <p>NEI invokes tooltip/input handlers outside GuiContainer.mouseClicked.
 * Without this guard, the underlying item tooltip and hotkeys can still react
 * while the drawer is modal.</p>
 */
@SideOnly(Side.CLIENT)
public final class CategoryNeiGuard implements IContainerTooltipHandler, IContainerInputHandler {

    private CategoryNeiGuard() {
    }

    public static void register() {
        CategoryNeiGuard guard = new CategoryNeiGuard();
        GuiContainerManager.addTooltipHandler(guard);
        GuiContainerManager.addInputHandler(guard);
    }

    private static boolean drawerOpen(GuiContainer gui) {
        return gui instanceof GuiCategoryTerminal
                && ((GuiCategoryTerminal) gui).isDrawerOpen();
    }

    @Override
    public List<String> handleTooltip(GuiContainer gui, int mouseX, int mouseY, List<String> current) {
        return drawerOpen(gui) ? new ArrayList<String>() : current;
    }

    @Override
    public List<String> handleItemDisplayName(GuiContainer gui, ItemStack item, List<String> current) {
        return drawerOpen(gui) ? new ArrayList<String>() : current;
    }

    @Override
    public List<String> handleItemTooltip(GuiContainer gui, ItemStack item, int mouseX, int mouseY,
            List<String> current) {
        return drawerOpen(gui) ? new ArrayList<String>() : current;
    }

    @Override
    public Map<String, String> handleHotkeys(GuiContainer gui, int mouseX, int mouseY,
            Map<String, String> current) {
        return drawerOpen(gui) ? new HashMap<String, String>() : current;
    }

    @Override
    public boolean keyTyped(GuiContainer gui, char typedChar, int keyCode) {
        if (drawerOpen(gui)) {
            // NEI consumes keyboard input before GuiScreen.keyTyped. Forward
            // directly to the drawer so its active text field receives the
            // character; do not let the event fall through to NEI search.
            ((GuiCategoryTerminal) gui).handleCategoryKey(typedChar, keyCode);
            return true;
        }
        return false;
    }

    @Override
    public void onKeyTyped(GuiContainer gui, char typedChar, int keyCode) {
    }

    @Override
    public boolean lastKeyTyped(GuiContainer gui, char typedChar, int keyCode) {
        return drawerOpen(gui);
    }

    @Override
    public boolean mouseClicked(GuiContainer gui, int mouseX, int mouseY, int button) {
        return drawerOpen(gui);
    }

    @Override
    public void onMouseClicked(GuiContainer gui, int mouseX, int mouseY, int button) {
    }

    @Override
    public void onMouseUp(GuiContainer gui, int mouseX, int mouseY, int button) {
    }

    @Override
    public boolean mouseScrolled(GuiContainer gui, int mouseX, int mouseY, int scroll) {
        return drawerOpen(gui);
    }

    @Override
    public void onMouseScrolled(GuiContainer gui, int mouseX, int mouseY, int scroll) {
    }

    @Override
    public void onMouseDragged(GuiContainer gui, int mouseX, int mouseY, int button, long time) {
    }
}
