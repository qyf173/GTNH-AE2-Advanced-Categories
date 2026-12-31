package dev.gtnh.aecategories.core.category;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.util.StatCollector;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.oredict.OreDictionary;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Read-only bridge from ItemStack to the pure category model.
 *
 * <p>No NBT or ItemStack is mutated. The same registry + metadata + NBT
 * identity is used for manual membership.</p>
 */
public final class MinecraftItemAdapter {

    private MinecraftItemAdapter() {
    }

    public static ItemKey keyOf(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            throw new IllegalArgumentException("stack must not be null");
        }
        return new ItemKey(registryName(stack.getItem()), stack.getItemDamage(), fingerprint(stack));
    }

    /** Original-case registry name for visual icon persistence (ItemKey stays lower-case). */
    public static String rawRegistryName(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            throw new IllegalArgumentException("stack must not be null");
        }
        return registryName(stack.getItem());
    }

    public static ItemView viewOf(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            throw new IllegalArgumentException("stack must not be null");
        }
        final Item item = stack.getItem();
        final String registry = registryName(item);
        final String modId = modId(item, registry);
        final Map<String, String> nbtFields = new LinkedHashMap<String, String>();
        if (stack.getTagCompound() != null) {
            flatten("tag", stack.getTagCompound(), nbtFields);
        }
        final Set<String> ores = new LinkedHashSet<String>();
        int[] oreIds = OreDictionary.getOreIDs(stack);
        for (int oreId : oreIds) {
            String name = OreDictionary.getOreName(oreId);
            if (name != null && !name.isEmpty()) {
                ores.add(name);
            }
        }
        return new ItemView(
                new ItemKey(registry, stack.getItemDamage(), fingerprint(stack)),
                displayName(stack, registry),
                modId,
                nbtFields,
                ores);
    }

    /**
     * Prefer the localized display name, but never silently expose a registry
     * identifier as the player-facing name when a useful fallback exists.
     * The registry identity remains available separately as ItemKey/registry.
     */
    private static String displayName(ItemStack stack, String registry) {
        String name = null;
        try {
            name = stack.getDisplayName();
        } catch (RuntimeException ignored) {
        }
        if (isUsefulName(name, registry)) {
            return name;
        }
        try {
            String unlocalized = stack.getItem().getUnlocalizedName(stack);
            String translated = StatCollector.translateToLocal(unlocalized + ".name");
            if (isUsefulName(translated, registry)) {
                return translated;
            }
        } catch (RuntimeException ignored) {
        }
        return humanizeRegistry(registry, stack.getItemDamage());
    }

    private static boolean isUsefulName(String name, String registry) {
        if (name == null) {
            return false;
        }
        String value = name.trim();
        if (value.isEmpty()) {
            return false;
        }
        if (value.equalsIgnoreCase(registry)) {
            return false;
        }
        // Some mods return "registry@meta" from getDisplayName when their
        // language key is absent. That is an identity, not a display name.
        if (value.contains(":") && value.contains("@")
                && value.toLowerCase(java.util.Locale.ROOT)
                        .startsWith(registry.toLowerCase(java.util.Locale.ROOT))) {
            return false;
        }
        return true;
    }

    private static String humanizeRegistry(String registry, int metadata) {
        String base = registry == null ? "unknown" : registry;
        int colon = base.indexOf(':');
        if (colon >= 0) {
            base = base.substring(colon + 1);
        }
        base = base.replace('_', ' ').replace('.', ' ').trim();
        if (base.isEmpty()) {
            base = "Unknown Item";
        }
        StringBuilder out = new StringBuilder();
        boolean upper = true;
        for (int i = 0; i < base.length(); i++) {
            char c = base.charAt(i);
            if (c == ' ') {
                out.append(' ');
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return out.toString() + " @" + metadata;
    }

    private static String registryName(Item item) {
        GameRegistry.UniqueIdentifier unique = GameRegistry.findUniqueIdentifierFor(item);
        if (unique != null && unique.modId != null && unique.name != null) {
            return unique.modId + ":" + unique.name;
        }
        Object name = Item.itemRegistry.getNameForObject(item);
        return name == null ? "unknown:unknown" : name.toString();
    }

    private static String modId(Item item, String registry) {
        GameRegistry.UniqueIdentifier unique = GameRegistry.findUniqueIdentifierFor(item);
        if (unique != null && unique.modId != null) {
            return unique.modId;
        }
        int colon = registry.indexOf(':');
        return colon < 0 ? "unknown" : registry.substring(0, colon);
    }

    private static String fingerprint(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? "" : tag.toString();
    }

    private static void flatten(String path, NBTBase base, Map<String, String> fields) {
        if (base instanceof NBTTagCompound) {
            NBTTagCompound compound = (NBTTagCompound) base;
            for (Object keyObject : compound.func_150296_c()) {
                String key = String.valueOf(keyObject);
                NBTBase child = compound.getTag(key);
                if (child != null) {
                    flatten(path + "." + key, child, fields);
                }
            }
        } else {
            fields.put(path, base.toString());
        }
    }
}
