package dev.gtnh.aecategories.core.group;

import dev.gtnh.aecategories.core.category.CategorySaveHandler;
import dev.gtnh.aecategories.core.category.EssentiaKey;
import dev.gtnh.aecategories.core.category.FluidKey;
import dev.gtnh.aecategories.core.category.GenericCategory;
import dev.gtnh.aecategories.core.category.GenericCategoryStore;
import dev.gtnh.aecategories.core.category.GenericMembershipResult;
import dev.gtnh.aecategories.core.category.GenericMembershipService;
import dev.gtnh.aecategories.core.category.ItemKey;

import java.util.Collections;

/** CAT-04B group/memory persistence checks. */
public final class CategoryGroupSmokeTest {

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        GenericCategoryStore<ItemKey> tree = new GenericCategoryStore<ItemKey>();
        tree.addCategory("root", "Root", null, 0);
        GenericCategory<ItemKey> middle = tree.addCategory("middle", "Middle", "root", 1);
        tree.addCategory("leaf", "Leaf", "middle", 2);
        tree.removeCategory("middle");
        check("root".equals(tree.get("leaf").getParentId()), "middle removal promotes leaf to root parent");

        GenericCategoryStore<FluidKey> fluids = new GenericCategoryStore<FluidKey>();
        GenericCategory<FluidKey> fluid = fluids.addCategory("f", "Fluid", null, 0);
        FluidKey water = new FluidKey("water", "{T:300}");
        fluid.addExcludedItem(water);
        final boolean[] save = {false};
        CategorySaveHandler handler = new CategorySaveHandler() {
            public boolean save() { return save[0]; }
        };
        GenericMembershipService<FluidKey> service = new GenericMembershipService<FluidKey>(fluids, handler);
        GenericMembershipResult<FluidKey> failed = service.addManualItems("f", Collections.singletonList(water));
        check(!failed.changed && fluid.isExcluded(water) && !fluid.getManualItems().contains(water),
                "failed add restores non-empty exclusion set");
        save[0] = true;
        GenericMembershipResult<FluidKey> added = service.addManualItems("f", Collections.singletonList(water));
        check(added.changed && !fluid.isExcluded(water) && fluid.getManualItems().contains(water),
                "re-add clears local exclusion");

        CategoryGroupManager groups = new CategoryGroupManager();
        String defaultId = groups.getDefaultGroupId();
        CategoryGroup factory = groups.create("Factory");
        factory.getItem().addCategory("parts", "Parts", null, 0);
        factory.getFluid().addCategory("coolant", "Coolant", null, 0);
        factory.getEssentia().addCategory("aer", "Aer", null, 0);
        factory.getEssentia().get("aer").addManualItem(new EssentiaKey("Aer"));
        CategoryGroup magic = groups.create("Magic");
        magic.getItem().addCategory("parts", "Magic Parts", null, 0);

        TerminalGroupMap map = new TerminalGroupMap();
        TerminalKey east = new TerminalKey(0, 10, 64, 20, "EAST", "ae2:me_terminal");
        TerminalKey north = new TerminalKey(0, 10, 64, 20, "NORTH", "ae2:me_terminal");
        map.put(east, factory.getId());
        map.put(north, magic.getId());
        map.setWirelessLastGroupId(defaultId);

        String json = CategoryGroupPersistence.toJson(groups, map);
        CategoryGroupPersistence.Loaded loaded = CategoryGroupPersistence.fromJson(json);
        check(loaded.groups.get(factory.getId()) != null, "group id roundtrip");
        check(loaded.groups.get(magic.getId()).getItem().get("parts") != null, "item tree roundtrip");
        check(loaded.groups.get(factory.getId()).getFluid().get("coolant") != null,
                "fluid tree roundtrip");
        check(loaded.groups.get(factory.getId()).getEssentia().get("aer").getManualItems()
                .contains(new EssentiaKey("Aer")), "essentia key roundtrip");
        check(loaded.terminals.get(east).equals(factory.getId()), "east terminal memory");
        check(loaded.terminals.get(north).equals(magic.getId()), "north terminal memory");
        check(loaded.terminals.getWirelessLastGroupId().equals(defaultId), "wireless memory");
        check(loaded.groups.get(defaultId) != null, "default group retained");
        check(loaded.groups.remove(defaultId) == false, "default group protected");
        check(loaded.terminals.countReferences(factory.getId()) == 1, "reference API");
        System.out.println("CategoryGroupSmokeTest PASS");
    }
}
