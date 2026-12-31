package dev.gtnh.aecategories.core.category;

import com.google.gson.JsonObject;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.CategoryGroupManager;
import dev.gtnh.aecategories.core.group.CategoryGroupPersistence;
import dev.gtnh.aecategories.core.group.TerminalGroupMap;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.CompressedStreamTools;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.Base64;

/** CAT-06 icon model, optional v4 serialization, snapshots, isolation and corruption tests. */
public final class Cat06IconTest {

    private static int checks;

    public static void main(String[] args) {
        check(identityAndIndependence(), "icon identity independent of members/rules");
        check(renameMoveFavoriteOrder(), "rename/move/order/favorite preserve icon");
        check(deepChildAndClear(), "deep child set/clear");
        check(undoRedoDeleteRestore(), "snapshot/delete restore icon");
        check(itemV4Compat(), "item v4 persistence backward compatible");
        check(fluidAndEssentiaIcons(), "fluid/essentia icon identity and persistence");
        check(profileDomains(), "three domain icons");
        check(groupIsolation(), "group/space icon isolation");
        check(corruptIcons(), "missing/corrupt icon safe fallback");
        check(nbtSafeCopy(), "NBT copy and sanitize");
        check(quantityIgnored(), "icon ignores stack quantity");
        check(unknownItemDegrade(), "unknown item resolves to empty");
        check(noAutoIcon(), "icon never inferred from first member");
        System.out.println("Cat06IconTest PASS: " + checks + " checks");
    }

    private static CategoryIcon icon(String registry, int meta) {
        return new CategoryIcon(registry, meta, null);
    }

    private static boolean identityAndIndependence() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        CategoryIcon i = icon("test:icon", 1);
        a.setIcon(i);
        a.addManualItem(new ItemKey("test:item", 0, ""));
        a.addExcludedItem(new ItemKey("test:item", 1, ""));
        a.setRule(Rules.displayContains("anything"));
        boolean independent = i.equals(a.getIcon());
        a.removeManualItem(new ItemKey("test:item", 0, ""));
        return independent && i.equals(a.getIcon());
    }

    private static boolean renameMoveFavoriteOrder() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        Category b = store.addCategory("b", "B", null, 1);
        CategoryIcon i = icon("test:icon", 2);
        a.setIcon(i);
        a.setName("Renamed");
        store.moveCategory("a", "b");
        a.setOrder(5);
        a.setFavorite(true);
        a.setFavoriteOrder(3);
        return i.equals(a.getIcon()) && store.get("a").getParentId().equals("b");
    }

    private static boolean deepChildAndClear() {
        CategoryStore store = new CategoryStore();
        store.addCategory("root", "Root", null, 0);
        store.addCategory("mid", "Mid", "root", 0);
        Category leaf = store.addCategory("leaf", "Leaf", "mid", 0);
        CategoryIcon i = icon("test:icon", 3);
        leaf.setIcon(i);
        boolean set = i.equals(store.get("leaf").getIcon());
        leaf.setIcon(null);
        return set && store.get("leaf").getIcon() == null;
    }

    private static boolean undoRedoDeleteRestore() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        CategoryIcon i = icon("test:icon", 4);
        a.setIcon(i);
        CategoryStore.Snapshot before = store.snapshot();
        store.removeCategory("a");
        boolean removed = !store.hasCategory("a");
        store.restore(before);
        return removed && store.hasCategory("a") && i.equals(store.get("a").getIcon());
    }

    private static boolean itemV4Compat() {
        CategoryStore store = new CategoryStore();
        store.addCategory("a", "A", null, 0).setIcon(icon("test:item-icon", 7));
        String json = CategoryPersistence.toJson(store);
        CategoryStore restored = CategoryPersistence.fromJson(json);
        boolean roundtrip = icon("test:item-icon", 7).equals(restored.get("a").getIcon());
        String v1 = "{\"version\":1,\"categories\":[{\"id\":\"old\",\"name\":\"Old\",\"order\":0}]}";
        CategoryStore old = CategoryPersistence.fromJson(v1);
        return roundtrip && old.hasCategory("old") && old.get("old").getIcon() == null;
    }

    private static boolean fluidAndEssentiaIcons() {
        CategoryStore store = new CategoryStore();
        store.addCategory("f", "Fluid", null, 0).setIcon(CategoryIcon.fromFluid("water"));
        store.addCategory("e", "Essentia", null, 0).setIcon(CategoryIcon.fromEssentia("ignis"));
        String json = CategoryPersistence.toJson(store);
        CategoryStore restored = CategoryPersistence.fromJson(json);
        return CategoryIcon.fromFluid("water").equals(restored.get("f").getIcon())
                && CategoryIcon.fromEssentia("ignis").equals(restored.get("e").getIcon())
                && restored.get("f").getIcon().isFluid()
                && restored.get("e").getIcon().isEssentia()
                && json.contains("\"kind\":\"fluid\"")
                && json.contains("\"kind\":\"essentia\"");
    }

    private static boolean profileDomains() {
        CategoryProfileData data = new CategoryProfileData();
        data.item.addCategory("i", "I", null, 0).setIcon(icon("test:i", 1));
        data.fluid.addCategory("f", "F", null, 0).setIcon(icon("test:f", 2));
        data.essentia.addCategory("e", "E", null, 0).setIcon(icon("test:e", 3));
        CategoryProfileData restored = CategoryProfileData.fromJson(data.toJson());
        return icon("test:i", 1).equals(restored.item.get("i").getIcon())
                && icon("test:f", 2).equals(restored.fluid.get("f").getIcon())
                && icon("test:e", 3).equals(restored.essentia.get("e").getIcon());
    }

    private static boolean groupIsolation() {
        CategoryGroupManager groups = new CategoryGroupManager();
        CategoryGroup g1 = new CategoryGroup("g1", "One");
        CategoryGroup g2 = new CategoryGroup("g2", "Two");
        g1.getItem().addCategory("a", "A", null, 0).setIcon(icon("test:g1", 1));
        g2.getItem().addCategory("a", "A", null, 0).setIcon(icon("test:g2", 2));
        groups.addGroup(g1);
        groups.addGroup(g2);
        CategoryGroupPersistence.Loaded loaded = CategoryGroupPersistence.fromJson(
                CategoryGroupPersistence.toJson(groups, new TerminalGroupMap()));
        return icon("test:g1", 1).equals(loaded.groups.get("g1").getItem().get("a").getIcon())
                && icon("test:g2", 2).equals(loaded.groups.get("g2").getItem().get("a").getIcon());
    }

    private static boolean corruptIcons() {
        String[] bad = new String[]{
                "{\"version\":2,\"categories\":[{\"id\":\"a\",\"name\":\"A\",\"icon\":\"bad\"}]}",
                "{\"version\":2,\"categories\":[{\"id\":\"b\",\"name\":\"B\",\"icon\":{\"metadata\":\"x\"}}]}",
                "{\"version\":2,\"categories\":[{\"id\":\"c\",\"name\":\"C\",\"icon\":{\"registry\":\"test:ok\",\"metadata\":3,\"nbt\":\"not-base64\"}}]}"
        };
        CategoryStore a = CategoryPersistence.fromJson(bad[0]);
        CategoryStore b = CategoryPersistence.fromJson(bad[1]);
        CategoryStore c = CategoryPersistence.fromJson(bad[2]);
        return a.hasCategory("a") && a.get("a").getIcon() == null
                && b.hasCategory("b") && b.get("b").getIcon() == null
                && c.hasCategory("c") && icon("test:ok", 3).equals(c.get("c").getIcon());
    }

    private static boolean nbtSafeCopy() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("display", "Value");
        NBTTagCompound items = new NBTTagCompound();
        items.setString("secret", "inventory");
        tag.setTag("Items", items);
        CategoryIcon.sanitize(tag);
        return "Value".equals(tag.getString("display")) && !tag.hasKey("Items");
    }

    private static String encode(NBTTagCompound tag) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            CompressedStreamTools.write(tag, new DataOutputStream(out));
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static NBTTagCompound decode(String value) {
        try {
            return CompressedStreamTools.readCompressed(new java.io.ByteArrayInputStream(Base64.getDecoder().decode(value)));
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean quantityIgnored() {
        CategoryIcon a = icon("test:qty", 0);
        JsonObject json = a.toJson();
        return !json.has("count") && !json.has("stackSize") && a.equals(icon("test:qty", 0));
    }

    private static boolean unknownItemDegrade() {
        CategoryIcon unknown = icon("missing:item", 0);
        return unknown.toStack() == null;
    }

    private static boolean noAutoIcon() {
        CategoryStore store = new CategoryStore();
        Category a = store.addCategory("a", "A", null, 0);
        a.addManualItem(new ItemKey("test:item", 0, ""));
        return a.getIcon() == null;
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("FAIL: " + label);
        }
        checks++;
        System.out.println("PASS: " + label);
    }
}
