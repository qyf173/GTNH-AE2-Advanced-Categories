package dev.gtnh.aecategories.core.category;

/** Narrow persistence callback; the model layer does not know about files or GUI. */
public interface CategorySaveHandler {

    /** Returns true only after the complete category document was written. */
    boolean save();
}
