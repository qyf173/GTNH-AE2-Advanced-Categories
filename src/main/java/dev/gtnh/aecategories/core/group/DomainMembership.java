package dev.gtnh.aecategories.core.group;

import dev.gtnh.aecategories.core.category.*;
import java.util.Collections;

/** Only the selected domain of this space may receive a member. */
public final class DomainMembership {
    private DomainMembership() {}

    public static boolean accepts(CategoryGroup space, String id, CategoryKey key) {
        if (key instanceof FluidKey) return space.getFluid().accepts(id, (FluidKey) key);
        if (key instanceof EssentiaKey) return space.getEssentia().accepts(id, (EssentiaKey) key);
        throw new IllegalArgumentException("Item needs an ItemView");
    }

    public static boolean acceptsSelection(CategoryGroup space, java.util.Collection<String> ids,
            boolean intersection, CategoryKey key) {
        if (key instanceof FluidKey) return space.getFluid().acceptsSelection(ids, intersection, (FluidKey) key);
        if (key instanceof EssentiaKey) return space.getEssentia().acceptsSelection(ids, intersection, (EssentiaKey) key);
        throw new IllegalArgumentException("Item needs an ItemView");
    }

    public static GenericMembershipResult<?> add(CategoryGroup space, CategoryDomain domain,
            String id, CategoryKey key, CategorySaveHandler save) {
        if (domain == CategoryDomain.FLUID && key instanceof FluidKey) {
            return new GenericMembershipService<>(space.getFluid(), save)
                    .addManualItems(id, Collections.singletonList((FluidKey) key));
        }
        if (domain == CategoryDomain.ESSENTIA && key instanceof EssentiaKey) {
            return new GenericMembershipService<>(space.getEssentia(), save)
                    .addManualItems(id, Collections.singletonList((EssentiaKey) key));
        }
        throw new IllegalArgumentException("wrong stack domain");
    }
}
