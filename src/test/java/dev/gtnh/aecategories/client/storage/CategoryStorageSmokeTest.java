package dev.gtnh.aecategories.client.storage;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.gtnh.aecategories.core.category.CategoryStore;
import dev.gtnh.aecategories.core.category.ItemKey;
import dev.gtnh.aecategories.core.group.CategoryContextProvider.Source;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.CategoryGroupManager;
import dev.gtnh.aecategories.core.group.CategoryGroupPersistence;
import dev.gtnh.aecategories.core.group.TerminalGroupMap;
import dev.gtnh.aecategories.core.group.TerminalKey;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pure Java + Gson, no Minecraft or AE classes. Only accesses a temporary fake instance. */
public final class CategoryStorageSmokeTest {
    private static final TerminalKey KEY = new TerminalKey(-1, -17, 64, 3, "UP", "ae2:me_terminal");
    private static final TerminalKey OTHER = new TerminalKey(-1, -17, 64, 3, "WEST", "ae2:me_terminal");

    public static void main(String[] args) throws Exception {
        Path game = Files.createTempDirectory("cat04c-session-");
        try {
            sessions(game.toFile());
            corruption(game.toFile());
            evidence();
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.walk(game)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toArray(Path[]::new)) {
                    Files.delete(path);
                }
            }
        }
        System.out.println("CategoryStorageSmokeTest OK");
    }

    private static void sessions(File game) throws IOException {
        CategoryStorageSession s = new CategoryStorageSession() {
            @Override public void ensureCurrentContext() { /* explicit fake server transitions */ }
        };
        File a = new File(game, "saves/新的世界"), b = new File(game, "saves/新的世界 (1)");
        check(a.mkdirs() && b.mkdirs(), "fake saves");
        Path shared = new File(game, SaveDocument.RELATIVE).toPath();
        Files.createDirectories(shared.getParent());
        byte[] sentinel = "unowned shared document".getBytes(StandardCharsets.UTF_8);
        Files.write(shared, sentinel);
        s.open(new Object(), game, a.getName(), b);
        check(s.getContextKey() == null && !s.save(), "mismatched save handler");
        s.open(new Object(), game, "../saves/新的世界", a);
        check(s.getContextKey() == null && s.createGroup("x") == null, "traversal");
        s.open(new Object(), game, a.getName(), a);
        check(s.getNotice() != null && s.getGroups().size() == 1, "shared v4 ignored");
        String context = s.getGroupContextKey();
        String fallback = s.getCurrentGroupId();
        check(s.isDefaultGroup(fallback) && !s.removeGroup(fallback), "protected default");
        CategoryGroup group = s.createGroup("middle");
        String id = group.getId();
        check(s.createGroup("last") != null, "last");
        for (TerminalKey key : Arrays.asList(KEY, OTHER)) {
            s.bind(Source.PHYSICAL, key);
            check(s.switchGroup(id), "bind physical");
        }
        s.bind(Source.WIRELESS, null);
        check(s.switchGroup(id) && id.equals(s.getWirelessLastGroupId()) && s.countReferences(id) == 3,
                "both sides + wireless");
        check(s.getStore() == group.getItem() && s.getCurrentGroup() == group, "Item compatibility");
        s.setSelectedCategoryId("selected");
        List<CategoryGroup> order = s.getGroups();
        Object token = s.observationToken();
        Path file = new File(a, SaveDocument.RELATIVE).toPath();
        byte[] good = Files.readAllBytes(file);
        Files.write(file, sentinel);
        check(!s.removeGroup(id) && !s.removeConfirmed(token, Collections.singletonList(KEY)), "write fails");
        check(s.getGroups().equals(order) && group == s.getCurrentGroup() && s.countReferences(id) == 3
                && "selected".equals(s.getSelectedCategoryId()) && id.equals(s.getWirelessLastGroupId())
                && token == s.observationToken() && s.getContext().getSource() == Source.WIRELESS, "full rollback");
        check(Arrays.equals(sentinel, Files.readAllBytes(file)), "external edit untouched");
        Files.write(file, good);
        s.open(new Object(), game, b.getName(), b);
        check(s.getGroups().size() == 1 && s.getWirelessLastGroupId() == null
                && s.getPhysicalTerminalKeys().isEmpty() && s.getContext().getSource() == Source.UNKNOWN
                && CategoryStore.SYSTEM_ALL.equals(s.getSelectedCategoryId()), "isolated B");
        s.bind(Source.PHYSICAL, KEY);
        check(s.switchGroup(s.getCurrentGroupId()) && !s.removeConfirmed(token, Collections.singletonList(KEY))
                && s.getPhysicalTerminalKeys().contains(KEY), "late A evidence rejected");
        s.open(new Object(), game, a.getName(), a);
        check(!context.equals(s.getGroupContextKey()) && s.countReferences(id) == 3, "reloaded A");
        s.bind(Source.PHYSICAL, KEY);
        check(s.removeConfirmed(s.observationToken(), Collections.singletonList(KEY))
                && s.countReferences(id) == 2 && s.getPhysicalTerminalKeys().equals(Collections.singletonList(OTHER)),
                "remove only confirmed side");
        s.bind(Source.WIRELESS, null);
        check(s.removeGroup(id) && fallback.equals(s.getCurrentGroupId()) && s.countReferences(fallback) == 2
                && fallback.equals(s.getWirelessLastGroupId()), "redirect current and references");
        byte[] saved = Files.readAllBytes(file);
        s.getCurrentGroup().setName("pending");
        s.markDirty();
        Files.write(file, sentinel);
        s.open(new Object(), game, b.getName(), b);
        check(!"pending".equals(s.getCurrentGroupName()) && s.getPhysicalTerminalKeys().contains(KEY),
                "failed flush never leaks A into B");
        Files.write(file, saved);
        s.open(new Object(), game, a.getName(), a);
        check("pending".equals(s.getCurrentGroupName()) && s.save(), "recover failed dirty A only in A");
        s.close();
        check(!s.save() && s.getContextKey() == null && s.getPhysicalTerminalKeys().isEmpty(), "detached");
        Files.write(file, "{\"version\":99}".getBytes(StandardCharsets.UTF_8));
        s.open(new Object(), game, a.getName(), a);
        check(!s.save() && !s.removeGroup(id) && s.getSaveError() != null, "unsupported v4 successor");
        s.close();
        check(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).equals("{\"version\":99}")
                && Arrays.equals(sentinel, Files.readAllBytes(shared)), "unrecognized files preserved");
    }

    private static void corruption(File game) throws IOException {
        CategoryGroupManager manager = new CategoryGroupManager();
        manager.clearForLoad();
        CategoryGroup group = new CategoryGroup("g", "Group");
        group.getItem().addCategory("item", "Item", null, 0)
                .addManualItem(new ItemKey("test:item", 0, ""));
        group.getFluid().addCategory("fluid", "Fluid", null, 0);
        group.getEssentia().addCategory("essentia", "Essentia", null, 0);
        manager.addGroup(group);
        manager.setDefaultGroupId("g");
        String valid = CategoryGroupPersistence.toJson(manager, new TerminalGroupMap());
        File world = new File(game, "saves/corruption");
        if (!world.mkdirs()) throw new IOException("cannot create corruption fixture");
        File file = new File(world, SaveDocument.RELATIVE);
        if (!file.getParentFile().mkdirs()) throw new IOException("cannot create storage fixture");

        for (String domain : new String[]{"item", "fluid", "essentia"}) {
            JsonObject root = new JsonParser().parse(valid).getAsJsonObject();
            root.getAsJsonArray("groups").get(0).getAsJsonObject()
                    .getAsJsonObject(domain).remove("categories");
            byte[] broken = root.toString().getBytes(StandardCharsets.UTF_8);
            Files.write(file.toPath(), broken);
            CategoryStorageSession session = new CategoryStorageSession() {
                @Override public void ensureCurrentContext() { }
            };
            session.open(new Object(), game, world.getName(), world);
            check(session.getSaveError() != null, "missing " + domain + ".categories rejected");
            check(!session.save() && session.createGroup("should-not-write") == null,
                    "no write after " + domain + " corruption");
            session.close();
            check(Arrays.equals(broken, Files.readAllBytes(file.toPath())),
                    "corrupt " + domain + " file preserved");
        }

        JsonObject malformedMember = new JsonParser().parse(valid).getAsJsonObject();
        malformedMember.getAsJsonArray("groups").get(0).getAsJsonObject()
                .getAsJsonObject("fluid").getAsJsonArray("categories").get(0).getAsJsonObject()
                .getAsJsonArray("manual").add(new com.google.gson.JsonPrimitive("not-an-object"));
        byte[] broken = malformedMember.toString().getBytes(StandardCharsets.UTF_8);
        Files.write(file.toPath(), broken);
        CategoryStorageSession session = new CategoryStorageSession() {
            @Override public void ensureCurrentContext() { }
        };
        session.open(new Object(), game, world.getName(), world);
        check(session.getSaveError() != null, "malformed fluid member rejected");
        session.close();
        check(Arrays.equals(broken, Files.readAllBytes(file.toPath())), "malformed member preserved");

        JsonObject empty = new JsonParser().parse(valid).getAsJsonObject();
        for (String domain : new String[]{"item", "fluid", "essentia"}) {
            empty.getAsJsonArray("groups").get(0).getAsJsonObject()
                    .getAsJsonObject(domain).add("categories", new com.google.gson.JsonArray());
        }
        Files.write(file.toPath(), empty.toString().getBytes(StandardCharsets.UTF_8));
        CategoryStorageSession emptySession = new CategoryStorageSession() {
            @Override public void ensureCurrentContext() { }
        };
        emptySession.open(new Object(), game, world.getName(), world);
        check(emptySession.getSaveError() == null, "legal empty domain stores accepted");
        emptySession.close();

        JsonObject optional = new JsonParser().parse(valid).getAsJsonObject();
        JsonObject optionalCategory = optional.getAsJsonArray("groups").get(0).getAsJsonObject()
                .getAsJsonObject("item").getAsJsonArray("categories").get(0).getAsJsonObject();
        optionalCategory.remove("manual");
        optionalCategory.remove("excluded");
        Files.write(file.toPath(), optional.toString().getBytes(StandardCharsets.UTF_8));
        CategoryStorageSession optionalSession = new CategoryStorageSession() {
            @Override public void ensureCurrentContext() { }
        };
        optionalSession.open(new Object(), game, world.getName(), world);
        check(optionalSession.getSaveError() == null, "optional member fields remain compatible");
        optionalSession.close();
    }

    private static void evidence() {
        RemovalEvidence e = new RemovalEvidence();
        Object chunk = new Object(), other = new Object();
        e.sample(KEY, chunk, RemovalEvidence.Reading.ABSENT);
        e.unload(chunk);
        e.sample(KEY, chunk, RemovalEvidence.Reading.ABSENT);
        check(e.drain().isEmpty(), "unload breaks confirmation");
        e.sample(KEY, other, RemovalEvidence.Reading.ABSENT);
        check(e.drain().isEmpty(), "replacement chunk");
        e.sample(KEY, other, RemovalEvidence.Reading.ABSENT);
        e.unload(other);
        check(e.drain().isEmpty(), "unload cancels pending result");
        for (RemovalEvidence.Reading reading : Arrays.asList(RemovalEvidence.Reading.UNKNOWN, RemovalEvidence.Reading.PRESENT)) {
            e.sample(KEY, chunk, RemovalEvidence.Reading.ABSENT);
            e.sample(KEY, chunk, reading);
            e.sample(KEY, chunk, RemovalEvidence.Reading.ABSENT);
            check(e.drain().isEmpty(), "uncertain or present breaks confirmation");
        }
        e.sample(KEY, chunk, RemovalEvidence.Reading.ABSENT);
        check(e.drain().equals(Collections.singletonList(KEY)) && e.drain().isEmpty(), "one confirmation");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
