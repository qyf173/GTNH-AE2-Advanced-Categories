package dev.gtnh.aecategories.client.storage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.gtnh.aecategories.client.AttributeIndex;
import dev.gtnh.aecategories.client.CategoryIconRenderer;

/** Observe the actual client connection on its own thread, not a potentially late Netty disconnect. */
@SideOnly(Side.CLIENT)
public final class CategoryClientLifecycle {
    private final CategoryClientStorage storage;
    private long lastSession = -1;

    public CategoryClientLifecycle(CategoryClientStorage storage) {
        this.storage = storage;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        boolean attached = storage.getContextKey() != null;
        long session = attached ? storage.generation() : -1;
        if (session != lastSession) {
            AttributeIndex.INSTANCE.reset();
            CategoryIconRenderer.clearCache();
            lastSession = session;
        }
        if (attached) AttributeIndex.INSTANCE.tick();
    }
}
