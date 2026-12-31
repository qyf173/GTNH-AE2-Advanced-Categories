package dev.gtnh.aecategories;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import cpw.mods.fml.common.Mod;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Keeps @Mod, VERSION and mcmod.info on the same display name/version. */
public final class ModMetadataSmokeTest {
    public static void main(String[] args) throws Exception {
        Mod mod = AE2CategoriesA1.class.getAnnotation(Mod.class);
        if (mod == null) throw new AssertionError("@Mod annotation missing");
        if (!mod.name().startsWith("GTNH")) throw new AssertionError("old display name: " + mod.name());
        if (!AE2CategoriesA1.VERSION.equals(mod.version())) {
            throw new AssertionError("@Mod version " + mod.version() + " != VERSION " + AE2CategoriesA1.VERSION);
        }
        InputStreamReader reader = new InputStreamReader(
                ModMetadataSmokeTest.class.getResourceAsStream("/mcmod.info"), StandardCharsets.UTF_8);
        try {
            JsonArray array = new JsonParser().parse(reader).getAsJsonArray();
            String infoVersion = array.get(0).getAsJsonObject().get("version").getAsString();
            String infoName = array.get(0).getAsJsonObject().get("name").getAsString();
            if (!AE2CategoriesA1.VERSION.equals(infoVersion)) {
                throw new AssertionError("mcmod.info version " + infoVersion + " != VERSION " + AE2CategoriesA1.VERSION);
            }
            if (!mod.name().equals(infoName)) {
                throw new AssertionError("mcmod.info name " + infoName + " != @Mod name " + mod.name());
            }
            System.out.println("ModMetadataSmokeTest OK: " + mod.name() + " " + mod.version());
        } finally {
            reader.close();
        }
    }
}
