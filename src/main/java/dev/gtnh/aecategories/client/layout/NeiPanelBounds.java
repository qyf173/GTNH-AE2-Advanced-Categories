package dev.gtnh.aecategories.client.layout;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reads the actual NEI panel rectangles for the current GUI.
 *
 * <p>This class intentionally uses reflection: it does not add another
 * compile-time dependency on NEI or CodeChickenLib's Rectangle4i return type.
 * The panel bounds are calculated
 * by NEI itself, using its current configuration and the current scaled GUI
 * dimensions; no guessed 200px reservation is used.</p>
 */
public final class NeiPanelBounds {
    private static final int EDGE_GAP = 12;

    private NeiPanelBounds() {}

    public static final class Corridor {
        public final int left;
        public final int right;
        public final boolean neiVisible;

        private Corridor(int left, int right, boolean neiVisible) {
            this.left = left;
            this.right = right;
            this.neiVisible = neiVisible;
        }

        public int width() { return right - left; }

        @Override
        public String toString() {
            return "Corridor[left=" + left + ", right=" + right
                    + ", neiVisible=" + neiVisible + "]";
        }
    }

    public static Corridor resolve(Object gui, int screenWidth, int terminalTop, int terminalHeight) {
        return resolve(gui, screenWidth, terminalTop, terminalHeight, true);
    }

    /**
     * Fallback for very narrow screens: reserve the NEI item panel on the
     * right, but ignore the optional left bookmark/recipe rail. The caller
     * must hide that rail when it uses this corridor, otherwise the category
     * shell would paint over it.
     */
    public static Corridor resolveWithoutBookmarks(Object gui, int screenWidth,
            int terminalTop, int terminalHeight) {
        return resolve(gui, screenWidth, terminalTop, terminalHeight, false);
    }

    private static Corridor resolve(Object gui, int screenWidth, int terminalTop,
            int terminalHeight, boolean includeBookmarks) {
        int left = 0;
        int right = screenWidth;
        if (gui == null || screenWidth <= 0 || terminalHeight <= 0 || isNeiHidden()) {
            return new Corridor(left, right, false);
        }

        // A small edge margin is only introduced while NEI is actually active.
        left = EDGE_GAP;
        right = screenWidth - EDGE_GAP;
        try {
            Class<?> manager = Class.forName("codechicken.nei.LayoutManager");
            Class<?> guiContainer = Class.forName("net.minecraft.client.gui.inventory.GuiContainer");

            Object itemPanel = readStaticField(manager, "itemPanel");
            int[] itemRect = readPanelRect(itemPanel, guiContainer, gui);
            if (itemRect == null) {
                return new Corridor(0, 0, true);
            }
            if (overlapsVertically(itemRect, terminalTop, terminalHeight)) {
                int[] narrowed = constrain(left, right, itemRect, screenWidth);
                left = narrowed[0];
                right = narrowed[1];
            }

            if (includeBookmarks && !isBookmarkPanelHidden()) {
                Object bookmarkPanel = readStaticField(manager, "bookmarkPanel");
                int[] bookmarkRect = readPanelRect(bookmarkPanel, guiContainer, gui);
                if (bookmarkRect == null) {
                    return new Corridor(0, 0, true);
                }
                if (overlapsVertically(bookmarkRect, terminalTop, terminalHeight)) {
                    int[] narrowed = constrain(left, right, bookmarkRect, screenWidth);
                    left = narrowed[0];
                    right = narrowed[1];
                }
            }
        } catch (Throwable ignored) {
            // Fail closed: if NEI is active but its live bounds cannot be
            // resolved, keep the native AE2 GUI instead of guessing and
            // allowing the custom shell to cover an unknown NEI panel.
            return new Corridor(0, 0, true);
        }

        left = Math.max(0, Math.min(left, screenWidth));
        right = Math.max(0, Math.min(right, screenWidth));
        return new Corridor(left, right, true);
    }

    private static int[] constrain(int left, int right, int[] rect, int screenWidth) {
        int x = rect[0];
        int width = rect[2];
        int height = rect[3];
        if (width <= 0 || height <= 0) return new int[] {left, right};

        int panelCenter = x + width / 2;
        if (panelCenter < screenWidth / 2) {
            left = Math.max(left, x + width + EDGE_GAP);
        } else {
            right = Math.min(right, x - EDGE_GAP);
        }
        return new int[] {left, right};
    }

    private static boolean overlapsVertically(int[] rect, int terminalTop, int terminalHeight) {
        int panelTop = rect[1];
        int panelBottom = panelTop + rect[3];
        int terminalBottom = terminalTop + terminalHeight;
        return rect[2] > 0 && rect[3] > 0
                && panelTop < terminalBottom && panelBottom > terminalTop;
    }

    private static boolean isNeiHidden() {
        try {
            Class<?> config = Class.forName("codechicken.nei.NEIClientConfig");
            Method enabled = config.getMethod("isEnabled");
            Method hidden = config.getMethod("isHidden");
            return !Boolean.TRUE.equals(enabled.invoke(null))
                    || Boolean.TRUE.equals(hidden.invoke(null));
        } catch (Throwable ignored) {
            // If NEI is installed but its config API changed, reserve panels
            // rather than risking a visual collision.
            return false;
        }
    }

    private static boolean isBookmarkPanelHidden() {
        try {
            Class<?> config = Class.forName("codechicken.nei.NEIClientConfig");
            Method hidden = config.getMethod("isBookmarkPanelHidden");
            return Boolean.TRUE.equals(hidden.invoke(null));
        } catch (Throwable ignored) {
            // Conservative: include bookmarks if the visibility API is unknown.
            return false;
        }
    }

    private static Object readStaticField(Class<?> owner, String name) throws Exception {
        Field field = owner.getField(name);
        return field.get(null);
    }

    private static int[] readPanelRect(Object panel, Class<?> guiContainer, Object gui) {
        if (panel == null) return null;
        try {
            Method calculate = panel.getClass().getMethod("calculateBounds", guiContainer);
            Object rect = calculate.invoke(panel, gui);
            if (rect == null) return null;
            int[] bounds = new int[] {
                    readIntField(rect, "x"), readIntField(rect, "y"),
                    readIntField(rect, "w"), readIntField(rect, "h")
            };
            return bounds[2] > 0 && bounds[3] > 0 ? bounds : null;
        } catch (Throwable ignored) {
            // Fallback to the last bounds assigned by NEI's normal layout pass.
            try {
                int[] bounds = new int[] {
                        readIntField(panel, "x"), readIntField(panel, "y"),
                        readIntField(panel, "w"), readIntField(panel, "h")
                };
                return bounds[2] > 0 && bounds[3] > 0 ? bounds : null;
            } catch (Throwable ignoredAgain) {
                return null;
            }
        }
    }

    private static int readIntField(Object owner, String name) throws Exception {
        Field field = owner.getClass().getField(name);
        return field.getInt(owner);
    }
}
