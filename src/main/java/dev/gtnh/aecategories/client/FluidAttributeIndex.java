package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.category.FluidKey;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Client-side fluid attribute index. Recipe usage is built by reflecting over
 * GT5U recipe maps; no GT recipe class is linked at compile time.
 */
public final class FluidAttributeIndex {

    public static final FluidAttributeIndex INSTANCE = new FluidAttributeIndex();

    public static final class Entry {
        public final FluidKey key;
        public final String registryName;
        public final String name;
        public final int temperature;
        public final int density;
        public final boolean gaseous;
        public final Set<String> recipesIn;
        public final Set<String> recipesOut;

        private Entry(FluidKey key, String registryName, String name, int temperature, int density,
                boolean gaseous, Set<String> recipesIn, Set<String> recipesOut) {
            this.key = key;
            this.registryName = registryName;
            this.name = name;
            this.temperature = temperature;
            this.density = density;
            this.gaseous = gaseous;
            this.recipesIn = Collections.unmodifiableSet(recipesIn);
            this.recipesOut = Collections.unmodifiableSet(recipesOut);
        }
    }

    private List<Entry> entries;

    private FluidAttributeIndex() {
    }

    public synchronized List<Entry> entries() {
        if (this.entries == null) {
            this.entries = this.build();
        }
        return this.entries;
    }

    private List<Entry> build() {
        RecipeUses recipeUses = scanRecipeUses();
        List<Entry> result = new ArrayList<Entry>();
        for (Map.Entry<String, Fluid> registered : FluidRegistry.getRegisteredFluids().entrySet()) {
            String registryName = registered.getKey();
            Fluid fluid = registered.getValue();
            if (registryName == null || registryName.trim().isEmpty() || fluid == null) continue;
            try {
                FluidStack stack = new FluidStack(fluid, 1000);
                String name = fluid.getLocalizedName(stack);
                if (name == null || name.trim().isEmpty()) name = fluid.getLocalizedName();
                if (name == null || name.trim().isEmpty()) name = registryName;
                String lookup = registryName.toLowerCase(java.util.Locale.ROOT);
                Set<String> recipesIn = recipeUses.input.get(lookup);
                if (recipesIn == null) recipesIn = Collections.emptySet();
                Set<String> recipesOut = recipeUses.output.get(lookup);
                if (recipesOut == null) recipesOut = Collections.emptySet();
                result.add(new Entry(new FluidKey(registryName, ""), registryName, name,
                        fluid.getTemperature(stack), fluid.getDensity(stack), fluid.isGaseous(stack),
                        new TreeSet<String>(recipesIn), new TreeSet<String>(recipesOut)));
            } catch (RuntimeException ignored) {
                // Skip an unreadable fluid; never let it break the attribute editor.
            }
        }
        Collections.sort(result, new java.util.Comparator<Entry>() {
            @Override
            public int compare(Entry left, Entry right) {
                return left.name.compareToIgnoreCase(right.name);
            }
        });
        return result;
    }

    private static final class RecipeUses {
        final Map<String, Set<String>> input = new LinkedHashMap<String, Set<String>>();
        final Map<String, Set<String>> output = new LinkedHashMap<String, Set<String>>();
    }

    private static RecipeUses scanRecipeUses() {
        RecipeUses result = new RecipeUses();
        for (GtRecipeIndex.MapInfo map : GtRecipeIndex.INSTANCE.maps()) {
            for (String fluid : map.fluidInputs) addFluidUse(result.input, fluid, map.id);
            for (String fluid : map.fluidOutputs) addFluidUse(result.output, fluid, map.id);
        }
        return result;
    }

    private static void addFluidUse(Map<String, Set<String>> target, String fluid, String mapId) {
        if (fluid == null || fluid.trim().isEmpty() || mapId == null) return;
        String key = fluid.toLowerCase(java.util.Locale.ROOT);
        Set<String> maps = target.get(key);
        if (maps == null) {
            maps = new LinkedHashSet<String>();
            target.put(key, maps);
        }
        maps.add(mapId);
    }

    private static void collectFluidUses(Object recipe, String mapName, RecipeUses result) {
        try {
            Field field = recipe.getClass().getField("mFluidInputs");
            addFluids(field.get(recipe), mapName, result.input);
        } catch (Throwable ignored) {
            // A recipe without the field simply has no fluid inputs in this map.
        }
        try {
            Field field = recipe.getClass().getField("mAltFluidInputs");
            Object value = field.get(recipe);
            if (value instanceof FluidStack[][]) {
                for (FluidStack[] alternatives : (FluidStack[][]) value) {
                    addFluids(alternatives, mapName, result.input);
                }
            }
        } catch (Throwable ignored) {
            // Optional alternate fluid inputs.
        }
        try {
            Field field = recipe.getClass().getField("mFluidOutputs");
            addFluids(field.get(recipe), mapName, result.output);
        } catch (Throwable ignored) {
            // A recipe without the field simply has no fluid outputs in this map.
        }
    }

    private static void addFluids(Object value, String mapName, Map<String, Set<String>> result) {
        if (!(value instanceof FluidStack[])) return;
        for (FluidStack fluid : (FluidStack[]) value) {
            if (fluid == null || fluid.getFluid() == null) continue;
            String name = FluidRegistry.getFluidName(fluid);
            if (name == null || name.trim().isEmpty()) continue;
            String key = name.toLowerCase(java.util.Locale.ROOT);
            Set<String> maps = result.get(key);
            if (maps == null) {
                maps = new LinkedHashSet<String>();
                result.put(key, maps);
            }
            maps.add(mapName);
        }
    }
}
