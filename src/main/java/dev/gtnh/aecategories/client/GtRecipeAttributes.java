package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.category.*;
import net.minecraft.item.ItemStack;
import java.lang.reflect.*;
import java.util.*;

/** Optional, conservative bridge. Only real, enabled, explicitly listed inputs are positive.
 * No assumption about ore equivalents, wildcard NBT or dynamic recipes. Ambiguous negatives stay unknown.
 */
final class GtRecipeAttributes {
    private static final String[][] MAPS={
            {"crush","maceratorRecipes","crushOut"},
            {"centrifuge","centrifugeRecipes","centrifugeOut"},
            {"electrolyze","electrolyzerRecipes","electrolyzeOut"},
            {"wash","oreWasherRecipes","washOut"},
            {"sift","sifterRecipes","siftOut"},
            {"extract","extractorRecipes","extractOut"},
            {"melt","fluidExtractionRecipes","meltOut"}
    };
    private final Map<String,Set<ItemKey>> positives=new LinkedHashMap<>();
    private final Map<String,Object> maps=new LinkedHashMap<>();
    private final Map<String,Method> contains=new LinkedHashMap<>();
    GtRecipeAttributes(){
        try {
            Class<?> cls=Class.forName("gregtech.api.recipe.RecipeMaps");
            for(String[] def:MAPS)try{
                Object map=cls.getField(def[1]).get(null); Method get=map.getClass().getMethod("getAllRecipes");
                Set<ItemKey> inputs=new HashSet<>();
                Set<ItemKey> outputs=new HashSet<>();
                for(Object r:(Iterable<?>)get.invoke(map)){
                    Class<?> type=r.getClass();
                    if(type.getField("mFakeRecipe").getBoolean(r)||!type.getField("mEnabled").getBoolean(r))continue;
                    for(ItemStack s:(ItemStack[])type.getField("mInputs").get(r))if(valid(s))inputs.add(MinecraftItemAdapter.keyOf(s));
                    for(ItemStack s:(ItemStack[])type.getField("mOutputs").get(r))if(valid(s))outputs.add(MinecraftItemAdapter.keyOf(s));
                }
                Method method=map.getClass().getMethod("containsInput",ItemStack.class);
                positives.put(def[0],inputs);
                positives.put(def[2],outputs);
                maps.put(def[0],map);
                contains.put(def[0],method);
            }catch(ReflectiveOperationException|RuntimeException|LinkageError e){System.out.println("[aecategories] GT attribute unavailable: "+def[0]+" "+e);}
        }catch(ClassNotFoundException|LinkageError e){System.out.println("[aecategories] GT attributes unavailable: "+e);}
    }
    private static boolean valid(ItemStack stack){
        return stack!=null&&stack.getItem()!=null&&stack.stackSize>0&&stack.getItemDamage()!=32767;
    }
    void enrich(ItemStack stack,ItemKey key,Map<String,String> values){
        for(Map.Entry<String,Set<ItemKey>> e:positives.entrySet()){
            String k=e.getKey();
            if(e.getValue().contains(key)){values.put(k,"true");continue;}
            if(contains.containsKey(k)){
                // containsInput may include fake recipes. A true result alone cannot prove real processing.
                // False means no registered input in that map, not no possible dynamic recipe.
                try{if(Boolean.FALSE.equals(contains.get(k).invoke(maps.get(k),stack)))values.put(k,"false");}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
            }
        }
    }
}
