package dev.gtnh.aecategories.core.scheme;

import dev.gtnh.aecategories.core.text.Text;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.gtnh.aecategories.core.category.Category;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryPersistence;
import dev.gtnh.aecategories.core.category.CategoryProfileData;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.GenericCategory;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.CategoryGroupPersistence;

import java.util.Map;

/** Independent .aecat portable classification scheme (UTF-8 JSON, format v1). */
public final class CategoryScheme {

    public static final String FORMAT = "ae2-advanced-categories";
    public static final int FORMAT_VERSION = 1;
    public static final int MAX_BYTES = 16 * 1024 * 1024;
    public static final int MAX_CATEGORIES = 5000;
    public static final int MAX_STRING = 4096;

    public String name = "";
    public String author = "";
    public String description = "";
    public String schemeVersion = "";
    public String targetModpack = "GTNH 2.9.x";
    public String targetMinecraftVersion = "1.7.10";
    public CategoryGroup group;
    public String sourceFile = "";
    public boolean builtin;
    public JsonObject optionalMetadata;

    public static CategoryScheme fromGroup(String name, CategoryGroup group) {
        CategoryScheme scheme = new CategoryScheme();
        scheme.name = name == null || name.trim().isEmpty() ? Text.tr("未命名方案") : name;
        scheme.group = group;
        return scheme;
    }

    public boolean isSupported() {
        return FORMAT.equals(FORMAT) && sourceFormatVersion == FORMAT_VERSION;
    }

    private int sourceFormatVersion = FORMAT_VERSION;

    public String toJson() {
        if (group == null) throw new IllegalArgumentException("group is required");
        checkCategoryCounts(group);
        JsonObject root = new JsonObject();
        root.addProperty("format", FORMAT);
        root.addProperty("formatVersion", FORMAT_VERSION);
        root.addProperty("name", safe(name));
        root.addProperty("author", safe(author));
        root.addProperty("description", safe(description));
        root.addProperty("schemeVersion", safe(schemeVersion));
        root.addProperty("createdWith", dev.gtnh.aecategories.AE2CategoriesA1.VERSION);
        root.addProperty("targetModpack", safe(targetModpack));
        root.addProperty("targetMinecraftVersion", safe(targetMinecraftVersion));
        JsonObject domains = new JsonObject();
        domains.add("item", new JsonParser().parse(CategoryPersistence.toJson(group.getItem())));
        domains.add("fluid", CategoryProfileData.storeToJson(CategoryDomain.FLUID, group.getFluid()));
        domains.add("essentia", CategoryProfileData.storeToJson(CategoryDomain.ESSENTIA, group.getEssentia()));
        root.add("domains", domains);
        if (optionalMetadata != null) root.add("optionalMetadata", optionalMetadata);
        String serialized = root.toString();
        int bytes = serialized.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        if (bytes > MAX_BYTES) {
            throw new IllegalArgumentException(Text.tr("方案文件过大: ") + bytes
                    + Text.tr(" 字节（上限 ") + MAX_BYTES + Text.tr(" 字节）"));
        }
        return serialized;
    }

    public static CategoryScheme fromJson(String json) {
        if (json == null) throw new IllegalArgumentException(Text.tr("方案文件为空"));
        int bytes = json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        if (bytes == 0) throw new IllegalArgumentException(Text.tr("方案文件为空"));
        if (bytes > MAX_BYTES) {
            throw new IllegalArgumentException(Text.tr("方案文件过大: ") + bytes
                    + Text.tr(" 字节（上限 ") + MAX_BYTES + Text.tr(" 字节）"));
        }
        JsonElement parsed = new JsonParser().parse(json);
        if (!parsed.isJsonObject()) throw new IllegalArgumentException("scheme root is not an object");
        JsonObject root = parsed.getAsJsonObject();
        if (!root.has("format") || !FORMAT.equals(root.get("format").getAsString())) {
            throw new IllegalArgumentException("unsupported scheme format");
        }
        CategoryScheme scheme = new CategoryScheme();
        scheme.sourceFormatVersion = root.has("formatVersion") ? root.get("formatVersion").getAsInt() : 0;
        if (scheme.sourceFormatVersion != FORMAT_VERSION) {
            throw new IllegalArgumentException("unsupported scheme formatVersion: " + scheme.sourceFormatVersion);
        }
        scheme.name = read(root, "name", Text.tr("未命名方案"));
        scheme.author = read(root, "author", "");
        scheme.description = read(root, "description", "");
        scheme.schemeVersion = read(root, "schemeVersion", "");
        scheme.targetModpack = read(root, "targetModpack", "");
        scheme.targetMinecraftVersion = read(root, "targetMinecraftVersion", "");
        scheme.optionalMetadata = root.has("optionalMetadata") && root.get("optionalMetadata").isJsonObject()
                ? root.getAsJsonObject("optionalMetadata") : null;
        if (!root.has("domains") || !root.get("domains").isJsonObject()) {
            throw new IllegalArgumentException("scheme domains missing");
        }
        JsonObject domains = root.getAsJsonObject("domains");
        if (domains.has("item")) {
            if (!domains.get("item").isJsonObject()) {
                throw new IllegalArgumentException("item domain is not an object");
            }
            CategoryGroupPersistence.validateStore(domains.getAsJsonObject("item"), "item", "item");
        }
        if (domains.has("fluid")) {
            if (!domains.get("fluid").isJsonObject()) {
                throw new IllegalArgumentException("fluid domain is not an object");
            }
            CategoryGroupPersistence.validateStore(domains.getAsJsonObject("fluid"), "fluid", "fluid");
        }
        if (domains.has("essentia")) {
            if (!domains.get("essentia").isJsonObject()) {
                throw new IllegalArgumentException("essentia domain is not an object");
            }
            CategoryGroupPersistence.validateStore(domains.getAsJsonObject("essentia"), "essentia", "essentia");
        }
        CategoryStore item = CategoryPersistence.fromJson(domains.has("item")
                ? domains.get("item").toString() : "{\"version\":2,\"categories\":[]}");
        if (item.getNormalCategories().size() > MAX_CATEGORIES) {
            throw new IllegalArgumentException("too many categories");
        }
        CategoryGroup group = new CategoryGroup("scheme", scheme.name, item);
        if (domains.has("fluid")) CategoryProfileData.readStore(domains.getAsJsonObject("fluid"),
                CategoryDomain.FLUID, group.getFluid());
        if (domains.has("essentia")) CategoryProfileData.readStore(domains.getAsJsonObject("essentia"),
                CategoryDomain.ESSENTIA, group.getEssentia());
        checkCategoryCounts(group);
        scheme.group = group;
        return scheme;
    }

    private static void checkCategoryCounts(CategoryGroup group) {
        if (group == null) return;
        if (group.getItem().getNormalCategories().size() > MAX_CATEGORIES) {
            throw new IllegalArgumentException(Text.tr("物品分类数量过多: ")
                    + group.getItem().getNormalCategories().size() + Text.tr("（上限 ") + MAX_CATEGORIES + "）");
        }
        if (group.getFluid().getCategories().size() > MAX_CATEGORIES) {
            throw new IllegalArgumentException(Text.tr("流体分类数量过多: ")
                    + group.getFluid().getCategories().size() + Text.tr("（上限 ") + MAX_CATEGORIES + "）");
        }
        if (group.getEssentia().getCategories().size() > MAX_CATEGORIES) {
            throw new IllegalArgumentException(Text.tr("源质分类数量过多: ")
                    + group.getEssentia().getCategories().size() + Text.tr("（上限 ") + MAX_CATEGORIES + "）");
        }
    }

    /** Build an independent group with a fresh group id and safe unique name. */
    public CategoryGroup createGroup(String newId, String newName) {
        if (group == null) throw new IllegalArgumentException("scheme not loaded");
        CategoryStore item = CategoryPersistence.fromJson(CategoryPersistence.toJson(group.getItem()));
        CategoryGroup out = new CategoryGroup(newId, newName, item);
        CategoryProfileData.readStore(CategoryProfileData.storeToJson(CategoryDomain.FLUID, group.getFluid()),
                CategoryDomain.FLUID, out.getFluid());
        CategoryProfileData.readStore(CategoryProfileData.storeToJson(CategoryDomain.ESSENTIA, group.getEssentia()),
                CategoryDomain.ESSENTIA, out.getEssentia());
        checkCategoryCounts(out);
        return out;
    }

    private static String read(JsonObject root, String field, String fallback) {
        if (!root.has(field) || !root.get(field).isJsonPrimitive()) return fallback;
        String value = root.get(field).getAsString();
        return value.length() > MAX_STRING ? value.substring(0, MAX_STRING) : value;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public int itemCount() { return group == null ? 0 : group.getItem().getNormalCategories().size(); }
    public int fluidCount() { return group == null ? 0 : group.getFluid().getCategories().size(); }
    public int essentiaCount() { return group == null ? 0 : group.getEssentia().getCategories().size(); }
    public int ruleCount() {
        int count = 0;
        if (group == null) return 0;
        for (Category c : group.getItem().getNormalCategories()) if (c.getRule() != null) count++;
        return count;
    }
    public int memberCount() {
        int count = 0;
        if (group == null) return 0;
        for (GenericCategory<?> c : group.getItem().getNormalCategories()) count += c.getManualItems().size();
        return count;
    }
    public int iconCount() {
        int count = 0;
        if (group == null) return 0;
        for (GenericCategory<?> c : group.getItem().getNormalCategories()) if (c.getIcon() != null) count++;
        for (GenericCategory<?> c : group.getFluid().getCategories()) if (c.getIcon() != null) count++;
        for (GenericCategory<?> c : group.getEssentia().getCategories()) if (c.getIcon() != null) count++;
        return count;
    }
}
