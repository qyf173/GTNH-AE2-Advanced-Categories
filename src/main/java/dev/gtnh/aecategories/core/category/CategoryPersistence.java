package dev.gtnh.aecategories.core.category;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Versioned JSON persistence for the category model.
 *
 * <p>Load errors never propagate as crashes. A corrupt file is quarantined and
 * an empty store is returned.</p>
 */
public final class CategoryPersistence {

    public static final int VERSION = 2;
    public static final String FILE_NAME = "categories.json";

    private CategoryPersistence() {
    }

    public static String toJson(CategoryStore store) {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        JsonArray categories = new JsonArray();
        for (Category category : store.getNormalCategories()) {
            JsonObject object = new JsonObject();
            object.addProperty("id", category.getId());
            object.addProperty("name", category.getName());
            if (category.getParentId() != null) {
                object.addProperty("parentId", category.getParentId());
            }
            object.addProperty("order", category.getOrder());
            object.addProperty("favorite", category.isFavorite());
            object.addProperty("favoriteOrder", category.getFavoriteOrder());
            object.add("manual", itemsToJson(category.getManualItems()));
            object.add("excluded", itemsToJson(category.getExcludedItems()));
            if (category.getRule() != null) {
                object.add("rule", ruleToJson(category.getRule()));
            }
            if (category.getIcon() != null) {
                object.add("icon", category.getIcon().toJson());
            }
            categories.add(object);
        }
        root.add("categories", categories);
        return root.toString();
    }

    public static CategoryStore fromJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new CategoryStore();
        }
        JsonParser parser = new JsonParser();
        JsonElement parsed = parser.parse(json);
        if (!parsed.isJsonObject()) {
            throw new IllegalArgumentException("root is not a JSON object");
        }
        JsonObject root = parsed.getAsJsonObject();
        int version = root.has("version") ? root.get("version").getAsInt() : 1;
        if (version > VERSION || version < 1) {
            throw new IllegalArgumentException("unsupported category data version: " + version);
        }
        CategoryStore store = new CategoryStore();
        if (!root.has("categories") || !root.get("categories").isJsonArray()) {
            return store;
        }
        List<PendingCategory> pending = new ArrayList<PendingCategory>();
        JsonArray categories = root.getAsJsonArray("categories");
        for (JsonElement element : categories) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject object = element.getAsJsonObject();
            if (!object.has("id") || !object.has("name")) {
                continue;
            }
            PendingCategory category = new PendingCategory();
            category.id = object.get("id").getAsString();
            category.name = object.get("name").getAsString();
            category.parentId = object.has("parentId") ? object.get("parentId").getAsString() : null;
            category.order = object.has("order") ? object.get("order").getAsInt() : 0;
            category.favorite = object.has("favorite") && object.get("favorite").getAsBoolean();
            category.favoriteOrder = object.has("favoriteOrder") ? object.get("favoriteOrder").getAsInt() : 0;
            readItems(object, "manual", category.manual);
            // v1 has no excluded field. An absent field is an empty exclusion
            // set, which preserves the old manual-or-rule behavior.
            readItems(object, "excluded", category.excluded);
            if (object.has("rule")) {
                category.rule = ruleFromJson(object.get("rule"));
            }
            if (object.has("icon")) {
                category.icon = CategoryIcon.fromJson(object.get("icon"));
            }
            pending.add(category);
        }

        // First insert all nodes without parents, then resolve parent links.
        for (PendingCategory pendingCategory : pending) {
            if (store.hasCategory(pendingCategory.id)) {
                continue;
            }
            Category created = store.addCategory(pendingCategory.id, pendingCategory.name, null,
                    pendingCategory.order);
            created.setRule(pendingCategory.rule);
            created.setFavorite(pendingCategory.favorite);
            created.setFavoriteOrder(pendingCategory.favoriteOrder);
            created.setIcon(pendingCategory.icon);
            for (ItemKey key : pendingCategory.manual) {
                created.addManualItem(key);
            }
            for (ItemKey key : pendingCategory.excluded) {
                created.addExcludedItem(key);
            }
        }
        for (PendingCategory pendingCategory : pending) {
            if (pendingCategory.parentId == null) {
                continue;
            }
            if (!store.hasCategory(pendingCategory.parentId) || !store.hasCategory(pendingCategory.id)) {
                continue;
            }
            try {
                store.moveCategory(pendingCategory.id, pendingCategory.parentId);
            } catch (IllegalArgumentException ignored) {
                // Broken/cyclic parent links are dropped instead of crashing.
            }
        }
        return store;
    }

    public static LoadResult load(File file) {
        if (file == null) {
            return new LoadResult(new CategoryStore(), false, null, "null file");
        }
        if (!file.exists()) {
            return new LoadResult(new CategoryStore(), false, null, null);
        }
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            String json = new String(bytes, StandardCharsets.UTF_8);
            return new LoadResult(fromJson(json), false, null, null);
        } catch (Throwable error) {
            File quarantine = quarantine(file);
            return new LoadResult(new CategoryStore(), true, quarantine,
                    error.getClass().getSimpleName() + ": " + error.getMessage());
        }
    }

    public static void save(File file, CategoryStore store) throws IOException {
        if (file == null || store == null) {
            throw new IllegalArgumentException("file/store must not be null");
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("cannot create category directory: " + parent);
        }
        File temporary = new File(file.getAbsolutePath() + ".tmp");
        Files.write(temporary.toPath(), toJson(store).getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailure) {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static File fileForContext(File gameDirectory, String contextKey) {
        if (gameDirectory == null) {
            throw new IllegalArgumentException("gameDirectory must not be null");
        }
        String safe = contextKey == null ? "default" : contextKey.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.isEmpty() || ".".equals(safe) || "..".equals(safe)) {
            safe = "default";
        }
        return new File(new File(new File(gameDirectory, "config"), "aecategories"),
                safe + File.separator + FILE_NAME);
    }

    private static File quarantine(File file) {
        File quarantine = new File(file.getAbsolutePath() + ".corrupt-" + System.currentTimeMillis());
        try {
            if (!file.renameTo(quarantine)) {
                Files.copy(file.toPath(), quarantine.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Throwable ignored) {
            // The load result remains safe even if quarantine itself fails.
        }
        return quarantine;
    }

    private static JsonArray itemsToJson(Set<ItemKey> items) {
        JsonArray array = new JsonArray();
        for (ItemKey key : items) {
            JsonObject item = new JsonObject();
            item.addProperty("registry", key.getRegistryName());
            item.addProperty("metadata", key.getMetadata());
            item.addProperty("nbt", key.getNbtFingerprint());
            array.add(item);
        }
        return array;
    }

    private static void readItems(JsonObject object, String field, Set<ItemKey> target) {
        if (!object.has(field) || !object.get(field).isJsonArray()) {
            return;
        }
        for (JsonElement element : object.getAsJsonArray(field)) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject itemObject = element.getAsJsonObject();
            if (!itemObject.has("registry")) {
                continue;
            }
            target.add(new ItemKey(
                    itemObject.get("registry").getAsString(),
                    itemObject.has("metadata") ? itemObject.get("metadata").getAsInt() : 0,
                    itemObject.has("nbt") ? itemObject.get("nbt").getAsString() : ""));
        }
    }

    private static JsonObject ruleToJson(RuleNode rule) {
        JsonObject object = new JsonObject();
        if (rule instanceof Rules.All) {
            object.addProperty("type", "and");
            object.add("children", childrenToJson(((Rules.All) rule).getChildren()));
        } else if (rule instanceof Rules.Any) {
            object.addProperty("type", "or");
            object.add("children", childrenToJson(((Rules.Any) rule).getChildren()));
        } else if (rule instanceof Rules.Not) {
            object.addProperty("type", "not");
            object.add("child", ruleToJson(((Rules.Not) rule).getChild()));
        } else if (rule instanceof Rules.Leaf) {
            Rules.Leaf leaf = (Rules.Leaf) rule;
            object.addProperty("type", "leaf");
            object.addProperty("leafType", leaf.getType().name());
            object.addProperty("text", leaf.getText());
            if (leaf.getType() == Rules.LeafType.METADATA) {
                object.addProperty("number", leaf.getNumber());
            }
            if (!leaf.getFields().isEmpty()) {
                JsonObject fields = new JsonObject();
                for (Map.Entry<String, String> entry : leaf.getFields().entrySet()) {
                    fields.addProperty(entry.getKey(), entry.getValue());
                }
                object.add("fields", fields);
            }
        } else {
            throw new IllegalArgumentException("unknown rule node: " + rule.getClass());
        }
        return object;
    }

    private static JsonArray childrenToJson(List<RuleNode> children) {
        JsonArray array = new JsonArray();
        for (RuleNode child : children) {
            array.add(ruleToJson(child));
        }
        return array;
    }

    private static RuleNode ruleFromJson(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            throw new IllegalArgumentException("rule is not an object");
        }
        JsonObject object = element.getAsJsonObject();
        String type = object.has("type") ? object.get("type").getAsString() : "";
        if ("and".equals(type)) {
            List<RuleNode> children = new ArrayList<RuleNode>();
            for (JsonElement child : object.getAsJsonArray("children")) {
                children.add(ruleFromJson(child));
            }
            return new Rules.All(children);
        }
        if ("or".equals(type)) {
            List<RuleNode> children = new ArrayList<RuleNode>();
            for (JsonElement child : object.getAsJsonArray("children")) {
                children.add(ruleFromJson(child));
            }
            return new Rules.Any(children);
        }
        if ("not".equals(type)) {
            return new Rules.Not(ruleFromJson(object.get("child")));
        }
        if ("leaf".equals(type)) {
            Rules.LeafType leafType = Rules.LeafType.valueOf(object.get("leafType").getAsString());
            String text = object.has("text") ? object.get("text").getAsString() : "";
            int number = object.has("number") ? object.get("number").getAsInt() : 0;
            Map<String, String> fields = new LinkedHashMap<String, String>();
            if (object.has("fields") && object.get("fields").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("fields").entrySet()) {
                    fields.put(entry.getKey(), entry.getValue().getAsString());
                }
            }
            return new Rules.Leaf(leafType, text, number, fields);
        }
        throw new IllegalArgumentException("unknown rule type: " + type);
    }

    private static final class PendingCategory {
        String id;
        String name;
        String parentId;
        int order;
        boolean favorite;
        int favoriteOrder;
        final Set<ItemKey> manual = new LinkedHashSet<ItemKey>();
        final Set<ItemKey> excluded = new LinkedHashSet<ItemKey>();
        RuleNode rule;
        CategoryIcon icon;
    }

    public static final class LoadResult {
        public final CategoryStore store;
        public final boolean recoveredFromCorruption;
        public final File quarantinedFile;
        public final String error;

        private LoadResult(CategoryStore store, boolean recoveredFromCorruption,
                File quarantinedFile, String error) {
            this.store = store;
            this.recoveredFromCorruption = recoveredFromCorruption;
            this.quarantinedFile = quarantinedFile;
            this.error = error;
        }
    }
}
