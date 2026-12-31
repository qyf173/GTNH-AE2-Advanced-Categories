package dev.gtnh.aecategories.core.category;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.scheme.CategoryScheme;

/** CAT-07 portable .aecat roundtrip, isolation, validation and built-in preset tests. */
public final class Cat07SchemeTest {
    private static int checks;

    public static void main(String[] args) {
        check(roundtripAllDomains(), "three domains, hierarchy, rules, members, favorites, icons");
        check(importIsolation(), "repeated import creates isolated groups");
        check(noPrivateBindings(), "no terminal/world private data in scheme");
        check(rejectFutureFormat(), "unsupported format/version rejected");
        check(rejectOversizeAndCorrupt(), "oversize/corrupt rejected");
        check(emptyScheme(), "empty scheme is valid");
        check(domainLimitBoundaries(), "per-domain 4999/5000/5001 category limits");
        check(largeSchemeRoundtrip(), "large scheme above 4 MiB round-trips");
        check(invalidParentsRejected(), "duplicate ids and invalid/cyclic parents rejected");
        System.out.println("Cat07SchemeTest PASS: " + checks + " checks");
    }

    private static boolean roundtripAllDomains() {
        CategoryStore item = new CategoryStore();
        Category top = item.addCategory("c.top", "Top", null, 0);
        top.setFavorite(true); top.setFavoriteOrder(7);
        top.setIcon(new CategoryIcon("minecraft:iron_ingot", 0, null));
        Category child = item.addCategory("c.child", "Child", "c.top", 3);
        child.addManualItem(new ItemKey("mod:missing", 5, "{}"));
        child.addExcludedItem(new ItemKey("mod:excluded", 1, ""));
        child.setRule(Rules.modId("gregtech"));
        child.setIcon(new CategoryIcon("gregtech:gt.metaitem.01", 17000, null));
        CategoryGroup group = new CategoryGroup("g", "源组", item);
        GenericCategory<FluidKey> fluid = group.getFluid().addCategory("f", "水", null, 0);
        fluid.addManualItem(new FluidKey("water", ""));
        fluid.setIcon(new CategoryIcon("minecraft:water_bucket", 0, null));
        GenericCategory<EssentiaKey> essentia = group.getEssentia().addCategory("e", "源质", null, 0);
        essentia.addManualItem(new EssentiaKey("aer"));
        essentia.setIcon(new CategoryIcon("minecraft:ender_pearl", 0, null));
        CategoryScheme scheme = CategoryScheme.fromGroup("测试方案", group);
        scheme.author = "tester";
        scheme.schemeVersion = "1.2";
        CategoryScheme decoded = CategoryScheme.fromJson(scheme.toJson());
        CategoryGroup out = decoded.group;
        return out.getItem().get("c.top").isFavorite()
                && out.getItem().get("c.top").getFavoriteOrder() == 7
                && out.getItem().get("c.child").getParentId().equals("c.top")
                && out.getItem().get("c.child").getOrder() == 3
                && out.getItem().get("c.child").getManualItems().contains(new ItemKey("mod:missing", 5, "{}"))
                && out.getItem().get("c.child").getExcludedItems().contains(new ItemKey("mod:excluded", 1, ""))
                && out.getItem().get("c.child").getRule() != null
                && out.getItem().get("c.child").getIcon() != null
                && out.getFluid().get("f").getManualItems().contains(new FluidKey("water", ""))
                && out.getEssentia().get("e").getManualItems().contains(new EssentiaKey("aer"));
    }

    private static boolean importIsolation() {
        CategoryStore item = new CategoryStore();
        Category c = item.addCategory("x", "X", null, 0);
        c.addManualItem(new ItemKey("test:item", 1, ""));
        CategoryScheme scheme = CategoryScheme.fromGroup("Shared", new CategoryGroup("g", "G", item));
        CategoryScheme decoded = CategoryScheme.fromJson(scheme.toJson());
        CategoryGroup a = decoded.createGroup("new-a", "A");
        CategoryGroup b = decoded.createGroup("new-b", "B");
        a.getItem().get("x").addManualItem(new ItemKey("test:other", 2, ""));
        return a != b && a.getItem().get("x").getManualItems().size() == 2
                && b.getItem().get("x").getManualItems().size() == 1;
    }

    private static boolean noPrivateBindings() {
        CategoryScheme scheme = CategoryScheme.fromGroup("X", new CategoryGroup("secret-group", "X"));
        String json = scheme.toJson();
        return !json.contains("physical") && !json.contains("wirelessLastGroupId")
                && !json.contains("secret-group") && !json.contains("terminalKey");
    }

    private static boolean rejectFutureFormat() {
        try {
            CategoryScheme.fromJson("{\"format\":\"ae2-advanced-categories\",\"formatVersion\":999,\"domains\":{}}");
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static boolean rejectOversizeAndCorrupt() {
        try { CategoryScheme.fromJson("{bad"); return false; } catch (RuntimeException expected) { }
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < CategoryScheme.MAX_BYTES + 10; i++) huge.append('x');
        try { CategoryScheme.fromJson(huge.toString()); return false; } catch (IllegalArgumentException expected) { return true; }
    }

    private static boolean emptyScheme() {
        CategoryScheme scheme = CategoryScheme.fromGroup("Empty", new CategoryGroup("g", "Empty"));
        return CategoryScheme.fromJson(scheme.toJson()).itemCount() == 0;
    }

    private static String minimalScheme(String domain, int count) {
        JsonObject root = new JsonObject();
        root.addProperty("format", CategoryScheme.FORMAT);
        root.addProperty("formatVersion", CategoryScheme.FORMAT_VERSION);
        JsonObject domains = new JsonObject();
        JsonObject store = new JsonObject();
        JsonArray categories = new JsonArray();
        for (int i = 0; i < count; i++) {
            JsonObject category = new JsonObject();
            category.addProperty("id", "c" + i);
            category.addProperty("name", "C" + i);
            categories.add(category);
        }
        store.add("categories", categories);
        domains.add(domain, store);
        root.add("domains", domains);
        return root.toString();
    }

    private static boolean domainLimitBoundaries() {
        for (String domain : new String[]{"item", "fluid", "essentia"}) {
            for (int count : new int[]{4999, 5000, 5001}) {
                boolean accepted;
                try {
                    CategoryScheme.fromJson(minimalScheme(domain, count));
                    accepted = true;
                } catch (IllegalArgumentException expected) {
                    accepted = false;
                }
                if (accepted != (count <= CategoryScheme.MAX_CATEGORIES)) return false;
            }
        }
        CategoryGroup oversized = new CategoryGroup("g", "G");
        for (int i = 0; i <= CategoryScheme.MAX_CATEGORIES; i++) {
            oversized.getItem().addCategory("c" + i, "C" + i, null, 0);
        }
        try {
            CategoryScheme.fromGroup("too-many", oversized).toJson();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static boolean largeSchemeRoundtrip() {
        CategoryGroup group = new CategoryGroup("large", "Large");
        Category category = group.getItem().addCategory("large.items", "Large items", null, 0);
        for (int i = 0; i < 75000; i++) {
            category.addManualItem(new ItemKey("audit:long_item_registry_name_" + i, i, ""));
        }
        CategoryScheme source = CategoryScheme.fromGroup("large", group);
        String json = source.toJson();
        if (json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 4 * 1024 * 1024) {
            return false;
        }
        CategoryScheme decoded = CategoryScheme.fromJson(json);
        return decoded.itemCount() == 1
                && decoded.group.getItem().get("large.items").getManualItems().size() == 75000;
    }

    private static boolean invalidParentsRejected() {
        String duplicate = "{\"format\":\"ae2-advanced-categories\",\"formatVersion\":1,"
                + "\"domains\":{\"item\":{\"categories\":[{\"id\":\"a\",\"name\":\"A\"},"
                + "{\"id\":\"a\",\"name\":\"A2\"}]}}}";
        String cycle = "{\"format\":\"ae2-advanced-categories\",\"formatVersion\":1,"
                + "\"domains\":{\"fluid\":{\"categories\":[{\"id\":\"a\",\"name\":\"A\",\"parentId\":\"b\"},"
                + "{\"id\":\"b\",\"name\":\"B\",\"parentId\":\"a\"}]}}}";
        for (String json : new String[]{duplicate, cycle}) {
            try {
                CategoryScheme.fromJson(json);
                return false;
            } catch (IllegalArgumentException expected) {
                // rejected
            }
        }
        return true;
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError("FAIL: " + label);
        checks++; System.out.println("PASS: " + label);
    }
}
