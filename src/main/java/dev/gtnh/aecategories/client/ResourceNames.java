package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.category.EssentiaKey;
import dev.gtnh.aecategories.core.category.FluidKey;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.lang.reflect.Method;

/** Display-only localization; fall back to the stable key when a mod API is absent. */
final class ResourceNames {

    private ResourceNames() {
    }

    static String fluid(FluidKey key) {
        if (key == null) return "";
        String registryName = key.getFluidName();
        try {
            Fluid fluid = FluidRegistry.getFluid(registryName);
            if (fluid != null) {
                FluidStack stack = new FluidStack(fluid, 1000);
                String name = fluid.getLocalizedName(stack);
                if (name != null && !name.trim().isEmpty()) return name;
                name = fluid.getLocalizedName();
                if (name != null && !name.trim().isEmpty()) return name;
            }
        } catch (Throwable ignored) {
            // Registry may not be ready during very early client construction.
        }
        return registryName;
    }

    static String essentia(EssentiaKey key) {
        if (key == null) return "";
        String tag = key.getAspectTag();
        try {
            Class<?> aspectClass = Class.forName("thaumcraft.api.aspects.Aspect");
            Method getAspect = aspectClass.getMethod("getAspect", String.class);
            Object aspect = getAspect.invoke(null, tag);
            if (aspect != null) {
                Method localized = aspectClass.getMethod("getLocalizedDescription");
                Object name = localized.invoke(aspect);
                if (name instanceof String && !((String) name).trim().isEmpty()) return (String) name;
            }
        } catch (Throwable ignored) {
            // Thaumcraft may not be installed; the aspect tag is still stable.
        }
        return tag;
    }
}
