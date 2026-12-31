package dev.gtnh.aecategories.core.category;

import dev.gtnh.aecategories.core.filter.CategoryFilterSmokeTest;

/** Runs the existing main()-style Item regressions under Gradle. */
public final class Cat04aLegacySmokeSuite {
    public static void main(String[] args) throws Exception {
        CategoryDataSafetyTest.main(args);
        CategoryEngineSmokeTest.main(args);
        CategoryMembershipSmokeTest.main(args);
        CategoryPersistenceContextTest.main(args);
        CategoryFilterSmokeTest.main(args);
        System.out.println("Cat04aLegacySmokeSuite PASS");
    }
}
