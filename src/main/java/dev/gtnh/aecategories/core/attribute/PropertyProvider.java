package dev.gtnh.aecategories.core.attribute;

import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.CategoryView;

import java.util.List;

/** Domain adapter for one-time attribute snapshots. */
public interface PropertyProvider<K extends CategoryKey> {

    List<PropertyDefinition> definitions();

    String value(CategoryView<K> view, String propertyKey);
}
