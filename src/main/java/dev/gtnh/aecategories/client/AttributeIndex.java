package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import codechicken.nei.ItemList;
import dev.gtnh.aecategories.core.category.*;
import dev.gtnh.aecategories.core.attribute.AttributeQuery;
import net.minecraft.item.*;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import java.util.*;

/** Precompute on client ticks, only after NEI publishes its completed list. */
public final class AttributeIndex {
    public static final AttributeIndex INSTANCE = new AttributeIndex();
    private List<ItemStack> source;
    private Iterator<ItemStack> iterator;
    private final Map<ItemKey,AttributeQuery.Record> entries = new LinkedHashMap<>();
    private final Map<ItemKey,String> names = new HashMap<>();
    private AttributeQuery.Index index;
    private int scanned, failures;
    private GtRecipeAttributes gt;
    public static AttributeQuery.Record read(ItemStack stack) {
        ItemView v=MinecraftItemAdapter.viewOf(stack);
        Map<String,String> m=new LinkedHashMap<>();
        m.put("name",v.getDisplayName()); m.put("registry",v.getRegistryName()); m.put("mod",v.getModId());
        m.put("meta",String.valueOf(v.getMetadata())); m.put("nbt",v.getNbtFingerprint());
        m.put("stack",String.valueOf(stack.getMaxStackSize())); m.put("durability",String.valueOf(stack.getMaxDamage()));
        m.put("stackable",String.valueOf(stack.isStackable())); m.put("damageable",String.valueOf(stack.isItemStackDamageable()));
        // Precisely named type tests, not claims about every modded placement or eating mechanism.
        m.put("block",String.valueOf(stack.getItem() instanceof ItemBlock));
        m.put("food",String.valueOf(stack.getItem() instanceof ItemFood));
        try {m.put("smelt",String.valueOf(FurnaceRecipes.smelting().getSmeltingResult(stack)!=null));}catch(RuntimeException ignored){}
        try {m.put("fuel",String.valueOf(TileEntityFurnace.getItemBurnTime(stack)>0));}catch(RuntimeException ignored){}
        // New map-wide GT recipe attributes. Only true memberships are stored;
        // the legacy seven keys are added later by GtRecipeAttributes.
        GtRecipeIndex.INSTANCE.addItemAttributes(stack, m);
        return new AttributeQuery.Record(v,m);
    }
    public void tick() {
        List<ItemStack> items=ItemList.items;
        if(!ItemList.loadFinished || items==null || items.isEmpty()){reset();return;}
        if(items!=source){reset();source=items;iterator=new ArrayList<ItemStack>(items).iterator();gt=new GtRecipeAttributes();}
        if(iterator==null)return;
        long until=System.nanoTime()+12000000L;
        while(iterator.hasNext() && System.nanoTime()<until){ItemStack s=iterator.next();scanned++;try{AttributeQuery.Record r=read(s);Map<String,String> values=new LinkedHashMap<>(r.values);gt.enrich(s,r.view.getKey(),values);entries.put(r.view.getKey(),new AttributeQuery.Record(r.view,values));}catch(RuntimeException ex){failures++;}}
        if(!iterator.hasNext()){
            index=new AttributeQuery.Index(new ArrayList<>(entries.values()));
            names.clear();
            for (AttributeQuery.Record record : entries.values()) names.put(record.view.getKey(), record.view.getDisplayName());
            iterator=null;entries.clear();
        }
    }
    public boolean ready(){return index!=null && ItemList.loadFinished && ItemList.items==source;}
    public String progress(){return scanned+"/"+(source==null?0:source.size())+Text.tr(" · 失败 ")+failures;}
    public AttributeQuery.Index get(){return ready()?index:null;}
    public String displayName(ItemKey key){return key == null ? null : names.get(key);}
    public void reset(){source=null;iterator=null;entries.clear();names.clear();index=null;gt=null;scanned=failures=0;}
}
