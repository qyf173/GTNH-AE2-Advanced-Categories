package dev.gtnh.aecategories.client.ui;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.FontRenderer;

/**
 * Neutral grey presentation for the category controls, matching AE2's native
 * terminal palette. The actual ME terminal body, slots, search field, buttons,
 * scrollbar and View Cell frame are rendered by GuiMEMonitorable itself.
 */
public final class Ae2NativeTheme {
    public static final int TEXT = 0xFF404040;
    public static final int TEXT_MUTED = TEXT;
    public static final int TEXT_LIGHT = 0xFFFFFFFF;
    public static final int ACCENT = 0xFF4D86A8;
    public static final int ERROR = 0xFFB03030;

    private static final int PANEL_OUTER = 0xFF454545;
    private static final int PANEL_FACE = 0xFFBEBEBE;
    private static final int PANEL_INNER = 0xFF9A9A9A;
    private static final int HIGHLIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int DEEP_SHADOW = 0xFF303030;

    private Ae2NativeTheme() {}

    public static void centerText(FontRenderer font, String text, int x, int y,
            int width, int height, int color) {
        if (text == null || width <= 4 || height < font.FONT_HEIGHT) return;
        String value = font.trimStringToWidth(text, width - 4);
        font.drawString(value,
                x + (width - font.getStringWidth(value)) / 2,
                y + (height - font.FONT_HEIGHT) / 2, color);
    }

    /** Raised grey panel, using the same light-top/dark-bottom bevel as MC/AE2. */
    public static void panel(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        Gui.drawRect(x, y, x + width, y + height, PANEL_OUTER);
        Gui.drawRect(x + 1, y + 1, x + width - 1, y + height - 1, PANEL_FACE);
        Gui.drawRect(x + 2, y + 2, x + width - 2, y + height - 2, PANEL_INNER);
        Gui.drawRect(x + 1, y + 1, x + width - 1, y + 2, HIGHLIGHT);
        Gui.drawRect(x + 1, y + 1, x + 2, y + height - 1, HIGHLIGHT);
        Gui.drawRect(x + 1, y + height - 2, x + width - 1, y + height - 1, SHADOW);
        Gui.drawRect(x + width - 2, y + 1, x + width - 1, y + height - 1, SHADOW);
    }

    public static void header(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        Gui.drawRect(x, y, x + width, y + height, PANEL_FACE);
        Gui.drawRect(x, y, x + width, y + 1, HIGHLIGHT);
        Gui.drawRect(x, y, x + 1, y + height, HIGHLIGHT);
        Gui.drawRect(x, y + height - 1, x + width, y + height, SHADOW);
        Gui.drawRect(x + width - 1, y, x + width, y + height, SHADOW);
        Gui.drawRect(x + 2, y + 2, x + width - 2, y + height - 2, 0xFFAAAAAA);
    }

    public static void inset(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        Gui.drawRect(x, y, x + width, y + height, DEEP_SHADOW);
        Gui.drawRect(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF777777);
        Gui.drawRect(x + 2, y + 2, x + width - 2, y + height - 2, 0xFFE0E0E0);
    }

    public static void focusInset(int x, int y, int width, int height) {
        inset(x, y, width, height);
        Gui.drawRect(x, y, x + width, y + 1, ACCENT);
        Gui.drawRect(x, y + height - 1, x + width, y + height, ACCENT);
        Gui.drawRect(x, y, x + 1, y + height, ACCENT);
        Gui.drawRect(x + width - 1, y, x + width, y + height, ACCENT);
    }

    public static void slot(int x, int y) {
        Gui.drawRect(x, y, x + 18, y + 18, DEEP_SHADOW);
        Gui.drawRect(x + 1, y + 1, x + 17, y + 17, 0xFF888888);
        Gui.drawRect(x + 1, y + 1, x + 17, y + 2, HIGHLIGHT);
        Gui.drawRect(x + 1, y + 1, x + 2, y + 17, HIGHLIGHT);
        Gui.drawRect(x + 1, y + 16, x + 17, y + 17, SHADOW);
        Gui.drawRect(x + 16, y + 1, x + 17, y + 17, SHADOW);
    }

    public static void buttonFrame(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        Gui.drawRect(x - 1, y - 1, x + width + 1, y + height + 1, PANEL_OUTER);
        Gui.drawRect(x, y, x + width, y + height, PANEL_FACE);
        Gui.drawRect(x, y, x + width, y + 1, HIGHLIGHT);
        Gui.drawRect(x, y, x + 1, y + height, HIGHLIGHT);
        Gui.drawRect(x, y + height - 1, x + width, y + height, SHADOW);
        Gui.drawRect(x + width - 1, y, x + width, y + height, SHADOW);
    }

    public static void scrollbarFrame(int x, int y, int width, int height) {
        inset(x - 1, y - 1, width + 2, height + 2);
    }

    public static void selectedRow(int x, int y, int width, int height) {
        Gui.drawRect(x, y, x + width, y + height, ACCENT);
        Gui.drawRect(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF6F9DB8);
    }

    public static void cubeIcon(int x, int y, int size, boolean active) {
        int edge = active ? ACCENT : 0xFF555555;
        Gui.drawRect(x, y, x + size, y + size, edge);
        Gui.drawRect(x + 1, y + 1, x + size - 1, y + size - 1, 0xFFC5C5C5);
        Gui.drawRect(x + 3, y + 3, x + size - 3, y + size - 3, 0xFF888888);
    }

    public static void separator(int x, int y, int width) {
        Gui.drawRect(x, y, x + width, y + 1, HIGHLIGHT);
        Gui.drawRect(x, y + 1, x + width, y + 2, SHADOW);
    }
}
