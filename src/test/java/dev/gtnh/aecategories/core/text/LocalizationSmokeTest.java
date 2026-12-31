package dev.gtnh.aecategories.core.text;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

/** Checks that the two shipped language tables contain the same non-empty keys. */
public final class LocalizationSmokeTest {
    public static void main(String[] args) throws Exception {
        Map<String, String> en = load("/assets/aecategories/lang/en_US.lang");
        Map<String, String> zh = load("/assets/aecategories/lang/zh_CN.lang");
        if (en.isEmpty()) throw new AssertionError("en_US.lang is empty");
        if (!en.keySet().equals(zh.keySet())) throw new AssertionError("language key sets differ");
        if (!en.containsKey(Text.key("默认"))) throw new AssertionError("default space key missing");
        if (!en.containsKey(Text.key("分类管理"))) throw new AssertionError("manager title key missing");
        for (Map.Entry<String, String> entry : en.entrySet()) {
            if (entry.getKey().isEmpty() || entry.getValue().trim().isEmpty()) {
                throw new AssertionError("empty English entry: " + entry.getKey());
            }
            if (zh.get(entry.getKey()).trim().isEmpty()) {
                throw new AssertionError("empty Chinese entry: " + entry.getKey());
            }
        }
        System.out.println("LocalizationSmokeTest OK: " + en.size() + " keys per language");
    }

    private static Map<String, String> load(String resource) throws Exception {
        InputStream in = LocalizationSmokeTest.class.getResourceAsStream(resource);
        if (in == null) throw new AssertionError("missing resource " + resource);
        Map<String, String> result = new LinkedHashMap<String, String>();
        try (Scanner scanner = new Scanner(in, StandardCharsets.UTF_8.name())) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                int split = line.indexOf('=');
                if (split <= 0) throw new AssertionError("bad language line: " + line);
                String key = line.substring(0, split);
                if (result.put(key, line.substring(split + 1)) != null) {
                    throw new AssertionError("duplicate key: " + key);
                }
            }
        }
        return result;
    }
}
