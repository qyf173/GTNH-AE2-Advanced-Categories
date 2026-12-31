package dev.gtnh.aecategories.client;

import codechicken.nei.LayoutManager;
import codechicken.nei.LayoutStyleMinecraft;
import codechicken.nei.VisiblityData;
import codechicken.nei.api.LayoutStyle;
import net.minecraft.client.gui.inventory.GuiContainer;

import java.util.Map;

/**
 * NEI's BookmarkPanel casts the active style to {@link LayoutStyleMinecraft},
 * so the category squeeze must extend that exact style type. This subclass
 * keeps the original style state, lets NEI finish its normal layout, and then
 * narrows the visible NEI panels before NEI's widget draw pass.
 */
public final class CategoryNeiLayoutStyle extends LayoutStyleMinecraft {

    private CategoryNeiLayoutStyle() {
    }

    public static void install() {
        try {
            for (Map.Entry<Integer, LayoutStyle> entry : LayoutManager.layoutStyles.entrySet()) {
                LayoutStyle current = entry.getValue();
                if (!(current instanceof LayoutStyleMinecraft)
                        || current instanceof CategoryNeiLayoutStyle) {
                    continue;
                }
                LayoutStyleMinecraft original = (LayoutStyleMinecraft) current;
                CategoryNeiLayoutStyle replacement = new CategoryNeiLayoutStyle();
                replacement.init();
                replacement.buttonCount = original.buttonCount;
                replacement.leftSize = original.leftSize;
                replacement.numButtons = original.numButtons;
                entry.setValue(replacement);
            }
        } catch (Throwable ignored) {
            // NEI layout remains native if its style registry is unavailable.
        }
    }

    @Override
    public void layout(GuiContainer gui, VisiblityData visibility) {
        super.layout(gui, visibility);
        CraftingTerminalCategoryOverlay.applyAfterNeiLayout(gui);
    }
}
