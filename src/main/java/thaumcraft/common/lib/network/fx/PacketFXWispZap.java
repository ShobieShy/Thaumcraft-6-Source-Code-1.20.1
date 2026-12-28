package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * Packet to spawn a wisp zap lightning effect between two entities.
 * Used when wisps attack their targets.
 */
public class PacketFXWispZap implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXWispZap> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxwispzap"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXWispZap> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXWispZap::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private final int sourceEntityId;
    private final int targetEntityId;

    public PacketFXWispZap(int sourceEntityId, int targetEntityId) {
        this.sourceEntityId = sourceEntityId;
        this.targetEntityId = targetEntityId;
    }

    public static void encode(PacketFXWispZap packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.sourceEntityId);
        buf.writeInt(packet.targetEntityId);
    }

    public static PacketFXWispZap decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketFXWispZap(buf.readInt(), buf.readInt());
    }

    public static void handle(PacketFXWispZap packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            int source = packet.sourceEntityId;
            int target = packet.targetEntityId;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleWispZapFx(source, target));
        });
        
    }
}
