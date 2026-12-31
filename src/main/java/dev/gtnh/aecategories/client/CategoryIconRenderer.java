package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.category.CategoryIcon;
import dev.gtnh.aecategories.core.category.EssentiaKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Single rendering entry point for category icons. Uses the exact 1.7.10
 * RenderItem GUI path and restores all GL state in a finally block.
 */
public final class CategoryIconRenderer {

    private static final RenderItem ICON_RENDERER = new RenderItem();
    private static final Map<CategoryIcon, ItemStack> CACHE =
            new LinkedHashMap<CategoryIcon, ItemStack>(64, 0.75F, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<CategoryIcon, ItemStack> eldest) {
                    return size() > 256;
                }
            };
    private static final Set<CategoryIcon> FAILED = new LinkedHashSet<CategoryIcon>();
    private static final int FAILED_LIMIT = 256;

    private CategoryIconRenderer() {
    }

    /** Refresh on icon mutation, world switch, resource reload and teardown. */
    public static synchronized void clearCache() {
        CACHE.clear();
        FAILED.clear();
    }

    public static void invalidate(CategoryIcon icon) {
        if (icon == null) return;
        synchronized (CategoryIconRenderer.class) {
            CACHE.remove(icon);
            FAILED.remove(icon);
        }
    }

    public static synchronized ItemStack resolve(CategoryIcon icon) {
        if (icon == null || !icon.isItem()) return null;
        if (FAILED.contains(icon)) return null;
        if (CACHE.containsKey(icon)) return CACHE.get(icon);
        ItemStack stack;
        try {
            stack = icon.toStack();
        } catch (VirtualMachineError fatal) {
            throw fatal;
        } catch (Throwable error) {
            stack = null;
        }
        if (stack == null) {
            rememberFailure(icon);
            return null;
        }
        CACHE.put(icon, stack);
        return stack;
    }

    private static void rememberFailure(CategoryIcon icon) {
        if (FAILED.size() >= FAILED_LIMIT) {
            java.util.Iterator<CategoryIcon> iterator = FAILED.iterator();
            if (iterator.hasNext()) {
                iterator.next();
                iterator.remove();
            }
        }
        FAILED.add(icon);
    }

    /**
     * Draw one 16px item scaled into a square GUI cell. Returns false when the
     * icon is invalid/unregistered or its renderer failed; callers simply leave
     * the slot empty. No exception escapes into the category list.
     */
    public static boolean render(FontRenderer font, CategoryIcon icon, int x, int y, int size) {
        if (icon == null || font == null) return false;
        if (icon.isFluid()) return renderFluidIcon(icon, x, y, size);
        if (icon.isEssentia()) return renderEssentiaIcon(icon, x, y, size);
        ItemStack cached = resolve(icon);
        if (cached == null) return false;
        ItemStack stack = cached.copy();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getTextureManager() == null) return false;
        if (renderItemIcon(font, mc, stack, x, y, size)) return true;
        if (renderStaticIcon(mc, stack, x, y, size)) return true;
        rememberFailure(icon);
        return false;
    }

    /**
     * Native fluid icon. Forge exposes the same still/flowing sprites used by
     * the fluid slots; no baked item or synthetic texture is required.
     */
    private static boolean renderFluidIcon(CategoryIcon icon, int x, int y, int size) {
        Fluid fluid = FluidRegistry.getFluid(icon.getRegistryName());
        if (fluid == null) return false;
        IIcon sprite = null;
        try {
            sprite = fluid.getStillIcon();
            if (sprite == null) sprite = fluid.getFlowingIcon();
            if (sprite == null) sprite = fluid.getIcon(new FluidStack(fluid, 1000));
        } catch (Throwable ignored) {
            sprite = null;
        }
        if (sprite == null) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getTextureManager() == null) return false;
        return renderAtlasIcon(mc, sprite, TextureMap.locationBlocksTexture, x, y, size);
    }

    /** Native Thaumcraft aspect texture, read reflectively so TC stays optional. */
    private static boolean renderEssentiaIcon(CategoryIcon icon, int x, int y, int size) {
        try {
            Class<?> aspectClass = Class.forName("thaumcraft.api.aspects.Aspect");
            Object aspect = aspectClass.getMethod("getAspect", String.class)
                    .invoke(null, icon.getRegistryName());
            if (aspect == null) return false;
            Object image = aspectClass.getMethod("getImage").invoke(aspect);
            if (!(image instanceof ResourceLocation)) return false;
            int color = 0xFFFFFF;
            try {
                Object value = aspectClass.getMethod("getColor").invoke(aspect);
                if (value instanceof Number) color = ((Number) value).intValue() & 0xFFFFFF;
            } catch (Throwable ignored) {
                // Fall back to the untinted mask.
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null || mc.getTextureManager() == null) return false;
            return renderTexture(mc, (ResourceLocation) image, x, y, size, color);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean renderAtlasIcon(Minecraft mc, IIcon icon, ResourceLocation texture,
            int x, int y, int size) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_LINE_BIT);
        try {
            mc.getTextureManager().bindTexture(texture);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glTranslatef(x, y, 100.0F);
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(0, size, 0, icon.getMinU(), icon.getMaxV());
            tessellator.addVertexWithUV(size, size, 0, icon.getMaxU(), icon.getMaxV());
            tessellator.addVertexWithUV(size, 0, 0, icon.getMaxU(), icon.getMinV());
            tessellator.addVertexWithUV(0, 0, 0, icon.getMinU(), icon.getMinV());
            tessellator.draw();
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static boolean renderTexture(Minecraft mc, ResourceLocation texture, int x, int y, int size, int color) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_LINE_BIT);
        try {
            mc.getTextureManager().bindTexture(texture);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glColor4f(((color >> 16) & 0xFF) / 255.0F,
                    ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
            GL11.glTranslatef(x, y, 100.0F);
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(0, size, 0, 0.0D, 1.0D);
            tessellator.addVertexWithUV(size, size, 0, 1.0D, 1.0D);
            tessellator.addVertexWithUV(size, 0, 0, 1.0D, 0.0D);
            tessellator.addVertexWithUV(0, 0, 0, 0.0D, 0.0D);
            tessellator.draw();
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    /** Human-readable name for tooltips; never mutates the saved icon. */
    public static String displayName(CategoryIcon icon) {
        if (icon == null) return null;
        if (icon.isFluid()) {
            Fluid fluid = FluidRegistry.getFluid(icon.getRegistryName());
            if (fluid == null) return null;
            try {
                return new FluidStack(fluid, 1000).getLocalizedName();
            } catch (Throwable ignored) {
                return fluid.getLocalizedName();
            }
        }
        if (icon.isEssentia()) {
            try {
                return ResourceNames.essentia(new EssentiaKey(icon.getRegistryName()));
            } catch (Throwable ignored) {
                return icon.getRegistryName();
            }
        }
        ItemStack stack = resolve(icon);
        if (stack == null) return null;
        try {
            return stack.getDisplayName();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Standard pseudo-3D inventory rendering, used first for all resolvable items. */
    private static boolean renderItemIcon(FontRenderer font, Minecraft mc, ItemStack stack,
                                          int x, int y, int size) {
        float oldZ = ICON_RENDERER.zLevel;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT | GL11.GL_TEXTURE_BIT
                | GL11.GL_SCISSOR_BIT | GL11.GL_LINE_BIT);
        try {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glTranslatef(x, y, 0.0F);
            float scale = size / 16.0F;
            GL11.glScalef(scale, scale, 1.0F);
            ICON_RENDERER.zLevel = 100.0F;
            ICON_RENDERER.renderItemAndEffectIntoGUI(font, mc.getTextureManager(), stack, 0, 0);
            return true;
        } catch (VirtualMachineError fatal) {
            throw fatal;
        } catch (Throwable error) {
            return false;
        } finally {
            ICON_RENDERER.zLevel = oldZ;
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    /**
     * Reliable 2D atlas path. It avoids custom item/block renderers that can
     * leave GL state dirty or silently draw nothing in a GUI. This is also the
     * required safe fallback for special items.
     */
    private static boolean renderStaticIcon(Minecraft mc, ItemStack stack, int x, int y, int size) {
        IIcon icon;
        try {
            icon = stack.getIconIndex();
        } catch (Throwable error) {
            icon = null;
        }
        if (icon == null) return false;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_LINE_BIT);
        try {
            int spriteNumber = stack.getItemSpriteNumber();
            mc.getTextureManager().bindTexture(spriteNumber == 0
                    ? TextureMap.locationBlocksTexture : TextureMap.locationItemsTexture);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glTranslatef(x, y, 100.0F);
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(0, size, 0, icon.getMinU(), icon.getMaxV());
            tessellator.addVertexWithUV(size, size, 0, icon.getMaxU(), icon.getMaxV());
            tessellator.addVertexWithUV(size, 0, 0, icon.getMaxU(), icon.getMinV());
            tessellator.addVertexWithUV(0, 0, 0, icon.getMinU(), icon.getMinV());
            tessellator.draw();
            return true;
        } catch (Throwable error) {
            return false;
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    /** No-allocation status used by tests and safe callers. */
    public static boolean isResolvable(CategoryIcon icon) {
        if (icon == null) return false;
        if (icon.isFluid()) {
            Fluid fluid = FluidRegistry.getFluid(icon.getRegistryName());
            if (fluid == null) return false;
            try {
                return fluid.getStillIcon() != null || fluid.getFlowingIcon() != null
                        || fluid.getIcon(new FluidStack(fluid, 1000)) != null;
            } catch (Throwable ignored) {
                return false;
            }
        }
        if (icon.isEssentia()) {
            try {
                Class<?> aspectClass = Class.forName("thaumcraft.api.aspects.Aspect");
                Object aspect = aspectClass.getMethod("getAspect", String.class)
                        .invoke(null, icon.getRegistryName());
                return aspect != null && aspectClass.getMethod("getImage").invoke(aspect) instanceof ResourceLocation;
            } catch (Throwable ignored) {
                return false;
            }
        }
        return resolve(icon) != null;
    }
}
