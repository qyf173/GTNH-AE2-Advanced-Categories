package dev.gtnh.aecategories.client.storage;

import appeng.api.storage.ITerminalHost;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.gtnh.aecategories.client.TerminalKeyResolver;
import dev.gtnh.aecategories.core.group.CategoryContextProvider.Source;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.WorldServer;

/** Only the client thread may touch session state. Never open a save handler to discover its path. */
@SideOnly(Side.CLIENT)
public final class CategoryClientStorage extends CategoryStorageSession {
    private static final CategoryClientStorage INSTANCE = new CategoryClientStorage();
    private NetworkManager connection;

    private CategoryClientStorage() {}
    public static CategoryClientStorage get() { return INSTANCE; }

    public void bindTerminal(ITerminalHost host) {
        Source source = TerminalKeyResolver.sourceOf(host);
        bind(source, source == Source.PHYSICAL ? TerminalKeyResolver.resolve(host) : null);
    }

    public void saveOnDisconnect() {
        connection = null;
        close();
    }

    @Override
    public void ensureCurrentContext() {
        Minecraft mc = Minecraft.getMinecraft();
        IntegratedServer server = mc != null && mc.theWorld != null && mc.isSingleplayer()
                ? mc.getIntegratedServer() : null;
        NetHandlerPlayClient handler = server == null ? null : mc.getNetHandler();
        NetworkManager network = handler == null ? null : handler.getNetworkManager();
        if (network == null || !network.isChannelOpen() || !network.isLocalChannel()
                || !server.isServerRunning() || server.getPublic()) {
            saveOnDisconnect();
            return;
        }
        if (connection != network) saveOnDisconnect();
        if (owns(server)) return;
        WorldServer[] worlds = server.worldServers;
        WorldServer root = worlds == null || worlds.length == 0 ? null : worlds[0];
        if (root == null || root.func_73046_m() != server || root.provider == null || root.provider.dimensionId != 0
                || root.getSaveHandler() == null) {
            saveOnDisconnect();
            return;
        }
        connection = network;
        open(server, mc.mcDataDir, server.getFolderName(), root.getSaveHandler().getWorldDirectory());
    }
}
