package dev.gtnh.aecategories.client;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.gtnh.aecategories.client.storage.CategoryClientLifecycle;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;

/** Registers the optional client-side terminal replacement and category data lifecycle. */
@SideOnly(Side.CLIENT)
public final class ClientBootstrap {

    private static final CategoryClientLifecycle CATEGORY_LIFECYCLE =
            new CategoryClientLifecycle(CategoryClientStorage.get());
    private ClientBootstrap() {
    }

    private static boolean registered;

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        GuiOpenHandler.register();
        CraftingTerminalCategoryOverlay.register();
        FMLCommonHandler.instance().bus().register(CATEGORY_LIFECYCLE);
        TerminalLifecycleTracker tracker = new TerminalLifecycleTracker();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(tracker);
        FMLCommonHandler.instance().bus().register(tracker);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new CategoryIconRenderLifecycle());
    }
}
