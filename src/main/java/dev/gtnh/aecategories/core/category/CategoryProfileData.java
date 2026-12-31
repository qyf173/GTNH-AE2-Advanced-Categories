package dev.gtnh.aecategories.core.category;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Domain-isolated profile payload. The existing item-only JSON v2 remains
 * readable; v3 wraps the three stores without sharing identity sets.
 */
public final class CategoryProfileData {

    public static final int VERSION = 3;

    public final GenericCategoryStore<ItemKey> item = new GenericCategoryStore<ItemKey>();
    public final GenericCategoryStore<FluidKey> fluid = new GenericCategoryStore<FluidKey>();
    public final GenericCategoryStore<EssentiaKey> essentia = new GenericCategoryStore<EssentiaKey>();

    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        JsonObject domains = new JsonObject();
        domains.add("item", storeToJson(CategoryDomain.ITEM, item));
        domains.add("fluid", storeToJson(CategoryDomain.FLUID, fluid));
        domains.add("essentia", storeToJson(CategoryDomain.ESSENTIA, essentia));
        root.add("domains", domains);
        return root.toString();
    }

    public static CategoryProfileData fromJson(String json) {
        if (json == null || json.trim().isEmpty()) return new CategoryProfileData();
        JsonObject root = new JsonParser().parse(json).getAsJsonObject();
        int version = root.has("version") ? root.get("version").getAsInt() : 1;
        if (version > VERSION || version < 1) {
            throw new IllegalArgumentException("unsupported category profile version: " + version);
        }
        CategoryProfileData data = new CategoryProfileData();
        if (version < 3) {
            // v1/v2 are item-only. Never duplicate them into fluid/essentia.
            readStore(root, CategoryDomain.ITEM, data.item);
        } else if (root.has("domains") && root.get("domains").isJsonObject()) {
            JsonObject domains = root.getAsJsonObject("domains");
            readDomain(domains, CategoryDomain.ITEM, data.item);
            readDomain(domains, CategoryDomain.FLUID, data.fluid);
            readDomain(domains, CategoryDomain.ESSENTIA, data.essentia);
        }
        return data;
    }

    private static <K extends CategoryKey> void readDomain(JsonObject domains,
            CategoryDomain domain, GenericCategoryStore<K> store) {
        if (domains.has(domain.id) && domains.get(domain.id).isJsonObject()) {
            readStore(domains.getAsJsonObject(domain.id), domain, store);
        }
    }

    public static <K extends CategoryKey> JsonObject storeToJson(CategoryDomain domain,
            GenericCategoryStore<K> store) {
        JsonObject object = new JsonObject();
        JsonArray categories = new JsonArray();
        for (GenericCategory<K> category : store.getCategories()) {
            JsonObject node = new JsonObject();
            node.addProperty("id", category.getId());
            node.addProperty("name", category.getName());
            if (category.getParentId() != null) node.addProperty("parentId", category.getParentId());
            node.addProperty("order", category.getOrder());
            node.addProperty("favorite", category.isFavorite());
            node.addProperty("favoriteOrder", category.getFavoriteOrder());
            node.add("manual", keysToJson(category.getManualItems()));
            node.add("excluded", keysToJson(category.getExcludedItems()));
            if (category.getIcon() != null) node.add("icon", category.getIcon().toJson());
            categories.add(node);
        }
        object.add("categories", categories);
        return object;
    }

    private static JsonArray keysToJson(Set<? extends CategoryKey> keys) {
        JsonArray array = new JsonArray();
        for (CategoryKey key : keys) {
            JsonObject item = new JsonObject();
            item.addProperty("domain", key.domain());
            if (key instanceof ItemKey) {
                ItemKey itemKey = (ItemKey) key;
                item.addProperty("registry", itemKey.getRegistryName());
                item.addProperty("metadata", itemKey.getMetadata());
                item.addProperty("nbt", itemKey.getNbtFingerprint());
            } else if (key instanceof FluidKey) {
                FluidKey fluidKey = (FluidKey) key;
                item.addProperty("fluid", fluidKey.getFluidName());
                item.addProperty("nbt", fluidKey.getNbtFingerprint());
            } else if (key instanceof EssentiaKey) {
                item.addProperty("aspect", ((EssentiaKey) key).getAspectTag());
            } else {
                item.addProperty("canonical", key.canonical());
            }
            array.add(item);
        }
        return array;
    }

    public static <K extends CategoryKey> void readStore(JsonObject root,
            CategoryDomain domain, GenericCategoryStore<K> store) {
        if (!root.has("categories") || !root.get("categories").isJsonArray()) return;
        List<JsonObject> pending = new ArrayList<JsonObject>();
        for (JsonElement element : root.getAsJsonArray("categories")) {
            if (element.isJsonObject()) pending.add(element.getAsJsonObject());
        }
        for (JsonObject node : pending) {
            String id = node.get("id").getAsString();
            String name = node.get("name").getAsString();
            String parent = node.has("parentId") ? node.get("parentId").getAsString() : null;
            int order = node.has("order") ? node.get("order").getAsInt() : 0;
            GenericCategory<K> category = store.addCategory(id, name, null, order);
            if (node.has("favorite")) category.setFavorite(node.get("favorite").getAsBoolean());
            if (node.has("favoriteOrder")) category.setFavoriteOrder(node.get("favoriteOrder").getAsInt());
            if (node.has("icon")) category.setIcon(CategoryIcon.fromJson(node.get("icon")));
            if (parent != null) category.setParentIdInternal(parent);
            readKeys(node, "manual", domain, category, true);
            readKeys(node, "excluded", domain, category, false);
        }
        // Repair parent links after all nodes exist.
        for (JsonObject node : pending) {
            if (!node.has("parentId")) continue;
            GenericCategory<K> category = store.get(node.get("id").getAsString());
            String parent = node.get("parentId").getAsString();
            if (category != null && store.get(parent) != null) {
                category.setParentIdInternal(parent);
            } else if (category != null) {
                category.setParentIdInternal(null);
            }
        }
        for (GenericCategory<K> category : store.getCategories()) {
            Set<String> seen = new LinkedHashSet<String>();
            String cursor = category.getId();
            while (cursor != null) {
                if (!seen.add(cursor)) {
                    category.setParentIdInternal(null);
                    break;
                }
                GenericCategory<K> node = store.get(cursor);
                cursor = node == null ? null : node.getParentId();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <K extends CategoryKey> void readKeys(JsonObject node, String field,
            CategoryDomain domain, GenericCategory<K> category, boolean manual) {
        if (!node.has(field) || !node.get(field).isJsonArray()) return;
        for (JsonElement element : node.getAsJsonArray(field)) {
            if (!element.isJsonObject()) continue;
            JsonObject object = element.getAsJsonObject();
            if (object.has("domain") && !domain.id.equals(object.get("domain").getAsString())) {
                throw new IllegalArgumentException("Mismatched category member domain: " + domain.id);
            }
            CategoryKey key;
            if (domain == CategoryDomain.ITEM) {
                key = new ItemKey(object.get("registry").getAsString(),
                        object.has("metadata") ? object.get("metadata").getAsInt() : 0,
                        object.has("nbt") ? object.get("nbt").getAsString() : "");
            } else if (domain == CategoryDomain.FLUID) {
                key = new FluidKey(object.get("fluid").getAsString(),
                        object.has("nbt") ? object.get("nbt").getAsString() : "");
            } else {
                key = new EssentiaKey(object.get("aspect").getAsString());
            }
            if (manual) category.addManualItem((K) key);
            else category.addExcludedItem((K) key);
        }
    }
}
