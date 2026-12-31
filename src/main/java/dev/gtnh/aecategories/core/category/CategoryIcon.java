package dev.gtnh.aecategories.core.category;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

/**
 * Independent, serializable visual icon snapshot.
 *
 * <p>Only registry name, metadata and a bounded/sanitized copy of display NBT
 * are stored. No ItemStack, world, network, inventory or quantity is retained.
 * A bad icon degrades to the base item or to no icon; it never invalidates the
 * surrounding category.</p>
 */
public final class CategoryIcon {

    public static final int MAX_NBT_BYTES = 32768;
    public static final String KIND_ITEM = "item";
    public static final String KIND_FLUID = "fluid";
    public static final String KIND_ESSENTIA = "essentia";

    private final String kind;
    private final String registryName;
    private final int metadata;
    private final String nbtBase64;

    public CategoryIcon(String registryName, int metadata, String nbtBase64) {
        this(KIND_ITEM, registryName, metadata, nbtBase64);
    }

    public CategoryIcon(String kind, String registryName, int metadata, String nbtBase64) {
        if (registryName == null || registryName.trim().isEmpty()) {
            throw new IllegalArgumentException("registryName must not be empty");
        }
        String normalized = kind == null ? KIND_ITEM : kind.trim().toLowerCase(Locale.ROOT);
        if (!KIND_ITEM.equals(normalized) && !KIND_FLUID.equals(normalized)
                && !KIND_ESSENTIA.equals(normalized)) {
            throw new IllegalArgumentException("unsupported icon kind");
        }
        this.kind = normalized;
        this.registryName = KIND_ITEM.equals(normalized) ? registryName : registryName.trim();
        this.metadata = KIND_ITEM.equals(normalized) ? metadata : 0;
        this.nbtBase64 = KIND_ITEM.equals(normalized)
                && nbtBase64 != null && !nbtBase64.isEmpty() ? nbtBase64 : null;
    }

    public static CategoryIcon fromFluid(String fluidName) {
        try {
            return fluidName == null || fluidName.trim().isEmpty()
                    ? null : new CategoryIcon(KIND_FLUID, fluidName, 0, null);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static CategoryIcon fromEssentia(String aspectTag) {
        try {
            return aspectTag == null || aspectTag.trim().isEmpty()
                    ? null : new CategoryIcon(KIND_ESSENTIA,
                            aspectTag.trim().toLowerCase(Locale.ROOT), 0, null);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public String getKind() { return kind; }
    public boolean isItem() { return KIND_ITEM.equals(kind); }
    public boolean isFluid() { return KIND_FLUID.equals(kind); }
    public boolean isEssentia() { return KIND_ESSENTIA.equals(kind); }
    public String getRegistryName() { return registryName; }
    public int getMetadata() { return metadata; }
    public String getNbtBase64() { return nbtBase64; }

    /** Copy visual data from a stack. Never mutates or retains the stack. */
    public static CategoryIcon fromStack(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        try {
            String registry = MinecraftItemAdapter.rawRegistryName(stack);
            String nbt = encodeNbt(stack.getTagCompound());
            return new CategoryIcon(registry, stack.getItemDamage(), nbt);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String encodeNbt(NBTTagCompound original) {
        if (original == null) {
            return null;
        }
        try {
            NBTTagCompound copy = (NBTTagCompound) original.copy();
            sanitize(copy, 0);
            ByteArrayOutputStream check = new ByteArrayOutputStream();
            CompressedStreamTools.write(copy, new DataOutputStream(check));
            if (check.size() > MAX_NBT_BYTES) {
                return null;
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            CompressedStreamTools.writeCompressed(copy, bytes);
            byte[] raw = bytes.toByteArray();
            if (raw.length == 0 || raw.length > MAX_NBT_BYTES) {
                return null;
            }
            return Base64.getEncoder().encodeToString(raw);
        } catch (Throwable ignored) {
            return null;
        }
    }

    static void sanitize(NBTTagCompound tag) {
        sanitize(tag, 0);
    }

    private static void sanitize(NBTTagCompound tag, int depth) {
        if (tag == null || depth > 12) {
            return;
        }
        for (Object keyObject : new java.util.ArrayList<Object>(tag.func_150296_c())) {
            String key = String.valueOf(keyObject);
            if (isForbiddenKey(key)) {
                tag.removeTag(key);
                continue;
            }
            NBTBase child = tag.getTag(key);
            if (child instanceof NBTTagCompound) {
                sanitize((NBTTagCompound) child, depth + 1);
            } else if (child instanceof NBTTagList) {
                NBTTagList list = (NBTTagList) child;
                int limit = Math.min(list.tagCount(), 256);
                if (list.func_150303_d() == 10) {
                    for (int i = limit - 1; i >= 0; i--) {
                        NBTBase value = list.getCompoundTagAt(i);
                        if (value instanceof NBTTagCompound) sanitize((NBTTagCompound) value, depth + 1);
                    }
                }
                for (int i = list.tagCount() - 1; i >= limit; i--) list.removeTag(i);
            }
        }
    }

    private static void sanitizeList(NBTTagList list, int depth) {
        if (list == null || depth > 12) return;
        int limit = Math.min(list.tagCount(), 256);
        if (list.func_150303_d() == 10) {
            for (int i = limit - 1; i >= 0; i--) {
                NBTBase value = list.getCompoundTagAt(i);
                if (value instanceof NBTTagCompound) sanitize((NBTTagCompound) value, depth + 1);
            }
        }
        for (int i = list.tagCount() - 1; i >= limit; i--) list.removeTag(i);
    }

    private static boolean isForbiddenKey(String key) {
        if (key == null) {
            return false;
        }
        String value = key.toLowerCase(Locale.ROOT);
        return value.equals("items") || value.equals("inventory") || value.equals("player")
                || value.equals("playerinventory") || value.equals("enderitems")
                || value.equals("enderchest") || value.equals("storeditems");
    }

    private static NBTTagCompound readCompressedLimited(byte[] raw) {
        try {
            InputStream gzip = new GZIPInputStream(new ByteArrayInputStream(raw));
            CountingInputStream limited = new CountingInputStream(gzip, MAX_NBT_BYTES * 4L);
            NBTTagCompound tag = CompressedStreamTools.read(new DataInputStream(new BufferedInputStream(limited)));
            if (limited.count > MAX_NBT_BYTES * 4L) return null;
            return tag;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static final class CountingInputStream extends FilterInputStream {
        private final long limit;
        long count;
        CountingInputStream(InputStream in, long limit) { super(in); this.limit = limit; }
        @Override public int read() throws IOException {
            int value = super.read();
            if (value >= 0 && ++count > limit) throw new IOException("NBT expansion limit");
            return value;
        }
        @Override public int read(byte[] buffer, int offset, int length) throws IOException {
            int read = super.read(buffer, offset, length);
            if (read > 0) {
                count += read;
                if (count > limit) throw new IOException("NBT expansion limit");
            }
            return read;
        }
    }

    /** @return a fresh stack of size one, or null when the item cannot be restored. */
    public ItemStack toStack() {
        if (!isItem()) return null;
        try {
            Item item = (Item) Item.itemRegistry.getObject(registryName);
            if (item == null) {
                // Backward compatibility for icons saved before original-case
                // registry names were preserved (e.g. ExtraTrees).
                for (Object key : Item.itemRegistry.getKeys()) {
                    if (key != null && String.valueOf(key).equalsIgnoreCase(registryName)) {
                        item = (Item) Item.itemRegistry.getObject(key);
                        break;
                    }
                }
            }
            if (item == null) {
                return null;
            }
            ItemStack stack = new ItemStack(item, 1, metadata);
            if (nbtBase64 != null) {
                try {
                    byte[] raw = Base64.getDecoder().decode(nbtBase64);
                    if (raw.length <= MAX_NBT_BYTES) {
                        NBTTagCompound tag = readCompressedLimited(raw);
                        if (tag != null) {
                            stack.setTagCompound(tag);
                        }
                    }
                } catch (Throwable ignored) {
                    // Base item is still a safe visual fallback.
                }
            }
            return stack;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public JsonObject toJson() {
        JsonObject object = new JsonObject();
        if (!isItem()) object.addProperty("kind", kind);
        object.addProperty("registry", registryName);
        object.addProperty("metadata", metadata);
        if (nbtBase64 != null) {
            object.addProperty("nbt", nbtBase64);
        }
        return object;
    }

    /** Safe optional reader: malformed icon data is ignored, never propagated. */
    public static CategoryIcon fromJson(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        try {
            JsonObject object = element.getAsJsonObject();
            if (!object.has("registry") || !object.get("registry").isJsonPrimitive()) {
                return null;
            }
            String registry = object.get("registry").getAsString();
            if (registry == null || registry.trim().isEmpty()) {
                return null;
            }
            String kind = KIND_ITEM;
            if (object.has("kind") && object.get("kind").isJsonPrimitive()) {
                kind = object.get("kind").getAsString();
            }
            if (KIND_FLUID.equalsIgnoreCase(kind)) {
                return CategoryIcon.fromFluid(registry);
            }
            if (KIND_ESSENTIA.equalsIgnoreCase(kind)) {
                return CategoryIcon.fromEssentia(registry);
            }
            if (!KIND_ITEM.equalsIgnoreCase(kind)) {
                return null;
            }
            int metadata = 0;
            if (object.has("metadata")) {
                try {
                    metadata = object.get("metadata").getAsInt();
                } catch (RuntimeException ignored) {
                    metadata = 0;
                }
            }
            String nbt = null;
            if (object.has("nbt") && object.get("nbt").isJsonPrimitive()) {
                String candidate = object.get("nbt").getAsString();
                if (candidate != null && !candidate.isEmpty()) {
                    try {
                        byte[] raw = Base64.getDecoder().decode(candidate);
                        if (raw.length > 0 && raw.length <= MAX_NBT_BYTES) {
                            if (readCompressedLimited(raw) != null) nbt = candidate;
                        }
                    } catch (Throwable ignored) {
                        nbt = null;
                    }
                }
            }
            return new CategoryIcon(registry, metadata, nbt);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public boolean sameAs(CategoryIcon other) {
        return other != null && kind.equals(other.kind) && metadata == other.metadata
                && registryName.equals(other.registryName)
                && (nbtBase64 == null ? other.nbtBase64 == null : nbtBase64.equals(other.nbtBase64));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CategoryIcon && sameAs((CategoryIcon) other);
    }

    @Override
    public int hashCode() {
        int result = kind.hashCode();
        result = 31 * result + registryName.hashCode();
        result = 31 * result + metadata;
        result = 31 * result + (nbtBase64 == null ? 0 : nbtBase64.hashCode());
        return result;
    }

    @Override
    public String toString() {
        if (!isItem()) return kind + ":" + registryName;
        return registryName + "@" + metadata + (nbtBase64 == null ? "" : "{nbt}");
    }
}
