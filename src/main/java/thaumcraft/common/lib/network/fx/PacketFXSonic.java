package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * PacketFXSonic - Sonic boom visual effect.
 * Used by the sonic focus and other sonic-based effects.
 *
 * Server -> Client
 */
public class PacketFXSonic implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXSonic> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxsonic"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXSonic> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXSonic::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private final int sourceId;

    public PacketFXSonic(Entity source) {
        this.sourceId = source.getId();
    }

    public PacketFXSonic(int sourceId) {
        this.sourceId = sourceId;
    }

    public static void encode(PacketFXSonic packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.sourceId);
    }

    public static PacketFXSonic decode(FriendlyByteBuf buffer) {
        int sourceId = buffer.readInt();
        return new PacketFXSonic(sourceId);
    }

    public static void handle(PacketFXSonic packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            int source = packet.sourceId;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleSonicFx(source));
        });
        
    }
}
