package dev.gtnh.aecategories.core.group;

import dev.gtnh.aecategories.core.text.Text;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryPersistence;
import dev.gtnh.aecategories.core.category.CategoryProfileData;
import dev.gtnh.aecategories.core.category.CategoryStore;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** JSON v4: groups, isolated domain trees, physical memory and wireless memory. */
public final class CategoryGroupPersistence {

    public static final int VERSION = 4;
    public static final int MAX_CATEGORY_DEPTH = 512;

    private CategoryGroupPersistence() {
    }

    public static String toJson(CategoryGroupManager groups, TerminalGroupMap terminals) {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        root.addProperty("defaultGroupId", groups.getDefaultGroupId());
        JsonArray array = new JsonArray();
        for (CategoryGroup group : groups.getGroups()) {
            JsonObject node = new JsonObject();
            node.addProperty("id", group.getId());
            node.addProperty("name", group.getName());
            node.add("item", new JsonParser().parse(CategoryPersistence.toJson(group.getItem())));
            node.add("fluid", CategoryProfileData.storeToJson(CategoryDomain.FLUID, group.getFluid()));
            node.add("essentia", CategoryProfileData.storeToJson(CategoryDomain.ESSENTIA, group.getEssentia()));
            array.add(node);
        }
        root.add("groups", array);
        JsonArray physical = new JsonArray();
        for (Map.Entry<TerminalKey, String> entry : terminals.snapshot().entrySet()) {
            JsonObject node = new JsonObject();
            node.addProperty("dimension", entry.getKey().getDimension());
            node.addProperty("x", entry.getKey().getX());
            node.addProperty("y", entry.getKey().getY());
            node.addProperty("z", entry.getKey().getZ());
            node.addProperty("side", entry.getKey().getSide());
            node.addProperty("partType", entry.getKey().getPartType());
            node.addProperty("groupId", entry.getValue());
            physical.add(node);
        }
        root.add("physical", physical);
        if (terminals.getWirelessLastGroupId() != null) {
            root.addProperty("wirelessLastGroupId", terminals.getWirelessLastGroupId());
        }
        return root.toString();
    }

    /**
     * Strict current-format validation. The reader below is intentionally
     * backward-compatible and may repair old data; a live v4 document must
     * pass this check first or the caller must keep the original file.
     */
    public static void validateV4(JsonObject root) {
        if (root == null || !root.has("groups") || !root.get("groups").isJsonArray()) {
            throw new IllegalArgumentException(Text.tr("缺少 groups 数组"));
        }
        JsonArray groups = root.getAsJsonArray("groups");
        if (groups.size() == 0) throw new IllegalArgumentException(Text.tr("groups 不能为空"));
        Set<String> groupIds = new HashSet<String>();
        for (int groupIndex = 0; groupIndex < groups.size(); groupIndex++) {
            JsonElement element = groups.get(groupIndex);
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException(Text.tr("第 ") + (groupIndex + 1) + Text.tr(" 个分类组不是对象"));
            }
            JsonObject group = element.getAsJsonObject();
            String id = requiredString(group, "id", Text.tr("分类组 #") + (groupIndex + 1));
            requiredString(group, "name", Text.tr("分类组 #") + (groupIndex + 1));
            if (!groupIds.add(id)) {
                throw new IllegalArgumentException(Text.tr("分类组 ID 重复: ") + id);
            }
            validateDomain(group, "item", id);
            validateDomain(group, "fluid", id);
            validateDomain(group, "essentia", id);
        }
    }

    private static void validateDomain(JsonObject group, String domain, String groupId) {
        if (!group.has(domain) || !group.get(domain).isJsonObject()) {
            throw new IllegalArgumentException(Text.tr("分类组 ") + groupId + Text.tr(" 缺少 ") + domain + Text.tr(" 对象"));
        }
        validateStore(group.getAsJsonObject(domain), domain, Text.tr("分类组 ") + groupId + Text.tr(" 的 ") + domain);
    }

    /** Validate one item/fluid/essentia store before a scheme decoder may repair it. */
    public static void validateStore(JsonObject object, String domain, String context) {
        if (!object.has("categories") || !object.get("categories").isJsonArray()) {
            throw new IllegalArgumentException(context + Text.tr(" 缺少 categories 数组"));
        }
        JsonArray categories = object.getAsJsonArray("categories");
        Set<String> ids = new HashSet<String>();
        Map<String, String> parents = new java.util.LinkedHashMap<String, String>();
        for (int categoryIndex = 0; categoryIndex < categories.size(); categoryIndex++) {
            JsonElement element = categories.get(categoryIndex);
            String where = context + Text.tr(" 分类 #") + (categoryIndex + 1);
            if (!element.isJsonObject()) throw new IllegalArgumentException(where + Text.tr(" 不是对象"));
            JsonObject category = element.getAsJsonObject();
            String id = requiredString(category, "id", where);
            requiredString(category, "name", where);
            if (!ids.add(id)) throw new IllegalArgumentException(where + Text.tr(" 的 id 重复: ") + id);
            if (category.has("parentId") && !category.get("parentId").isJsonNull()) {
                String parent = requiredString(category, "parentId", where);
                parents.put(id, parent);
            }
            validateMembers(category, "manual", domain, where);
            validateMembers(category, "excluded", domain, where);
            if (category.has("rule") && !category.get("rule").isJsonObject()) {
                throw new IllegalArgumentException(where + Text.tr(" 的 rule 不是对象"));
            }
        }
        for (Map.Entry<String, String> entry : parents.entrySet()) {
            if (!ids.contains(entry.getValue())) {
                throw new IllegalArgumentException(context
                        + Text.tr(" 分类 ") + entry.getKey() + Text.tr(" 引用了不存在的父分类: ") + entry.getValue());
            }
            Set<String> seen = new HashSet<String>();
            String cursor = entry.getKey();
            int depth = 0;
            while (cursor != null) {
                if (!seen.add(cursor)) {
                    throw new IllegalArgumentException(context
                            + Text.tr(" 存在循环父子关系: ") + entry.getKey());
                }
                if (++depth > MAX_CATEGORY_DEPTH) {
                    throw new IllegalArgumentException(context
                            + Text.tr(" 的分类嵌套过深: ") + entry.getKey() + Text.tr("（上限 ") + MAX_CATEGORY_DEPTH + "）");
                }
                cursor = parents.get(cursor);
            }
        }
    }

    private static void validateMembers(JsonObject category, String field, String domain, String where) {
        if (!category.has(field)) return;
        if (!category.get(field).isJsonArray()) {
            throw new IllegalArgumentException(where + Text.tr(" 的 ") + field + Text.tr(" 不是数组"));
        }
        for (JsonElement element : category.getAsJsonArray(field)) {
            if (!element.isJsonObject()) throw new IllegalArgumentException(where + Text.tr(" 的 ") + field + Text.tr(" 包含非对象"));
            JsonObject member = element.getAsJsonObject();
            if (member.has("domain") && !member.get("domain").isJsonPrimitive()) {
                throw new IllegalArgumentException(where + Text.tr(" 的 ") + field + Text.tr(" domain 无效"));
            }
            if (member.has("domain") && !domain.equals(member.get("domain").getAsString())) {
                throw new IllegalArgumentException(where + Text.tr(" 的 ") + field + Text.tr(" 域不匹配: ") + domain);
            }
            String required = "item".equals(domain) ? "registry"
                    : "fluid".equals(domain) ? "fluid" : "aspect";
            if (!member.has(required) || !member.get(required).isJsonPrimitive()) {
                throw new IllegalArgumentException(where + Text.tr(" 的 ") + field + Text.tr(" 缺少 ") + required);
            }
        }
    }

    private static String requiredString(JsonObject object, String field, String where) {
        if (!object.has(field) || !object.get(field).isJsonPrimitive()
                || !object.get(field).getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(where + Text.tr(" 缺少字符串字段: ") + field);
        }
        String value = object.get(field).getAsString();
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(where + Text.tr(" 的 ") + field + Text.tr(" 为空"));
        }
        return value;
    }

    public static Loaded fromJson(String json) {
        JsonObject root = new JsonParser().parse(json).getAsJsonObject();
        int version = root.has("version") ? root.get("version").getAsInt() : 0;
        if (version != VERSION) throw new IllegalArgumentException("unsupported group data version: " + version);
        CategoryGroupManager groups = new CategoryGroupManager();
        groups.clearForLoad();
        JsonArray array = root.has("groups") ? root.getAsJsonArray("groups") : new JsonArray();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) continue;
            JsonObject node = element.getAsJsonObject();
            if (!node.has("id") || !node.has("name")) continue;
            CategoryGroup group;
            if (node.has("item") && node.get("item").isJsonObject()) {
                CategoryStore item = CategoryPersistence.fromJson(node.get("item").toString());
                group = new CategoryGroup(node.get("id").getAsString(),
                        node.get("name").getAsString(), item);
            } else {
                group = new CategoryGroup(node.get("id").getAsString(),
                        node.get("name").getAsString());
            }
            if (node.has("fluid") && node.get("fluid").isJsonObject()) {
                CategoryProfileData.readStore(node.getAsJsonObject("fluid"),
                        CategoryDomain.FLUID, group.getFluid());
            }
            if (node.has("essentia") && node.get("essentia").isJsonObject()) {
                CategoryProfileData.readStore(node.getAsJsonObject("essentia"),
                        CategoryDomain.ESSENTIA, group.getEssentia());
            }
            groups.addGroup(group);
        }
        String defaultId = root.has("defaultGroupId") ? root.get("defaultGroupId").getAsString() : null;
        if (defaultId != null && groups.get(defaultId) != null) groups.setDefaultGroupId(defaultId);
        else groups.getDefault();
        TerminalGroupMap terminals = new TerminalGroupMap();
        JsonArray physical = root.has("physical") ? root.getAsJsonArray("physical") : new JsonArray();
        for (JsonElement element : physical) {
            if (!element.isJsonObject()) continue;
            JsonObject node = element.getAsJsonObject();
            if (!node.has("dimension") || !node.has("x") || !node.has("y") || !node.has("z")
                    || !node.has("side") || !node.has("partType") || !node.has("groupId")) continue;
            TerminalKey key = new TerminalKey(node.get("dimension").getAsInt(),
                    node.get("x").getAsInt(), node.get("y").getAsInt(), node.get("z").getAsInt(),
                    node.get("side").getAsString(), node.get("partType").getAsString());
            String groupId = node.get("groupId").getAsString();
            if (groups.get(groupId) != null) terminals.put(key, groupId);
        }
        if (root.has("wirelessLastGroupId")
                && groups.get(root.get("wirelessLastGroupId").getAsString()) != null) {
            terminals.setWirelessLastGroupId(root.get("wirelessLastGroupId").getAsString());
        }
        return new Loaded(groups, terminals);
    }

    public static final class Loaded {
        public final CategoryGroupManager groups;
        public final TerminalGroupMap terminals;
        public Loaded(CategoryGroupManager groups, TerminalGroupMap terminals) {
            this.groups = groups;
            this.terminals = terminals;
        }
    }
}
