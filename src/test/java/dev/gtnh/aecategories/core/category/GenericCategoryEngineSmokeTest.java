package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.attribute.Operator;
import dev.gtnh.aecategories.core.attribute.PropertyDefinition;
import dev.gtnh.aecategories.core.attribute.PropertyMatcher;
import dev.gtnh.aecategories.core.attribute.PropertyProvider;
import dev.gtnh.aecategories.core.filter.CategoryFilterCache;
import dev.gtnh.aecategories.core.filter.CategoryFilterPredicate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** CAT-04A generic data-domain checks. Run by Gradle task genericCategoryTest. */
public final class GenericCategoryEngineSmokeTest {

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static final class View<K extends CategoryKey> implements CategoryView<K> {
        private final K key;
        View(K key) { this.key = key; }
        public K getKey() { return key; }
        public String getDisplayName() { return key.canonical(); }
        public String getRegistryName() { return key.canonical(); }
    }

    public static void main(String[] args) {
        ItemKey item = new ItemKey("test:item", 1, "{x:1}");
        ItemKey item2 = new ItemKey("test:item", 2, "");
        FluidKey fluid = new FluidKey("water", "{T:300}");
        EssentiaKey aspect = new EssentiaKey("Aer");

        check(item.equals(new ItemKey("TEST:ITEM", 1, "{x:1}")), "item equals registry case");
        check(!item.equals(item2), "item metadata identity");
        check(!item.equals(new ItemKey("test:item", 1, "")), "item NBT identity");
        check(fluid.equals(new FluidKey("WATER", "{T:300}")), "fluid equals");
        check(!fluid.equals(new FluidKey("water", "")), "fluid NBT identity");
        check(aspect.equals(new EssentiaKey("aer")), "essentia equals");
        check(!aspect.equals(new EssentiaKey("Ignis")), "essentia aspect isolation");
        check(!item.canonical().equals(fluid.canonical())
                && !fluid.canonical().equals(aspect.canonical())
                && !item.canonical().equals(aspect.canonical()), "cross-domain isolation");

        GenericCategoryStore<ItemKey> items = new GenericCategoryStore<ItemKey>();
        GenericCategory<ItemKey> root = items.addCategory("root", "Root", null, 0);
        GenericCategory<ItemKey> child = items.addCategory("child", "Child", "root", 1);
        root.addManualItem(item);
        child.addManualItem(item2);
        List<CategoryView<ItemKey>> itemUniverse = Arrays.<CategoryView<ItemKey>>asList(
                new View<ItemKey>(item), new View<ItemKey>(item2));
        check(items.effectiveItems("root", itemUniverse).size() == 2, "parent aggregates child");
        check(items.effectiveItems("child", itemUniverse).size() == 1, "child only has own item");
        check(items.unclassified(Collections.singletonList(new View<ItemKey>(
                new ItemKey("test:other", 0, "")))).size() == 1, "unclassified item");
        child.addExcludedItem(item2); // child excludes its own item
        check(items.effectiveItems("child", itemUniverse).isEmpty(), "child exclusion applies");
        check(items.effectiveItems("root", itemUniverse).size() == 1,
                "parent still sees its own item; child exclusion is not inherited upward");

        GenericCategoryStore<FluidKey> fluids = new GenericCategoryStore<FluidKey>();
        GenericCategory<FluidKey> fluidRoot = fluids.addCategory("fluid-root", "Fluid", null, 0);
        fluidRoot.addManualItem(fluid);
        check(fluids.effectiveItems("fluid-root",
                Collections.<CategoryView<FluidKey>>singletonList(new View<FluidKey>(fluid))).size() == 1,
                "fluid store independent");
        GenericCategoryStore<EssentiaKey> essentia = new GenericCategoryStore<EssentiaKey>();
        GenericCategory<EssentiaKey> aspectRoot = essentia.addCategory("aspect-root", "Aspect", null, 0);
        aspectRoot.addManualItem(aspect);
        check(essentia.effectiveItems("aspect-root",
                Collections.<CategoryView<EssentiaKey>>singletonList(new View<EssentiaKey>(aspect))).size() == 1,
                "essentia store independent");

        final boolean[] saveOk = {true};
        CategorySaveHandler save = new CategorySaveHandler() {
            public boolean save() { return saveOk[0]; }
        };
        GenericMembershipService<ItemKey> service = new GenericMembershipService<ItemKey>(items, save);
        GenericMembershipResult<ItemKey> added = service.addManualItems("root", Arrays.asList(item, item));
        check(!added.changed && added.requested == 2 && added.added == 0
                && added.skipped == 2, "duplicate and already-present are reported");
        saveOk[0] = false;
        GenericMembershipResult<ItemKey> failed = service.addManualItems("root",
                Collections.singletonList(new ItemKey("test:failed", 0, "")));
        check(!failed.changed && failed.failed == 1, "save failure rolls back");
        check(!root.getManualItems().contains(new ItemKey("test:failed", 0, "")),
                "failed write absent after rollback");

        String v3 = new CategoryProfileData().toJson();
        CategoryProfileData empty = CategoryProfileData.fromJson(v3);
        check(empty.item.getCategories().isEmpty(), "v3 empty roundtrip");
        CategoryProfileData data = new CategoryProfileData();
        GenericCategory<ItemKey> dataRoot = data.item.addCategory("i", "Item", null, 0);
        dataRoot.addManualItem(item);
        GenericCategory<FluidKey> dataFluid = data.fluid.addCategory("f", "Fluid", null, 0);
        dataFluid.addManualItem(fluid);
        GenericCategory<EssentiaKey> dataAspect = data.essentia.addCategory("e", "Aspect", null, 0);
        dataAspect.addManualItem(aspect);
        CategoryProfileData loaded = CategoryProfileData.fromJson(data.toJson());
        check(loaded.item.get("i").getManualItems().contains(item), "v3 item roundtrip");
        check(loaded.fluid.get("f").getManualItems().contains(fluid), "v3 fluid roundtrip");
        check(loaded.essentia.get("e").getManualItems().contains(aspect), "v3 essentia roundtrip");

        String v2 = "{\"version\":2,\"categories\":[{\"id\":\"legacy\",\"name\":\"Legacy\","
                + "\"manual\":[{\"registry\":\"test:legacy\",\"metadata\":0,\"nbt\":\"\"}]}]}";
        CategoryProfileData migrated = CategoryProfileData.fromJson(v2);
        check(migrated.item.get("legacy") != null
                && migrated.item.get("legacy").getManualItems().size() == 1,
                "v2 item migration");
        check(migrated.fluid.getCategories().isEmpty()
                && migrated.essentia.getCategories().isEmpty(),
                "v2 never duplicated into other domains");
        CategoryProfileData v1 = CategoryProfileData.fromJson(
                "{\"version\":1,\"categories\":[]}");
        check(v1.item.getCategories().isEmpty(), "v1 JSON remains readable");

        saveOk[0] = true;
        GenericMembershipResult<ItemKey> removed = service.removeManualItem("child", item2);
        check(removed.changed && !child.getManualItems().contains(item2),
                "generic manual removal");

        CategoryStore legacyStore = new CategoryStore();
        Category legacy = legacyStore.addCategory("legacy", "Legacy", null, 0);
        CategoryFilterCache cache = new CategoryFilterCache();
        CategoryFilterPredicate first = cache.get(legacyStore, "legacy");
        legacy.addManualItem(item);
        CategoryFilterPredicate second = cache.get(legacyStore, "legacy");
        check(first != second, "cache invalidates on manual membership change");
        cache.invalidate();
        check(cache.get(legacyStore, "legacy") != second, "explicit cache invalidation");

        PropertyProvider<ItemKey> provider = new PropertyProvider<ItemKey>() {
            public List<PropertyDefinition> definitions() {
                return Collections.singletonList(new PropertyDefinition("name", "Name", false));
            }
            public String value(CategoryView<ItemKey> view, String propertyKey) {
                return "name".equals(propertyKey) ? "Electric Motor" : null;
            }
        };
        PropertyMatcher<ItemKey> exact = new PropertyMatcher<ItemKey>("name", Operator.EQUALS, "electric motor", false);
        PropertyMatcher<ItemKey> contains = new PropertyMatcher<ItemKey>("name", Operator.CONTAINS, "motor", false);
        PropertyMatcher<ItemKey> negated = new PropertyMatcher<ItemKey>("name", Operator.EQUALS, "pump", true);
        check(exact.test(provider, new View<ItemKey>(item)) == PropertyMatcher.Truth.YES, "property exact");
        check(contains.test(provider, new View<ItemKey>(item)) == PropertyMatcher.Truth.YES, "property contains");
        check(negated.test(provider, new View<ItemKey>(item)) == PropertyMatcher.Truth.YES, "property negation");
        check(new PropertyMatcher<ItemKey>("unknown", Operator.EQUALS, "x", true)
                .test(provider, new View<ItemKey>(item)) == PropertyMatcher.Truth.UNKNOWN,
                "unknown is not promoted by negation");

        System.out.println("GenericCategoryEngineSmokeTest PASS");
    }
}
