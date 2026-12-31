package dev.gtnh.aecategories.core.group;

import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.EssentiaKey;
import dev.gtnh.aecategories.core.category.FluidKey;
import dev.gtnh.aecategories.core.category.GenericCategoryStore;

/** One named classification space with three isolated domain trees. */
public final class CategoryGroup {

    private final String id;
    private String name;
    private final CategoryStore item;
    private final GenericCategoryStore<FluidKey> fluid = new GenericCategoryStore<FluidKey>();
    private final GenericCategoryStore<EssentiaKey> essentia = new GenericCategoryStore<EssentiaKey>();

    public CategoryGroup(String id, String name) {
        this(id, name, new CategoryStore());
    }

    public CategoryGroup(String id, String name, CategoryStore item) {
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("id must not be empty");
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("name must not be empty");
        if (item == null) throw new IllegalArgumentException("item store must not be null");
        this.id = id;
        this.name = name;
        this.item = item;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    public void setName(String value) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("name must not be empty");
        this.name = value;
    }

    public CategoryStore getItem() { return item; }
    public GenericCategoryStore<FluidKey> getFluid() { return fluid; }
    public GenericCategoryStore<EssentiaKey> getEssentia() { return essentia; }
}
