package dev.gtnh.aecategories.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.gtnh.aecategories.core.category.ItemKey;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Shared, client-only view of the ordinary GT5U recipe maps.
 *
 * <p>Only maps declared by gregtech.api.recipe.RecipeMaps are considered.
 * Maps whose recipes are display/cost/fuel/special-backend data are excluded
 * here: those maps must not be presented as ordinary machine input/output
 * attributes. The JSON resource supplies reviewed short names; the map ID
 * remains the stable key.</p>
 *
 * <p>All recipe data is read reflectively. This mod deliberately does not link
 * against GT classes at compile time.</p>
 */
public final class GtRecipeIndex {

    public static final GtRecipeIndex INSTANCE = new GtRecipeIndex();

    /**
     * Field names in gregtech.api.recipe.RecipeMaps that are not ordinary
     * machine processing maps. These are the display/cost, fuel/energy and
     * special-backend groups in the reviewed data, not a machine list.
     */
    private static final Set<String> NON_PROCESSING = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "scannerFakeRecipes", "rockBreakerFakeRecipes", "quantumComputerFakeRecipes",
            "assemblylineVisualRecipes", "spaceProjectFakeRecipes", "cutterFakeRecipes",
            "massFabFakeRecipes", "largeBoilerFakeFuels", "ic2NuclearFakeRecipes",
            "foundryFakeModuleCostRecipes", "treeGrowthSimulatorFakeRecipes",
            "dieselFuels", "extremeDieselFuels", "gasTurbineFuels", "hotFuels",
            "denseLiquidFuels", "plasmaFuels", "magicFuels", "smallNaquadahReactorFuels",
            "largeNaquadahReactorFuels", "hugeNaquadahReactorFuels", "extremeNaquadahReactorFuels",
            "ultraHugeNaquadahReactorFuels", "rocketFuels", "rtgFuels", "semiFluidFuels",
            "recyclerRecipes", "largeHadronColliderRecipes", "beamcrafterRecipes"
    )));

    public static final class MapInfo {
        public final String id;
        public final String fieldName;
        public final String name;
        public final Object map;
        public final boolean hasItemInputs;
        public final boolean hasItemOutputs;
        public final Set<ItemKey> itemInputs;
        public final Set<ItemKey> itemOutputs;
        public final Set<String> fluidInputs;
        public final Set<String> fluidOutputs;
        private final Method containsInput;

        private MapInfo(String id, String fieldName, String name, Object map,
                boolean hasItemInputs, boolean hasItemOutputs,
                Set<ItemKey> itemInputs, Set<ItemKey> itemOutputs,
                Set<String> fluidInputs, Set<String> fluidOutputs, Method containsInput) {
            this.id = id;
            this.fieldName = fieldName;
            this.name = name;
            this.map = map;
            this.hasItemInputs = hasItemInputs;
            this.hasItemOutputs = hasItemOutputs;
            this.itemInputs = Collections.unmodifiableSet(itemInputs);
            this.itemOutputs = Collections.unmodifiableSet(itemOutputs);
            this.fluidInputs = Collections.unmodifiableSet(fluidInputs);
            this.fluidOutputs = Collections.unmodifiableSet(fluidOutputs);
            this.containsInput = containsInput;
        }

        public boolean containsInput(ItemStack stack) {
            if (!this.hasItemInputs || stack == null) return false;
            if (this.containsInput != null) {
                try {
                    Object result = this.containsInput.invoke(this.map, stack);
                    if (result instanceof Boolean) return ((Boolean) result).booleanValue();
                } catch (Throwable ignored) {
                    // Fall through to the exact-item set.
                }
            }
            try {
                return this.itemInputs.contains(MinecraftItemAdapter.keyOf(stack));
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    private volatile List<MapInfo> maps;
    private volatile Map<String, MapInfo> byId;

    private GtRecipeIndex() {
    }

    public List<MapInfo> maps() {
        ensureBuilt();
        return this.maps;
    }

    public MapInfo map(String id) {
        ensureBuilt();
        return id == null ? null : this.byId.get(id);
    }

    public String name(String id) {
        MapInfo info = this.map(id);
        if (info != null && info.name != null && !info.name.trim().isEmpty()) return info.name;
        return id == null ? "" : id;
    }

    /**
     * Adds only true recipe attributes to an item record. The old seven
     * attribute keys (crush and friends) are kept separately by
     * GtRecipeAttributes; these are the new, map-wide attributes.
     */
    public void addItemAttributes(ItemStack stack, Map<String, String> values) {
        if (stack == null || stack.getItem() == null) return;
        ensureBuilt();
        for (MapInfo info : this.maps) {
            if (info.hasItemInputs && info.containsInput(stack)) {
                values.put("recipeIn:" + info.id, "true");
            }
            if (info.hasItemOutputs) {
                try {
                    if (info.itemOutputs.contains(MinecraftItemAdapter.keyOf(stack))) {
                        values.put("recipeOut:" + info.id, "true");
                    }
                } catch (Throwable ignored) {
                    // A malformed stack simply has no output match.
                }
            }
        }
    }

    private void ensureBuilt() {
        if (this.maps != null) return;
        synchronized (this) {
            if (this.maps != null) return;
            List<MapInfo> result = new ArrayList<MapInfo>();
            Map<String, MapInfo> index = new HashMap<String, MapInfo>();
            Map<String, String> names = loadNames();
            try {
                Class<?> mapsClass = Class.forName("gregtech.api.recipe.RecipeMaps");
                for (Field field : mapsClass.getFields()) {
                    if (!Modifier.isStatic(field.getModifiers())) continue;
                    if (NON_PROCESSING.contains(field.getName())) continue;
                    Object map;
                    try {
                        map = field.get(null);
                    } catch (Throwable ignored) {
                        continue;
                    }
                    if (map == null) continue;
                    String id = readId(map);
                    if (id == null || id.trim().isEmpty()) continue;
                    String name = names.get(id);
                    if (name == null) name = id;
                    MapInfo info = readMap(id, field.getName(), name, map);
                    if (info == null) continue;
                    result.add(info);
                    index.put(id, info);
                }
            } catch (Throwable ignored) {
                // GT is optional at class-loading time; names still work.
            }
            this.maps = Collections.unmodifiableList(result);
            this.byId = Collections.unmodifiableMap(index);
        }
    }

    private static String readId(Object map) {
        try {
            Field field = map.getClass().getField("unlocalizedName");
            Object value = field.get(map);
            return value instanceof String ? (String) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean readBoolean(Object object, String fieldName, boolean fallback) {
        try {
            Field field = object.getClass().getField(fieldName);
            Object value = field.get(object);
            return value instanceof Boolean ? ((Boolean) value).booleanValue() : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static MapInfo readMap(String id, String fieldName, String name, Object map) {
        try {
            Set<ItemKey> itemInputs = new LinkedHashSet<ItemKey>();
            Set<ItemKey> itemOutputs = new LinkedHashSet<ItemKey>();
            Set<String> fluidInputs = new LinkedHashSet<String>();
            Set<String> fluidOutputs = new LinkedHashSet<String>();
            Collection<?> recipes = Collections.emptyList();
            try {
                Object value = map.getClass().getMethod("getAllRecipes").invoke(map);
                if (value instanceof Collection) recipes = (Collection<?>) value;
            } catch (Throwable ignored) {
                // The map still has its name, but no recipe data is available.
            }
            for (Object recipe : recipes) {
                if (recipe == null) continue;
                if (readBoolean(recipe, "mFakeRecipe", false)) continue;
                if (!readBoolean(recipe, "mEnabled", true)) continue;
                Object chances = readField(recipe, "mOutputChances");
                collectItems(readField(recipe, "mInputs"), itemInputs, null);
                collectItems(readField(recipe, "mOutputs"), itemOutputs, chances);
                collectFluids(readField(recipe, "mFluidInputs"), fluidInputs, null);
                Object alternatives = readField(recipe, "mAltFluidInputs");
                if (alternatives instanceof FluidStack[][]) {
                    for (FluidStack[] alternative : (FluidStack[][]) alternatives) {
                        collectFluids(alternative, fluidInputs, null);
                    }
                }
                collectFluids(readField(recipe, "mFluidOutputs"), fluidOutputs,
                        readField(recipe, "mFluidOutputChances"));
            }
            boolean hasItemInputs = !itemInputs.isEmpty();
            boolean hasItemOutputs = !itemOutputs.isEmpty();
            Method containsInput = null;
            try {
                containsInput = map.getClass().getMethod("containsInput", ItemStack.class);
            } catch (Throwable ignored) {
                // Exact-item fallback remains usable.
            }
            return new MapInfo(id, fieldName, name, map, hasItemInputs, hasItemOutputs,
                    itemInputs, itemOutputs, fluidInputs, fluidOutputs, containsInput);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object readField(Object object, String fieldName) {
        try {
            Field field = object.getClass().getField(fieldName);
            return field.get(object);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void collectItems(Object value, Set<ItemKey> result, Object chances) {
        if (!(value instanceof ItemStack[])) return;
        ItemStack[] stacks = (ItemStack[]) value;
        for (int i = 0; i < stacks.length; ++i) {
            if (chances instanceof int[] && i < ((int[]) chances).length && ((int[]) chances)[i] <= 0) continue;
            ItemStack stack = stacks[i];
            if (stack == null || stack.getItem() == null) continue;
            try {
                result.add(MinecraftItemAdapter.keyOf(stack));
            } catch (Throwable ignored) {
                // Skip a malformed item entry.
            }
        }
    }

    private static void collectFluids(Object value, Set<String> result, Object chances) {
        if (!(value instanceof FluidStack[])) return;
        FluidStack[] stacks = (FluidStack[]) value;
        for (int i = 0; i < stacks.length; ++i) {
            if (chances instanceof int[] && i < ((int[]) chances).length && ((int[]) chances)[i] <= 0) continue;
            FluidStack stack = stacks[i];
            if (stack == null || stack.getFluid() == null) continue;
            String name = FluidRegistry.getFluidName(stack);
            if (name == null || name.trim().isEmpty()) continue;
            result.add(name.toLowerCase(Locale.ROOT));
        }
    }

    private static Map<String, String> loadNames() {
        Map<String, String> result = new java.util.LinkedHashMap<String, String>();
        InputStream stream = null;
        try {
            stream = GtRecipeIndex.class.getResourceAsStream("/assets/aecategories/gt-recipe-names.json");
            if (stream == null) return result;
            JsonElement root = new JsonParser().parse(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            if (!root.isJsonObject()) return result;
            JsonObject object = root.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                if (entry.getValue() != null && entry.getValue().isJsonPrimitive()) {
                    result.put(entry.getKey(), entry.getValue().getAsString());
                }
            }
        } catch (Throwable ignored) {
            // The stable map ID remains the fallback label.
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (Throwable ignored) {
                    // Nothing useful to do here.
                }
            }
        }
        return result;
    }
}
