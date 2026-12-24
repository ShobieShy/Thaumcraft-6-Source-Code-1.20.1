package thaumcraft.common.lib.network.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * PacketFXScanSource - Visual effect for ore/resource scanning.
 * Used by sounding tools to highlight ore veins.
 *
 * Server -> Client
 */
public class PacketFXScanSource {

    private final long loc;
    private final int size;

    public PacketFXScanSource(BlockPos pos, int size) {
        this.loc = pos.asLong();
        this.size = size;
    }

    private PacketFXScanSource(long loc, int size) {
        this.loc = loc;
        this.size = size;
    }

    public static void encode(PacketFXScanSource packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.loc);
        buffer.writeByte(packet.size);
    }

    public static PacketFXScanSource decode(FriendlyByteBuf buffer) {
        long loc = buffer.readLong();
        int size = buffer.readByte();
        return new PacketFXScanSource(loc, size);
    }

    public static void handle(PacketFXScanSource packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleScanSource(packet.loc, packet.size)));
        ctx.setPacketHandled(true);
    }
}
