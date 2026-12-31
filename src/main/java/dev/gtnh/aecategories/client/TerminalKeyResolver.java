package dev.gtnh.aecategories.client;

import appeng.api.parts.IPartHost;
import appeng.api.storage.ITerminalHost;
import appeng.helpers.WirelessTerminalGuiObject;
import appeng.parts.AEBasePart;
import dev.gtnh.aecategories.core.group.CategoryContextProvider;
import dev.gtnh.aecategories.core.group.TerminalKey;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

/** GUI binding and server-side verification must use the same part identifiers. */
public final class TerminalKeyResolver {
    private TerminalKeyResolver() {}

    public static CategoryContextProvider.Source sourceOf(ITerminalHost host) {
        if (host instanceof WirelessTerminalGuiObject) return CategoryContextProvider.Source.WIRELESS;
        return resolve(host) == null ? CategoryContextProvider.Source.UNKNOWN
                : CategoryContextProvider.Source.PHYSICAL;
    }

    public static TerminalKey resolve(ITerminalHost host) {
        if (!(host instanceof AEBasePart)) return null;
        try {
            AEBasePart part = (AEBasePart) host;
            IPartHost bus = part.getHost();
            ForgeDirection side = part.getSide();
            if (bus == null || side == null || side == ForgeDirection.UNKNOWN || bus.getPart(side) != part) return null;
            TileEntity tile = bus.getTile();
            if (tile == null || tile.isInvalid() || tile.getWorldObj() == null
                    || tile.getWorldObj() != Minecraft.getMinecraft().theWorld) return null;
            return new TerminalKey(tile.getWorldObj().provider.dimensionId,
                    tile.xCoord, tile.yCoord, tile.zCoord, side.name(), terminalType(host));
        } catch (RuntimeException | LinkageError unreadable) {
            return null;
        }
    }

    static String terminalType(Object part) {
        String name = part.getClass().getName();
        return name.equals("appeng.parts.reporting.PartTerminal") ? "ae2:me_terminal" : name;
    }
}
