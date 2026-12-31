package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.text.Text;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Read-only reverse lookup of a resource in one category domain. */
public final class ReverseMembership {

    public enum Status {
        NONE(Text.tr("未归属")),
        DIRECT(Text.tr("直接归属")),
        INHERITED(Text.tr("子分类继承")),
        EXCLUDED(Text.tr("本级排除"));

        public final String label;
        Status(String label) { this.label = label; }
    }

    private ReverseMembership() { }

    public static Map<String, Status> itemStatuses(CategoryStore store, ItemKey key) {
        if (store == null || key == null) return Collections.emptyMap();
        Map<String, Status> result = new LinkedHashMap<String, Status>();
        for (Category category : store.getNormalCategories()) {
            boolean excluded = category.isExcluded(key);
            boolean direct = category.getManualItems().contains(key) && !excluded;
            boolean inherited = !direct && !excluded && store.containsInDescendants(category, key, null);
            result.put(category.getId(), excluded ? Status.EXCLUDED
                    : direct ? Status.DIRECT : inherited ? Status.INHERITED : Status.NONE);
        }
        return result;
    }

    public static <K extends CategoryKey> Map<String, Status> genericStatuses(GenericCategoryStore<K> store, K key) {
        if (store == null || key == null) return Collections.emptyMap();
        Map<String, Status> result = new LinkedHashMap<String, Status>();
        for (GenericCategory<K> category : store.getCategories()) {
            boolean excluded = category.isExcluded(key);
            boolean direct = category.getManualItems().contains(key) && !excluded;
            boolean inherited = !direct && !excluded && store.containsInDescendants(category.getId(), key);
            result.put(category.getId(), excluded ? Status.EXCLUDED
                    : direct ? Status.DIRECT : inherited ? Status.INHERITED : Status.NONE);
        }
        return result;
    }
}
