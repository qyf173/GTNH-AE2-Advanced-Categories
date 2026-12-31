package dev.gtnh.aecategories.client.filter;

import appeng.client.gui.implementations.GuiMEMonitorable;
import appeng.client.me.ItemRepo;

import java.lang.reflect.Field;

/**
 * Narrow reflection boundary for the client-only ItemRepo display decorator.
 * Failure is non-fatal: callers keep the native repo and native display.
 */
public final class CategoryFilterHooks {

    private static final Field REPO_FIELD = findRepoField();

    private CategoryFilterHooks() {
    }

    public static ItemRepo getRepo(GuiMEMonitorable gui) {
        if (gui == null || REPO_FIELD == null) {
            return null;
        }
        try {
            Object value = REPO_FIELD.get(gui);
            return value instanceof ItemRepo ? (ItemRepo) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Replaces the private final repo only after the replacement proves it can
     * read the native delegate view. Returns false on any reflection failure.
     */
    public static boolean install(GuiMEMonitorable gui, CategoryAwareItemRepo replacement) {
        if (gui == null || replacement == null || !replacement.canFilter() || REPO_FIELD == null) {
            return false;
        }
        try {
            REPO_FIELD.setAccessible(true);
            REPO_FIELD.set(gui, replacement);
            return REPO_FIELD.get(gui) == replacement;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isAvailable() {
        return REPO_FIELD != null;
    }

    private static Field findRepoField() {
        try {
            Field field = GuiMEMonitorable.class.getDeclaredField("repo");
            field.setAccessible(true);
            return field;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
