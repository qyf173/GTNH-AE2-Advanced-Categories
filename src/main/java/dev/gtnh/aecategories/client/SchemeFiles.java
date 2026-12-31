package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import dev.gtnh.aecategories.core.scheme.CategoryScheme;
import net.minecraft.client.Minecraft;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Local, user-visible scheme directory and built-in preset reader. */
public final class SchemeFiles {

    public static final String EXT = ".aecat";
    public static final String BUILTIN = "/assets/aecategories/schemes/gtnh-voltage-12.aecat";

    private SchemeFiles() {}

    public static File directory() {
        File mc = Minecraft.getMinecraft() == null ? new File(".") : Minecraft.getMinecraft().mcDataDir;
        File dir = new File(new File(new File(mc, "config"), "aecategories"), "schemes");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static String safeFileName(String name) {
        String value = name == null ? "" : name.trim();
        value = value.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (value.isEmpty()) value = "category-scheme";
        if (value.length() > 80) value = value.substring(0, 80);
        return value;
    }

    public static File write(CategoryScheme scheme) throws Exception {
        File dir = directory();
        String base = safeFileName(scheme.name);
        File target = new File(dir, base + EXT);
        int suffix = 2;
        while (target.exists()) target = new File(dir, base + " (" + suffix++ + ")" + EXT);
        File tmp = new File(dir, target.getName() + ".tmp");
        Files.write(tmp.toPath(), scheme.toJson().getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception atomicFailure) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return target;
    }

    public static List<File> externalFiles() {
        File[] files = directory().listFiles();
        List<File> out = new ArrayList<File>();
        if (files != null) for (File file : files) {
            if (file.isFile() && file.getName().toLowerCase().endsWith(EXT)) out.add(file);
        }
        java.util.Collections.sort(out, new Comparator<File>() {
            @Override public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); }
        });
        return out;
    }

    public static String readFile(File file) throws Exception {
        if (file == null || !file.isFile() || file.length() <= 0 || file.length() > CategoryScheme.MAX_BYTES) {
            throw new IllegalArgumentException(Text.tr("方案文件为空或过大，上限 ")
                    + CategoryScheme.MAX_BYTES + Text.tr(" 字节"));
        }
        byte[] bytes = new byte[(int) file.length()];
        FileInputStream in = new FileInputStream(file);
        try {
            int offset = 0;
            while (offset < bytes.length) {
                int read = in.read(bytes, offset, bytes.length - offset);
                if (read < 0) break;
                offset += read;
            }
        } finally {
            in.close();
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static CategoryScheme builtin() {
        try {
            InputStream in = SchemeFiles.class.getResourceAsStream(BUILTIN);
            if (in == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
                if (out.size() > CategoryScheme.MAX_BYTES) return null;
            }
            in.close();
            CategoryScheme scheme = CategoryScheme.fromJson(new String(out.toByteArray(), StandardCharsets.UTF_8));
            scheme.builtin = true;
            scheme.sourceFile = "内置";
            return scheme;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void openDirectory() {
        try {
            java.awt.Desktop.getDesktop().open(directory());
        } catch (Throwable ignored) {
        }
    }
}
