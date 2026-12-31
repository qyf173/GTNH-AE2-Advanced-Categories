package dev.gtnh.aecategories.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraftforge.client.event.TextureStitchEvent;

/** Drops resolved icon stacks when resource packs rebuild the item atlas. */
@SideOnly(Side.CLIENT)
public final class CategoryIconRenderLifecycle {
    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Post event) {
        CategoryIconRenderer.clearCache();
    }
}
