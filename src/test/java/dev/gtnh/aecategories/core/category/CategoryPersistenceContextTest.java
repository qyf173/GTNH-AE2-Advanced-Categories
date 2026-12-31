package dev.gtnh.aecategories.core.category;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** Context isolation and write-failure tests for CAT-02 persistence wiring. */
public final class CategoryPersistenceContextTest {

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) throws Exception {
        File root = Files.createTempDirectory("aecat-context").toFile();
        File worldA = CategoryPersistence.fileForContext(root, "singleplayer:World A");
        File worldB = CategoryPersistence.fileForContext(root, "server:example.org:25565");
        check(!worldA.getAbsolutePath().equals(worldB.getAbsolutePath()), "context files differ");
        check(worldA.getAbsolutePath().startsWith(root.getAbsolutePath()), "world A under game dir");
        check(worldB.getAbsolutePath().startsWith(root.getAbsolutePath()), "world B under game dir");

        CategoryStore a = new CategoryStore();
        a.addCategory("a-only", "A only", null, 0);
        CategoryStore b = new CategoryStore();
        b.addCategory("b-only", "B only", null, 0);
        CategoryPersistence.save(worldA, a);
        CategoryPersistence.save(worldB, b);
        check(CategoryPersistence.load(worldA).store.get("a-only") != null, "world A loaded");
        check(CategoryPersistence.load(worldA).store.get("b-only") == null, "world A isolated");
        check(CategoryPersistence.load(worldB).store.get("b-only") != null, "world B loaded");
        check(CategoryPersistence.load(worldB).store.get("a-only") == null, "world B isolated");

        // A context token must not escape the config directory.
        File traversal = CategoryPersistence.fileForContext(root, "..");
        check(traversal.getAbsolutePath().startsWith(root.getAbsolutePath()),
                "dot-dot context must not escape");

        // Save failure must throw and must not be treated as success.
        File regularFile = File.createTempFile("aecat-not-a-directory", ".tmp");
        boolean failed = false;
        try {
            CategoryPersistence.save(new File(regularFile, "categories.json"), a);
        } catch (IOException expected) {
            failed = true;
        }
        check(failed, "save failure is reported");
        check(!new File(regularFile, "categories.json").exists(), "failed save writes nothing");

        regularFile.delete();
        deleteTree(root);
        System.out.println("CategoryPersistenceContextTest: ALL CHECKS PASSED");
        System.out.println("save isolation, context path safety, write failure: OK");
    }

    private static void deleteTree(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        file.delete();
    }
}
