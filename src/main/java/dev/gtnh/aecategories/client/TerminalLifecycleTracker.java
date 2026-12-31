package dev.gtnh.aecategories.client;

import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.util.Platform;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.gtnh.aecategories.client.storage.CategoryClientStorage;
import dev.gtnh.aecategories.client.storage.RemovalEvidence;
import dev.gtnh.aecategories.client.storage.RemovalEvidence.Reading;
import dev.gtnh.aecategories.core.group.TerminalKey;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import java.util.List;

/** AE wrench/part changes need not fire a BreakEvent. Sample only already-loaded server chunks. */
@SideOnly(Side.CLIENT)
public final class TerminalLifecycleTracker {
    private static final class Watch {
        final IntegratedServer server;
        final Object token;
        final List<TerminalKey> keys;
        final RemovalEvidence evidence = new RemovalEvidence();

        Watch(IntegratedServer server, Object token, List<TerminalKey> keys) {
            this.server = server;
            this.token = token;
            this.keys = keys;
        }
    }

    private volatile Watch watch;
    private int serverTicks;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        CategoryClientStorage storage = CategoryClientStorage.get();
        if (storage.getContextKey() == null) {
            watch = null;
            return;
        }
        IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();
        Object token = storage.observationToken();
        Watch current = watch;
        if (current == null || current.token != token || current.server != server) {
            watch = new Watch(server, token, storage.getPhysicalTerminalKeys());
            return;
        }
        List<TerminalKey> absent = current.evidence.drain();
        if (!absent.isEmpty()) storage.removeConfirmed(token, absent);
    }

    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload event) {
        Watch current = watch;
        if (current != null && !event.world.isRemote) current.evidence.unload(event.getChunk());
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        Watch current = watch;
        if (current != null && event.world instanceof WorldServer
                && ((WorldServer) event.world).func_73046_m() == current.server) watch = null;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++serverTicks % 5 != 0) return;
        Watch current = watch;
        if (current == null || current.server != MinecraftServer.getServer()
                || !current.server.isServerRunning() || current.server.getPublic()) return;
        for (TerminalKey key : current.keys) {
            Chunk chunk = null;
            Reading reading = Reading.UNKNOWN;
            try {
                // getWorld is a map lookup; worldServerForDimension/provideChunk may force a load.
                WorldServer world = DimensionManager.getWorld(key.getDimension());
                if (world != null && world.func_73046_m() == current.server && !world.isRemote
                        && world.provider.dimensionId == key.getDimension() && world.theChunkProviderServer != null) {
                    int cx = key.getX() >> 4, cz = key.getZ() >> 4;
                    chunk = (Chunk) world.theChunkProviderServer.loadedChunkHashMap.getValueByKey(
                            ChunkCoordIntPair.chunkXZ2Int(cx, cz));
                    if (chunk != null && chunk.worldObj == world && chunk.isChunkLoaded && !chunk.isEmpty()
                            && chunk.xPosition == cx && chunk.zPosition == cz) reading = inspect(chunk, key);
                }
            } catch (RuntimeException | LinkageError unreadable) {
                // Invalid/custom parts and unavailable integrations cannot prove absence.
            }
            current.evidence.sample(key, chunk, reading);
        }
    }

    private static Reading inspect(Chunk chunk, TerminalKey key) {
        ForgeDirection side = ForgeDirection.valueOf(key.getSide());
        int x = key.getX() & 15, y = key.getY(), z = key.getZ() & 15;
        if (side == ForgeDirection.UNKNOWN || y < 0 || y >= 256) return Reading.UNKNOWN;
        // A normal world.getTileEntity lookup can create a tile. Inspect the existing map instead.
        TileEntity tile = (TileEntity) chunk.chunkTileEntityMap.get(new ChunkPosition(x, y, z));
        if (tile == null) {
            return chunk.getBlock(x, y, z).hasTileEntity(chunk.getBlockMetadata(x, y, z))
                    ? Reading.UNKNOWN : Reading.ABSENT;
        }
        if (tile.isInvalid() || tile.getWorldObj() != chunk.worldObj || tile.xCoord != key.getX()
                || tile.yCoord != y || tile.zCoord != key.getZ()) return Reading.UNKNOWN;
        IPart part = Platform.getPartFromTE(tile, side);
        if (part == null) return tile instanceof IPartHost ? Reading.ABSENT : Reading.UNKNOWN;
        return key.getPartType().equals(TerminalKeyResolver.terminalType(part)) ? Reading.PRESENT : Reading.ABSENT;
    }
}
