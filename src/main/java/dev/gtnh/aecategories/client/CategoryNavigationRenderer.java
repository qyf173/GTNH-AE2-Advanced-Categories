package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.GenericCategory;
import net.minecraft.client.gui.FontRenderer;

import java.util.List;

/**
 * Shared visual rendering for the category navigation rail.
 *
 * <p>The ordinary category terminal and the native crafting-terminal overlay
 * both call this class. It owns the rail's visual geometry and typography;
 * callers only supply the rail rectangle, scroll offset and expanded/collapsed
 * state.</p>
 */
public final class CategoryNavigationRenderer {

    public static final int ROW_HEIGHT = 18;
    public static final int TREE_TOP = 30;
    public static final int TREE_TOP_WITH_DOMAINS = 44;
    public static final int DOMAIN_TABS_TOP = 22;
    public static final int DOMAIN_TABS_HEIGHT = 16;
    public static final int TREE_BOTTOM_INSET = 36;
    public static final int SHELL_CONTROL_WIDTH = 36;
    private static final CategoryDomain[] DOMAINS = {
            CategoryDomain.ITEM, CategoryDomain.FLUID, CategoryDomain.ESSENTIA
    };

    private CategoryNavigationRenderer() {
    }

    public static void drawShell(FontRenderer font, int x, int y, int navWidth, int height) {
        drawShell(font, x, y, navWidth, height, true);
    }

    public static void drawShell(FontRenderer font, int x, int y, int navWidth, int height, boolean includeControlColumn) {
        Ae2NativeTheme.panel(x, y, navWidth + (includeControlColumn ? SHELL_CONTROL_WIDTH : 0), height);
        Ae2NativeTheme.header(x + 4, y + 4, Math.max(1, navWidth - 8), 20);
        if (includeControlColumn) {
            Ae2NativeTheme.separator(x + navWidth + 1, y + 4, 34);
        }
    }

    public static void drawHeader(FontRenderer font, int x, int y, int navWidth, boolean collapsed,
            String groupName, String hint) {
        if (collapsed) {
            Ae2NativeTheme.buttonFrame(x + navWidth - 22, y + 5, 14, 12);
            Ae2NativeTheme.centerText(font, ">", x + navWidth - 22, y + 5, 14, 12, Ae2NativeTheme.TEXT);
            return;
        }
        Ae2NativeTheme.cubeIcon(x + 8, y + 8, 10, false);
        String title = Text.tr("\u5206\u7c7b \u00b7 ") + (groupName == null ? "" : groupName);
        title = font.trimStringToWidth(title, Math.max(1, navWidth - 54));
        font.drawString(title, x + 24, y + 9, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(x + navWidth - 22, y + 5, 14, 12);
        Ae2NativeTheme.centerText(font, "<", x + navWidth - 22, y + 5, 14, 12, Ae2NativeTheme.TEXT);
        if (hint != null && !hint.isEmpty()) {
            font.drawString(font.trimStringToWidth(hint, Math.max(1, navWidth - 12)), x + 10, y + 21,
                    Ae2NativeTheme.TEXT);
        }
    }

    public static void drawHeader(FontRenderer font, int x, int y, int navWidth, boolean collapsed,
            String groupName, String hint, GenericCategory<?> iconTarget, String iconTitle) {
        if (collapsed) {
            drawHeader(font, x, y, navWidth, true, groupName, hint);
            return;
        }
        Ae2NativeTheme.cubeIcon(x + 8, y + 8, 10, false);
        String title = Text.tr("\u5206\u7c7b \u00b7 ") + (groupName == null ? "" : groupName);
        title = font.trimStringToWidth(title, Math.max(1, navWidth - 54));
        font.drawString(title, x + 24, y + 9, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(x + navWidth - 22, y + 5, 14, 12);
        Ae2NativeTheme.centerText(font, "<", x + navWidth - 22, y + 5, 14, 12, Ae2NativeTheme.TEXT);
        if (iconTarget != null) {
            Ae2NativeTheme.inset(x + 8, y + 24, 18, 18);
            if (iconTarget.getIcon() != null) {
                CategoryIconRenderer.render(font, iconTarget.getIcon(), x + 9, y + 25, 16);
            }
            String label = iconTitle == null ? Text.tr("\u56fe\u6807") : Text.tr("\u56fe\u6807: ") + iconTitle;
            font.drawString(font.trimStringToWidth(label, Math.max(1, navWidth - 38)), x + 29, y + 29,
                    Ae2NativeTheme.TEXT);
        } else if (hint != null && !hint.isEmpty()) {
            font.drawString(font.trimStringToWidth(hint, Math.max(1, navWidth - 12)), x + 10, y + 21,
                    Ae2NativeTheme.TEXT);
        }
    }

    public static void drawDomainTabs(FontRenderer font, int x, int y, int navWidth, CategoryDomain active) {
        int gap = 2;
        int left = x + 8;
        int width = Math.max(1, (navWidth - 16 - gap * (DOMAINS.length - 1)) / DOMAINS.length);
        for (int i = 0; i < DOMAINS.length; i++) {
            int tabX = left + i * (width + gap);
            int tabY = y + DOMAIN_TABS_TOP;
            Ae2NativeTheme.buttonFrame(tabX, tabY, width, DOMAIN_TABS_HEIGHT);
            if (DOMAINS[i] == active) {
                Ae2NativeTheme.selectedRow(tabX + 1, tabY + 1, Math.max(1, width - 2), DOMAIN_TABS_HEIGHT - 2);
            }
            Ae2NativeTheme.centerText(font, label(DOMAINS[i]), tabX, tabY, width, DOMAIN_TABS_HEIGHT,
                    Ae2NativeTheme.TEXT);
        }
    }

    public static void drawCollapsedDomainCycle(FontRenderer font, int x, int y, CategoryDomain active,
            boolean showAll) {
        int buttonX = x + 8;
        int buttonY = y + 5;
        Ae2NativeTheme.buttonFrame(buttonX, buttonY, 14, 12);
        Ae2NativeTheme.centerText(font, showAll ? Text.tr("\u5168") : shortLabel(active), buttonX, buttonY, 14, 12,
                Ae2NativeTheme.TEXT);
    }

    public static boolean isOverCollapsedDomainCycle(int mouseX, int mouseY, int x, int y) {
        return mouseX >= x + 8 && mouseX < x + 22 && mouseY >= y + 5 && mouseY < y + 17;
    }

    public static CategoryDomain domainAt(int mouseX, int mouseY, int x, int y, int navWidth) {
        int gap = 2;
        int left = x + 8;
        int width = Math.max(1, (navWidth - 16 - gap * (DOMAINS.length - 1)) / DOMAINS.length);
        if (mouseY < y + DOMAIN_TABS_TOP || mouseY >= y + DOMAIN_TABS_TOP + DOMAIN_TABS_HEIGHT) {
            return null;
        }
        for (int i = 0; i < DOMAINS.length; i++) {
            int tabX = left + i * (width + gap);
            if (mouseX >= tabX && mouseX < tabX + width) return DOMAINS[i];
        }
        return null;
    }

    private static String label(CategoryDomain domain) {
        if (domain == CategoryDomain.FLUID) return Text.tr("\u6d41\u4f53");
        if (domain == CategoryDomain.ESSENTIA) return Text.tr("\u6e90\u8d28");
        return Text.tr("\u7269\u54c1");
    }

    private static String shortLabel(CategoryDomain domain) {
        if (domain == CategoryDomain.FLUID) return Text.tr("\u6d41");
        if (domain == CategoryDomain.ESSENTIA) return Text.tr("\u6e90");
        return Text.tr("\u7269");
    }

    public static void drawFooter(FontRenderer font, int x, int y, int navWidth, int height, boolean collapsed) {
        int buttonY = y + height - 30;
        if (collapsed) {
            Ae2NativeTheme.buttonFrame(x + 8, buttonY, Math.max(1, navWidth - 16), 18);
            Ae2NativeTheme.centerText(font, Text.tr("\u7ba1\u7406"), x + 8, buttonY, Math.max(1, navWidth - 16), 18,
                    Ae2NativeTheme.TEXT);
            return;
        }
        int bw = Math.max(1, (navWidth - 24) / 2);
        Ae2NativeTheme.buttonFrame(x + 8, buttonY, bw, 18);
        Ae2NativeTheme.centerText(font, Text.tr("\u8bbe\u7f6e\u56fe\u6807"), x + 8, buttonY, bw, 18, Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(x + 14 + bw, buttonY, bw, 18);
        Ae2NativeTheme.centerText(font, Text.tr("\u7ba1\u7406"), x + 14 + bw, buttonY, bw, 18, Ae2NativeTheme.TEXT);
    }

    public static int clampScroll(CategoryPanel panel, int x, int y, int navWidth, int height, int treeTop,
            boolean compact, int scroll) {
        List<CategoryPanel.Row> rows = rows(panel, compact);
        int bottom = y + height - TREE_BOTTOM_INSET;
        int visible = Math.max(1, (bottom - (y + treeTop)) / ROW_HEIGHT);
        int max = Math.max(0, rows.size() - visible);
        if (scroll < 0) return 0;
        return Math.min(scroll, max);
    }

    public static int drawTree(FontRenderer font, CategoryPanel panel, int x, int y, int navWidth, int height,
            int treeTop, int scroll, boolean compact) {
        List<CategoryPanel.Row> rows = rows(panel, compact);
        int top = y + treeTop;
        int bottom = y + height - TREE_BOTTOM_INSET;
        int visible = Math.max(1, (bottom - top) / ROW_HEIGHT);
        int max = Math.max(0, rows.size() - visible);
        if (scroll < 0) scroll = 0;
        if (scroll > max) scroll = max;
        for (int i = scroll; i < rows.size() && i < scroll + visible; ++i) {
            CategoryPanel.Row row = rows.get(i);
            int rowY = top + (i - scroll) * ROW_HEIGHT;
            if (compact) {
                drawCompactRow(font, panel, row, x, rowY, navWidth);
            } else {
                drawExpandedRow(font, panel, row, x, rowY, navWidth);
            }
        }
        if (rows.size() > visible) {
            font.drawString(Text.tr("\u6eda\u8f6e"), x + (compact ? 16 : 10), bottom - 12, Ae2NativeTheme.TEXT);
        }
        return scroll;
    }

    private static List<CategoryPanel.Row> rows(CategoryPanel panel, boolean compact) {
        return compact ? panel.getRailRows() : panel.getTreeRows();
    }

    private static void drawExpandedRow(FontRenderer font, CategoryPanel panel, CategoryPanel.Row row,
            int x, int rowY, int navWidth) {
        if (row.favoriteHeader) {
            Ae2NativeTheme.header(x + 8, rowY, Math.max(1, navWidth - 16), 16);
            font.drawString(row.headerText, x + 10, rowY + 4, Ae2NativeTheme.TEXT);
            return;
        }
        if (row.category == null) return;
        boolean selected = panel.isCategorySelected(row.category.getId());
        if (selected) Ae2NativeTheme.selectedRow(x + 8, rowY, Math.max(1, navWidth - 16), 16);
        int iconX = x + 22 + row.depth * 8;
        int textX = iconX + 14;
        if (row.hasChildren) {
            font.drawString(panel.isExpanded(row.category.getId()) ? "v" : ">", x + 10, rowY + 4,
                    Ae2NativeTheme.TEXT);
        }
        if (!row.category.isSystem() && row.category.getIcon() != null) {
            CategoryIconRenderer.render(font, row.category.getIcon(), iconX, rowY + 3, 12);
        }
        String label = row.category.getName() + " (" + panel.getCategoryCount(row.category.getId()) + ")";
        while (label.length() > 0 && font.getStringWidth(label) > navWidth - (textX - x) - 4) {
            label = label.substring(0, label.length() - 1);
        }
        font.drawString(label, textX, rowY + 4, Ae2NativeTheme.TEXT);
    }

    private static void drawCompactRow(FontRenderer font, CategoryPanel panel, CategoryPanel.Row row,
            int x, int rowY, int navWidth) {
        if (row.favoriteHeader) {
            font.drawString(font.trimStringToWidth(row.headerText, Math.max(1, navWidth - 8)), x + 4,
                    rowY + 4, Ae2NativeTheme.TEXT);
            return;
        }
        if (row.category == null) return;
        boolean selected = panel.isCategorySelected(row.category.getId());
        if (selected) Ae2NativeTheme.selectedRow(x + 4, rowY, Math.max(1, navWidth - 8), 16);
        int textX = x + 4;
        if (!row.category.isSystem() && row.category.getIcon() != null) {
            CategoryIconRenderer.render(font, row.category.getIcon(), x + 4, rowY + 3, 12);
            textX = x + 18;
        }
        String label = font.trimStringToWidth(row.category.getName(), Math.max(1, navWidth - (textX - x) - 4));
        font.drawString(label, textX, rowY + 4, Ae2NativeTheme.TEXT);
    }
}
