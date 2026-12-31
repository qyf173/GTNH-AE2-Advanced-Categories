package dev.gtnh.aecategories.client.filter;

import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.client.me.ItemRepo;
import dev.gtnh.aecategories.core.category.ItemView;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import dev.gtnh.aecategories.core.filter.CategoryFilterPredicate;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Filters the existing native ItemRepo.view in place.
 *
 * <p>This avoids replacing GuiMEMonitorable's private final repo field, which
 * can be folded/inlined by the JVM and is therefore not a reliable runtime
 * hook. The native repo remains the owner; only its already-built display
 * list is pruned.</p>
 */
public final class CategoryViewFilter {

    private static final Field VIEW_FIELD = findViewField();

    private CategoryViewFilter() {
    }

    public static boolean isAvailable() {
        return VIEW_FIELD != null;
    }

    /**
     * Idempotent: applying the same predicate repeatedly does not remove more
     * than the predicate rejects. Callers must rebuild the native view before
     * switching to a broader predicate (e.g. All) so removed items can return.
     */
    public static boolean retain(ItemRepo repo, java.util.function.Predicate<IAEStack<?>> visible) {
        if (repo == null || VIEW_FIELD == null) return false;
        try {
            @SuppressWarnings("unchecked")
            List<IAEStack<?>> view = (List<IAEStack<?>>) VIEW_FIELD.get(repo);
            // ArrayList.removeIf compacts once; iterator.remove per entry is quadratic.
            view.removeIf(stack -> stack == null || !visible.test(stack));
            return true;
        } catch (IllegalAccessException | RuntimeException error) {
            return false;
        }
    }

    public static boolean apply(ItemRepo repo, CategoryFilterPredicate predicate) {
        if (repo == null || predicate == null || VIEW_FIELD == null) {
            return false;
        }
        try {
            Object value = VIEW_FIELD.get(repo);
            if (!(value instanceof List)) {
                return false;
            }
            @SuppressWarnings("unchecked")
            List<IAEStack<?>> view = (List<IAEStack<?>>) value;
            Iterator<IAEStack<?>> iterator = view.iterator();
            while (iterator.hasNext()) {
                IAEStack<?> stack = iterator.next();
                if (stack == null) {
                    iterator.remove();
                    continue;
                }
                if (!(stack instanceof IAEItemStack)) {
                    // An item-category predicate is item-only. Fluids and
                    // essentia must not leak into item categories.
                    iterator.remove();
                    continue;
                }
                IAEItemStack item = (IAEItemStack) stack;
                try {
                    if (!predicate.accepts(MinecraftItemAdapter.viewOf(item.getItemStack()))) {
                        iterator.remove();
                    }
                } catch (RuntimeException unreadable) {
                    // Never hide an unreadable native stack.
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Read-only ItemStack snapshot of the native display list. */
    public static List<net.minecraft.item.ItemStack> snapshotStacks(ItemRepo repo) {
        List<net.minecraft.item.ItemStack> result = new java.util.ArrayList<net.minecraft.item.ItemStack>();
        if (repo == null || VIEW_FIELD == null) return result;
        try {
            @SuppressWarnings("unchecked")
            List<IAEStack<?>> view = (List<IAEStack<?>>) VIEW_FIELD.get(repo);
            for (IAEStack<?> stack : view) {
                if (stack instanceof IAEItemStack) {
                    try {
                        net.minecraft.item.ItemStack copy = ((IAEItemStack) stack).getItemStack().copy();
                        if (copy != null) result.add(copy);
                    } catch (RuntimeException ignored) {
                        // Skip only unreadable native entries.
                    }
                }
            }
        } catch (Throwable ignored) {
            // Reflection failure leaves an empty picker, not a crash.
        }
        return result;
    }

    /** Read-only ItemView snapshot of the native display list. */
    public static List<ItemView> snapshot(ItemRepo repo) {
        List<ItemView> result = new ArrayList<ItemView>();
        if (repo == null || VIEW_FIELD == null) {
            return result;
        }
        try {
            Object value = VIEW_FIELD.get(repo);
            if (!(value instanceof List)) {
                return result;
            }
            @SuppressWarnings("unchecked")
            List<IAEStack<?>> view = (List<IAEStack<?>>) value;
            for (IAEStack<?> stack : view) {
                if (stack instanceof IAEItemStack) {
                    try {
                        result.add(MinecraftItemAdapter.viewOf(((IAEItemStack) stack).getItemStack()));
                    } catch (RuntimeException unreadable) {
                        // Skip only the unreadable native entry.
                    }
                }
            }
        } catch (Throwable ignored) {
            // The manager falls back to manual-only rows if reflection fails.
        }
        return result;
    }

    private static Field findViewField() {
        try {
            Field field = ItemRepo.class.getDeclaredField("view");
            field.setAccessible(true);
            return field;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
