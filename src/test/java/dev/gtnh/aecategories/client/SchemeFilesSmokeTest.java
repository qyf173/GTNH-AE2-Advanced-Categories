package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.scheme.CategoryScheme;

/** Loads the shipping built-in preset through the real import path. */
public final class SchemeFilesSmokeTest {
    public static void main(String[] args) {
        CategoryScheme scheme = SchemeFiles.builtin();
        if (scheme == null) throw new AssertionError("built-in preset did not load");
        if (!scheme.builtin) throw new AssertionError("built-in flag not set");
        if (!"内置".equals(scheme.sourceFile)) throw new AssertionError("built-in source marker missing");
        if (scheme.itemCount() != 190) throw new AssertionError("item count: " + scheme.itemCount());
        if (scheme.fluidCount() != 56) throw new AssertionError("fluid count: " + scheme.fluidCount());
        if (scheme.essentiaCount() != 0) throw new AssertionError("essentia count: " + scheme.essentiaCount());
        if (scheme.ruleCount() != 2) throw new AssertionError("rule count: " + scheme.ruleCount());
        System.out.println("SchemeFilesSmokeTest OK: " + scheme.name + " / " + scheme.itemCount()
                + " item categories / " + scheme.fluidCount() + " fluid categories");
    }
}
