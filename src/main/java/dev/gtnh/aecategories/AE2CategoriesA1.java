package dev.gtnh.aecategories;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-side entry point for GTNH AE2 Advanced Categories. */
@Mod(modid = AE2CategoriesA1.MODID, name = "GTNH AE2 Advanced Categories",
        version = "1.1.3", acceptableRemoteVersions = "*")
public final class AE2CategoriesA1 {

    public static final String MODID = "aecategories";
    public static final String VERSION = "1.1.3";

    @EventHandler
    public void init(FMLInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide().isClient()) {
            registerClient();
        }
    }

    @SideOnly(Side.CLIENT)
    private void registerClient() {
        dev.gtnh.aecategories.client.ClientBootstrap.register();
    }
}
