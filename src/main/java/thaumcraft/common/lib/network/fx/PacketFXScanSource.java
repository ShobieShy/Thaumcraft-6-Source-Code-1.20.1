package thaumcraft.common.lib.network.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * PacketFXScanSource - Visual effect for ore/resource scanning.
 * Used by sounding tools to highlight ore veins.
 *
 * Server -> Client
 */
public class PacketFXScanSource implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXScanSource> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxscansource"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXScanSource> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXScanSource::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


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

    public static void handle(PacketFXScanSource packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleScanSource(packet.loc, packet.size)));
        
    }
}
