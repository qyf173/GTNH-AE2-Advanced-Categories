package dev.gtnh.aecategories.client.storage;

import dev.gtnh.aecategories.core.text.Text;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.gtnh.aecategories.core.category.CategoryPersistence;
import dev.gtnh.aecategories.core.group.CategoryGroup;
import dev.gtnh.aecategories.core.group.CategoryGroupManager;
import dev.gtnh.aecategories.core.group.CategoryGroupPersistence;
import dev.gtnh.aecategories.core.group.TerminalGroupMap;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/** Only a verified overworld save handler can supply the document root. */
final class SaveDocument {
    static final String RELATIVE = "data/aecategories/category-groups.json";
    final File file;
    final String context;
    private final File game;
    private final File world;
    private byte[] baseline;
    CategoryGroupManager groups = new CategoryGroupManager();
    TerminalGroupMap terminals = new TerminalGroupMap();
    boolean dirty;
    String notice;

    SaveDocument(File game, String folder, File actual) throws IOException {
        if (game == null || actual == null || folder == null || folder.trim().isEmpty()
                || folder.equals(".") || folder.equals("..") || folder.contains("/")
                || folder.contains("\\") || folder.contains(":")) throw new IOException(Text.tr("无法确认存档名"));
        this.game = game.getCanonicalFile();
        world = new File(new File(this.game, "saves"), folder);
        if (!world.equals(actual.getCanonicalFile())) throw new IOException(Text.tr("存档目录不匹配"));
        file = new File(world, RELATIVE);
        context = "singleplayer:" + folder;
        verify();
    }

    private void verify() throws IOException {
        if (!world.isDirectory() || !world.equals(world.getCanonicalFile())
                || !file.equals(file.getCanonicalFile()) || Files.isSymbolicLink(file.toPath())) {
            throw new IOException(Text.tr("存档路径不可用或已改变: ") + world);
        }
    }

    private static byte[] read(File source) throws IOException {
        return Files.notExists(source.toPath(), LinkOption.NOFOLLOW_LINKS)
                ? null : Files.readAllBytes(source.toPath());
    }

    private static String decode(byte[] bytes) throws IOException {
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }

    void load() throws IOException {
        baseline = read(file);
        if (baseline != null) {
            String json = decode(baseline);
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            // Validate the current format before the lenient/repairing decoder.
            // Missing domains, categories arrays, members, or broken parents must
            // never turn into empty live state that a later save overwrites.
            try {
                CategoryGroupPersistence.validateV4(root);
            } catch (IllegalArgumentException invalid) {
                throw new IOException(Text.tr("分类存档内部结构损坏: ") + invalid.getMessage());
            }
            CategoryGroupPersistence.Loaded loaded = CategoryGroupPersistence.fromJson(json);
            // The general decoder may repair missing defaults and skip unrecognized records.
            // A live save must not silently persist those repairs over the original document.
            if (!root.has("groups") || root.getAsJsonArray("groups").size() != loaded.groups.getGroups().size()
                    || !root.has("defaultGroupId")
                    || !loaded.groups.getDefaultGroupId().equals(root.get("defaultGroupId").getAsString())
                    || (root.has("physical") && root.getAsJsonArray("physical").size() != loaded.terminals.keys().size())
                    || (root.has("wirelessLastGroupId") && loaded.terminals.getWirelessLastGroupId() == null)) {
                throw new IOException(Text.tr("v4 分类记录不完整或引用无效"));
            }
            groups = loaded.groups;
            terminals = loaded.terminals;
            return;
        }
        // The old server.getFile(...) location was shared by every world. Never guess its owner.
        if (new File(game, RELATIVE).isFile()) {
            notice = Text.tr("检测到游戏目录中的旧共享分类文件，无法确认所属存档，未自动导入。");
        }
        File legacy = CategoryPersistence.fileForContext(game, context);
        if (legacy.isFile()) {
            // The legacy sanitizer collapses non-ASCII characters, spaces, etc. to underscores.
            String folder = world.getName();
            if (!folder.matches("[A-Za-z0-9.-]+")) {
                notice = (notice == null ? "" : notice) + Text.tr("旧配置路径可能重名，未自动导入。");
                return;
            }
            CategoryGroup group = new CategoryGroup("default", CategoryGroupManager.DEFAULT_NAME,
                    CategoryPersistence.fromJson(decode(Files.readAllBytes(legacy.toPath()))));
            groups.clearForLoad();
            groups.addGroup(group);
            groups.setDefaultGroupId(group.getId());
            dirty = true;
        }
    }

    void checkBaseline() throws IOException {
        if (!Arrays.equals(baseline, read(file))) throw new IOException(Text.tr("分类文件已在外部变更，已停止写入"));
    }

    void write(CategoryGroupManager nextGroups, TerminalGroupMap nextMap) throws IOException {
        verify();
        byte[] bytes = CategoryGroupPersistence.toJson(nextGroups, nextMap).getBytes(StandardCharsets.UTF_8);
        if (Arrays.equals(bytes, baseline)) {
            checkBaseline();
            dirty = false;
            groups = nextGroups;
            terminals = nextMap;
            return;
        }
        Path target = file.toPath();
        Files.createDirectories(target.getParent());
        verify();
        Path temp = Files.createTempFile(target.getParent(), "category-groups-", ".tmp");
        try {
            Files.write(temp, bytes);
            checkBaseline();
            if (baseline != null) {
                Files.copy(target, target.resolveSibling("category-groups.json.bak"), StandardCopyOption.REPLACE_EXISTING);
                // Never retry a failed replacement with a destructive non-atomic move.
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temp, target);
            }
        } catch (IOException | RuntimeException failure) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) { /* preserve original error */ }
            throw failure;
        }
        baseline = bytes;
        dirty = false;
        groups = nextGroups;
        terminals = nextMap;
    }
}
