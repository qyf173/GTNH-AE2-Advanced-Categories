package dev.gtnh.aecategories.client;

import appeng.api.storage.ITerminalHost;
import appeng.client.gui.AEBaseGui;
import appeng.client.gui.implementations.GuiMEMonitorable;
import appeng.container.implementations.ContainerMEMonitorable;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Replaces only the ordinary ME item terminal. Crafting, portable, pattern,
 * wireless and fluid terminals are deliberately not touched by UI-03C.
 */
public final class GuiOpenHandler {

    private static final GuiOpenHandler INSTANCE = new GuiOpenHandler();

    private GuiOpenHandler() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        System.out.println("[aecategories-ui03c] GuiOpenHandler registered");
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.gui == null || event.gui.getClass() != GuiMEMonitorable.class) {
            return;
        }
        GuiMEMonitorable old = (GuiMEMonitorable) event.gui;
        if (!(old.inventorySlots instanceof ContainerMEMonitorable)) {
            System.out.println("[aecategories-ui03c] skip: inventorySlots is not ContainerMEMonitorable");
            return;
        }
        ContainerMEMonitorable container = (ContainerMEMonitorable) old.inventorySlots;
        Object target = container.getTarget();
        if (!(target instanceof ITerminalHost)) {
            System.out.println("[aecategories-ui03c] skip: container target is not ITerminalHost: "
                    + (target == null ? "null" : target.getClass().getName()));
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!mc.isSingleplayer() || mc.getIntegratedServer() == null || mc.getIntegratedServer().getPublic()) return;
        if (mc.thePlayer == null) {
            System.out.println("[aecategories-ui03c] skip: no client player");
            return;
        }
        if (mc.currentScreen == old) {
            System.out.println("[aecategories-ui03c] skip: event GUI is already the current screen");
            return;
        }
        if (mc.currentScreen instanceof GuiCategoryTerminal
                && ((GuiCategoryTerminal) mc.currentScreen).inventorySlots == container) {
            System.out.println("[aecategories-ui03c] skip: same container already shown by category GUI");
            return;
        }

        // AEBaseGui consumes the global switchingGuis flag in its constructor.
        // The native GUI was constructed before this event, so transfer its
        // sub-GUI state into the replacement constructor and always restore the
        // previous global value, including on construction failure.
        final boolean wasSubGui = old.isSubGui();
        final boolean previousSwitchingGuis = AEBaseGui.isSwitchingGuis();
        try {
            AEBaseGui.setSwitchingGuis(wasSubGui);
            event.gui = new GuiCategoryTerminal(mc.thePlayer.inventory, (ITerminalHost) target, container);
            System.out.println("[aecategories-ui03c] replaced GuiMEMonitorable; container="
                    + container.getClass().getName() + "; windowId=" + container.windowId
                    + "; subGui=" + wasSubGui);
        } catch (Throwable t) {
            // Never let the probe break the native terminal. Leave event.gui untouched.
            System.out.println("[aecategories-ui03c] replacement failed: " + t);
            t.printStackTrace();
        } finally {
            AEBaseGui.setSwitchingGuis(previousSwitchingGuis);
        }
    }
}
