package dev.gtnh.aecategories.client;

import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.api.storage.data.AEStackTypeRegistry;
import dev.gtnh.aecategories.core.category.CategoryDomain;
import dev.gtnh.aecategories.core.category.CategoryIcon;
import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.EssentiaKey;
import dev.gtnh.aecategories.core.category.FluidKey;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.TreeSet;

/** Read-only AE2 bridge. Unsupported or unavailable stack types have no category identity. */
public final class UnifiedStacks {
    private UnifiedStacks() {
    }

    public static CategoryDomain domain(IAEStackType<?> type) {
        if (type == null) return null;
        try {
            String id = type.getId();
            if (CategoryDomain.ITEM.id.equals(id)) return CategoryDomain.ITEM;
            if (CategoryDomain.FLUID.id.equals(id)) return CategoryDomain.FLUID;
            if (CategoryDomain.ESSENTIA.id.equals(id)) return CategoryDomain.ESSENTIA;
        } catch (RuntimeException | LinkageError ignored) {
            // An optional stack provider may not be available.
        }
        return null;
    }

    public static CategoryKey key(IAEStack<?> stack) {
        if (stack == null) return null;
        try {
            CategoryDomain domain = domain(stack.getStackType());
            if (domain == CategoryDomain.ITEM && stack instanceof IAEItemStack) {
                return MinecraftItemAdapter.keyOf(((IAEItemStack) stack).getItemStack());
            }
            if (domain == CategoryDomain.FLUID && stack instanceof IAEFluidStack) {
                FluidStack fluid = ((IAEFluidStack) stack).getFluidStack();
                if (fluid == null || fluid.getFluid() == null) return null;
                String name = FluidRegistry.getFluidName(fluid);
                if (name == null || !FluidRegistry.isFluidRegistered(name)) return null;
                return new FluidKey(name, fingerprint(fluid.tag));
            }
            if (domain == CategoryDomain.ESSENTIA) {
                // ThE 1.8.0 AEEssentiaStack writes Aspect.getTag() here. No ThE/TC linkage.
                NBTTagCompound data = new NBTTagCompound();
                stack.writeToNBT(data);
                String tag = data.getString("AspectTag");
                return tag.trim().isEmpty() ? null : new EssentiaKey(tag);
            }
        } catch (RuntimeException | LinkageError | IOException | NoSuchAlgorithmException ignored) {
            // Never substitute a display name or a container item for a missing key.
        }
        return null;
    }

    public static String label(IAEStack<?> stack) {
        try {
            if (stack == null || domain(stack.getStackType()) == null) return null;
            if (stack instanceof IAEFluidStack) {
                FluidStack fluid = ((IAEFluidStack) stack).getFluidStack();
                if (fluid != null) {
                    String localized = fluid.getLocalizedName();
                    if (localized != null && !localized.trim().isEmpty()) return localized;
                }
            }
            if (domain(stack.getStackType()) == CategoryDomain.ESSENTIA) {
                CategoryKey key = key(stack);
                if (key instanceof EssentiaKey) return ResourceNames.essentia((EssentiaKey) key);
            }
            String name = stack.getDisplayName();
            return name == null || name.trim().isEmpty() ? null : name;
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    /**
     * Native icon identity for an AE stack. No item or container fallback is
     * used when the source domain does not match the stack type.
     */
    public static CategoryIcon icon(IAEStack<?> stack) {
        if (stack == null) return null;
        try {
            CategoryDomain domain = domain(stack.getStackType());
            if (domain == CategoryDomain.ITEM && stack instanceof IAEItemStack) {
                return CategoryIcon.fromStack(((IAEItemStack) stack).getItemStack());
            }
            if (domain == CategoryDomain.FLUID && stack instanceof IAEFluidStack) {
                FluidStack fluid = ((IAEFluidStack) stack).getFluidStack();
                return fluid == null ? null : CategoryIcon.fromFluid(FluidRegistry.getFluidName(fluid));
            }
            if (domain == CategoryDomain.ESSENTIA) {
                CategoryKey key = key(stack);
                if (key instanceof EssentiaKey) {
                    return CategoryIcon.fromEssentia(((EssentiaKey) key).getAspectTag());
                }
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Unsupported storage types simply do not provide an icon.
        }
        return null;
    }

    /** Convert a carried container item (fluid cell, essentia jar, ...). */
    public static CategoryIcon iconFromContainerItem(ItemStack stack, CategoryDomain domain) {
        if (stack == null || domain == null) return null;
        if (domain == CategoryDomain.ITEM) return CategoryIcon.fromStack(stack);
        try {
            for (IAEStackType<?> type : AEStackTypeRegistry.getAllTypes()) {
                if (domain(type) != domain) continue;
                if (!type.isContainerItemForType(stack)) continue;
                IAEStack<?> ae = type.getStackFromContainerItem(stack);
                CategoryIcon icon = icon(ae);
                if (icon != null) return icon;
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Container conversion is optional.
        }
        return null;
    }

    // Only FluidStack.tag is identity data, never the serialized stack (which includes Amount).
    private static String fingerprint(NBTTagCompound tag) throws IOException, NoSuchAlgorithmException {
        if (tag == null) return "";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        writeCanonical(tag, new DataOutputStream(bytes));
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray());
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    }

    private static void writeCanonical(NBTBase tag, DataOutputStream out) throws IOException {
        out.writeByte(tag.getId());
        if (tag instanceof NBTTagCompound) {
            NBTTagCompound compound = (NBTTagCompound) tag;
            TreeSet<String> keys = new TreeSet<String>();
            for (Object key : compound.func_150296_c()) keys.add((String) key);
            out.writeInt(keys.size());
            for (String key : keys) {
                out.writeUTF(key);
                writeCanonical(compound.getTag(key), out);
            }
        } else if (tag instanceof NBTTagList) {
            // 1.7.10 has no generic list getter. Walk a private copy back-to-front in O(n).
            NBTTagList list = (NBTTagList) tag.copy();
            out.writeByte(list.func_150303_d());
            out.writeInt(list.tagCount());
            for (int i = list.tagCount() - 1; i >= 0; i--) writeCanonical(list.removeTag(i), out);
        } else {
            // Vanilla binary encoding preserves scalar types and array contents, unlike toString().
            NBTTagCompound leaf = new NBTTagCompound();
            leaf.setTag("", tag);
            CompressedStreamTools.write(leaf, out);
        }
    }
}
