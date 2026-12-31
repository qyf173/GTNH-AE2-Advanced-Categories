package dev.gtnh.aecategories.core.category;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Per-group/per-domain in-memory undo/redo history.
 *
 * <p>A record holds the domain snapshot before and after one logical edit.
 * Batch edits record once. Save failure never advances either stack.</p>
 */
public final class EditHistory<S> {

    public interface Snapshotter<S> {
        S capture();
        void restore(S snapshot);
        boolean save();
    }

    private static final class Entry<S> {
        final S before;
        final S after;
        Entry(S before, S after) {
            this.before = before;
            this.after = after;
        }
    }

    private final Snapshotter<S> snapshotter;
    private final Deque<Entry<S>> undo = new ArrayDeque<Entry<S>>();
    private final Deque<Entry<S>> redo = new ArrayDeque<Entry<S>>();
    private int limit = 10;

    public EditHistory(Snapshotter<S> snapshotter) {
        if (snapshotter == null) throw new IllegalArgumentException("snapshotter must not be null");
        this.snapshotter = snapshotter;
    }

    public void setLimit(int limit) {
        if (limit < 1) throw new IllegalArgumentException("limit must be positive");
        this.limit = limit;
        while (undo.size() > limit) undo.removeFirst();
    }

    public int limit() { return limit; }
    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }
    public int undoCount() { return undo.size(); }
    public int redoCount() { return redo.size(); }

    /** Record a successful edit; a new edit always clears the redo stack. */
    public void record(S before, S after) {
        if (before == null || after == null) throw new IllegalArgumentException("snapshot must not be null");
        undo.addLast(new Entry<S>(before, after));
        redo.clear();
        while (undo.size() > limit) undo.removeFirst();
    }

    public boolean undo() {
        Entry<S> entry = undo.peekLast();
        if (entry == null) return false;
        return apply(entry, entry.before, true);
    }

    public boolean redo() {
        Entry<S> entry = redo.peekLast();
        if (entry == null) return false;
        return apply(entry, entry.after, false);
    }

    private boolean apply(Entry<S> entry, S target, boolean undoing) {
        S current = null;
        try {
            current = snapshotter.capture();
            snapshotter.restore(target);
            if (snapshotter.save()) {
                if (undoing) {
                    undo.removeLast();
                    redo.addLast(entry);
                } else {
                    redo.removeLast();
                    undo.addLast(entry);
                }
                return true;
            }
        } catch (Throwable ignored) {
            // Fall through to rollback below.
        }
        if (current != null) {
            try { snapshotter.restore(current); } catch (Throwable ignored) { }
        }
        return false;
    }

    public void clear() {
        undo.clear();
        redo.clear();
    }
}
