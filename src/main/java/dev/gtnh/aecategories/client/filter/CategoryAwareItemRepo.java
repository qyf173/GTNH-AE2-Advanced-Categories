package dev.gtnh.aecategories.client.filter;

import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.client.gui.widgets.IScrollSource;
import appeng.client.gui.widgets.ISortSource;
import appeng.client.me.ItemRepo;
import appeng.me.cache.ItemFlowGridCache.FlowRate;
import dev.gtnh.aecategories.core.category.ItemView;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import dev.gtnh.aecategories.core.filter.CategoryFilterPredicate;
import net.minecraft.item.ItemStack;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Client display decorator for the native AE2 ItemRepo.
 *
 * <p>The delegate remains the owner of all native search, sort, View Cell, pin,
 * type-filter and network-update state. This class only builds a filtered copy
 * of the delegate's current view and exposes that copy to GuiMEMonitorable.</p>
 */
public final class CategoryAwareItemRepo extends ItemRepo {

    private static final Field DELEGATE_VIEW = findViewField();

    private final ItemRepo delegate;
    private final IScrollSource scrollSource;
    private final List<IAEStack<?>> filtered = new ArrayList<IAEStack<?>>();
    private CategoryFilterPredicate predicate;

    public CategoryAwareItemRepo(ItemRepo delegate, IScrollSource scrollSource, ISortSource sortSource) {
        super(scrollSource, sortSource);
        if (delegate == null) {
            throw new IllegalArgumentException("delegate must not be null");
        }
        this.delegate = delegate;
        this.scrollSource = scrollSource;
    }

    public boolean canFilter() {
        return DELEGATE_VIEW != null;
    }

    public CategoryFilterPredicate getPredicate() {
        return predicate;
    }

    public void setPredicate(CategoryFilterPredicate predicate) {
        this.predicate = predicate;
        updateView();
    }

    @Override
    public void setAEPins(IAEStack<?>[] pins) {
        delegate.setAEPins(pins);
        rebuildFilteredView();
    }

    @Override
    public void setVisiblePinRows(int craftingRows, int playerRows) {
        delegate.setVisiblePinRows(craftingRows, playerRows);
        rebuildFilteredView();
    }

    @Override
    public IAEStack<?> getAEPin(int idx) {
        return delegate.getAEPin(idx);
    }

    @Override
    @Deprecated
    public IAEItemStack getReferenceItem(int idx) {
        IAEStack<?> stack = getReferenceStack(idx);
        return stack instanceof IAEItemStack ? (IAEItemStack) stack : null;
    }

    @Override
    public IAEStack<?> getReferenceStack(int idx) {
        int index = idx + this.scrollSource.getCurrentScroll() * getRowSize();
        if (index < 0 || index >= filtered.size()) {
            return null;
        }
        return filtered.get(index);
    }

    @Override
    public ItemStack getItem(int idx) {
        IAEStack<?> stack = getReferenceStack(idx);
        return stack == null ? null : stack.getItemStackForNEI();
    }

    @Override
    @Deprecated
    public void postUpdate(IAEItemStack stack) {
        delegate.postUpdate(stack);
    }

    @Override
    public void postUpdate(IAEStack<?> stack) {
        delegate.postUpdate(stack);
    }

    @Override
    public void setViewCell(ItemStack[] filters) {
        delegate.setViewCell(filters);
        rebuildFilteredView();
    }

    @Override
    public boolean updateViewIfChanged() {
        boolean changed = delegate.updateViewIfChanged();
        if (changed) {
            rebuildFilteredView();
        }
        return changed;
    }

    @Override
    public void updateView() {
        delegate.updateView();
        rebuildFilteredView();
    }

    @Override
    public int size() {
        return filtered.size();
    }

    @Override
    public void clear() {
        delegate.clear();
        filtered.clear();
    }

    @Override
    public boolean hasPower() {
        return delegate.hasPower();
    }

    @Override
    public void setPowered(boolean hasPower) {
        delegate.setPowered(hasPower);
    }

    @Override
    public int getRowSize() {
        return delegate.getRowSize();
    }

    @Override
    public void setRowSize(int rowSize) {
        delegate.setRowSize(rowSize);
    }

    @Override
    public String getSearchString() {
        return delegate.getSearchString();
    }

    @Override
    public void setSearchString(String searchString) {
        delegate.setSearchString(searchString);
    }

    @Override
    public boolean isPaused() {
        return delegate.isPaused();
    }

    @Override
    public void setPaused(boolean paused) {
        delegate.setPaused(paused);
        rebuildFilteredView();
    }

    @Override
    public FlowRate getFlowRate(IAEStack<?> stack) {
        return delegate.getFlowRate(stack);
    }

    @Override
    public void updateFlowRates(Map<IAEStack<?>, FlowRate> rates) {
        delegate.updateFlowRates(rates);
    }

    private void rebuildFilteredView() {
        filtered.clear();
        if (DELEGATE_VIEW == null) {
            return;
        }
        try {
            Object value = DELEGATE_VIEW.get(delegate);
            if (!(value instanceof List)) {
                return;
            }
            @SuppressWarnings("unchecked")
            List<IAEStack<?>> source = (List<IAEStack<?>>) value;
            for (IAEStack<?> stack : source) {
                if (stack == null) {
                    continue;
                }
                if (!(stack instanceof IAEItemStack)) {
                    // Non-item stacks are outside CAT-03A-1 classification.
                    filtered.add(stack);
                    continue;
                }
                IAEItemStack item = (IAEItemStack) stack;
                try {
                    ItemView view = MinecraftItemAdapter.viewOf(item.getItemStack());
                    if (predicate == null || predicate.accepts(view)) {
                        filtered.add(stack);
                    }
                } catch (RuntimeException invalidItem) {
                    // Never hide an unreadable native stack.
                    filtered.add(stack);
                }
            }
        } catch (Throwable ignored) {
            // If reflection fails at runtime, fall back to an unfiltered copy.
            filtered.clear();
            try {
                @SuppressWarnings("unchecked")
                List<IAEStack<?>> source = (List<IAEStack<?>>) DELEGATE_VIEW.get(delegate);
                filtered.addAll(source);
            } catch (Throwable ignoredAgain) {
                // Keep empty; the installer will not use the wrapper when
                // canFilter() is false, but this path remains safe.
            }
        }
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

    // Kept for diagnostics and future tests without exposing the delegate.
    static List<Field> reflectiveFieldsForDiagnostics() {
        return Collections.unmodifiableList(Arrays.asList(DELEGATE_VIEW));
    }
}
