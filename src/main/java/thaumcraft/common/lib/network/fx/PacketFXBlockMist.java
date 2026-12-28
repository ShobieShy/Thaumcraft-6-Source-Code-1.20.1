package thaumcraft.common.lib.network.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * PacketFXBlockMist - Misty/foggy particle effect at a block.
 * Used for various mystical effects on blocks like infusion pedestals,
 * flux goo, or magical fog.
 *
 * Server -> Client
 */
public class PacketFXBlockMist implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXBlockMist> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxblockmist"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXBlockMist> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXBlockMist::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private final long loc;
    private final int color;

    public PacketFXBlockMist(BlockPos pos, int color) {
        this.loc = pos.asLong();
        this.color = color;
    }

    private PacketFXBlockMist(long loc, int color) {
        this.loc = loc;
        this.color = color;
    }

    public static void encode(PacketFXBlockMist packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.loc);
        buffer.writeInt(packet.color);
    }

    public static PacketFXBlockMist decode(FriendlyByteBuf buffer) {
        long loc = buffer.readLong();
        int color = buffer.readInt();
        return new PacketFXBlockMist(loc, color);
    }

    public static void handle(PacketFXBlockMist packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            long loc = packet.loc;
            int color = packet.color;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleBlockMistFx(loc, color));
        });
        
    }
}
