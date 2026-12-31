package dev.gtnh.aecategories.core.group;

import dev.gtnh.aecategories.core.category.*;
import static dev.gtnh.aecategories.core.category.CategoryDomain.*;

public final class DomainSwitchTest {
    private static int checks;
    private static void check(boolean ok) { if (!ok) throw new AssertionError("domain case " + checks); checks++; }
    public static void main(String[] args) {
        int i=DomainSwitch.bit(ITEM), f=DomainSwitch.bit(FLUID), e=DomainSwitch.bit(ESSENTIA);
        DomainSwitch modes = new DomainSwitch();
        check(modes.update(i|f|e)==ITEM);
        check(modes.update(f|e)==FLUID);
        check(modes.update(e)==ESSENTIA);
        check(modes.update(e|f)==FLUID);
        check(modes.update(e|f)==FLUID);
        check(modes.update(0)==FLUID);
        check(modes.update(i)==ITEM);
        check(new DomainSwitch().update(e)==ESSENTIA);
        CategoryGroupManager manager = new CategoryGroupManager();
        CategoryGroup a=manager.getDefault(), b=manager.create("other");
        for (CategoryGroup g : manager.getGroups()) {
            g.getItem().addCategory("same", "A", null, 1);
            g.getFluid().addCategory("same", "A", null, 1);
            g.getEssentia().addCategory("same", "A", null, 1);
        }
        FluidKey water=new FluidKey("water", "");
        EssentiaKey aqua=new EssentiaKey("water");
        check(DomainMembership.add(a, FLUID,"same",water,()->true).changed);
        check(!DomainMembership.accepts(a,"same",aqua));
        check(!DomainMembership.accepts(b,"same",water));
        check(DomainMembership.add(a, ESSENTIA,"same",aqua,()->true).changed);
        check(a.getItem().get("same").getManualItems().isEmpty());
        try { DomainMembership.add(a, FLUID,"same",aqua,()->true); throw new AssertionError("wrong domain"); }
        catch (IllegalArgumentException expected) { checks++; }
        String data=CategoryGroupPersistence.toJson(manager,new TerminalGroupMap());
        try {
            CategoryGroupPersistence.fromJson(data.replace("\"domain\":\"fluid\"", "\"domain\":\"item\""));
            throw new AssertionError("cross-domain JSON was accepted");
        } catch (IllegalArgumentException expected) { checks++; }
        CategoryGroup loaded=CategoryGroupPersistence.fromJson(data).groups.getDefault();
        check(DomainMembership.accepts(loaded,"same",water));
        check(DomainMembership.accepts(loaded,"same",aqua));
        check(!DomainMembership.accepts(loaded,CategoryStore.SYSTEM_UNCATEGORIZED,aqua));
        check(!DomainMembership.accepts(loaded,"same",new FluidKey("water","tag")));
        System.out.println("DomainSwitchTest PASS: " + checks);
    }
}
