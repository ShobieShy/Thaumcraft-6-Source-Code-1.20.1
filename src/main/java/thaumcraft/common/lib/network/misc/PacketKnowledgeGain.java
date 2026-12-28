package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * Packet sent to client when player gains knowledge (observation, theory, etc).
 * Triggers the knowledge gain visual effect and sound on the client.
 *
 * Ported to 1.20.1
 */
public class PacketKnowledgeGain implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketKnowledgeGain> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetknowledgegain"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketKnowledgeGain> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketKnowledgeGain::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private final byte type;
    private final String category;

    public PacketKnowledgeGain(IPlayerKnowledge.EnumKnowledgeType type, String category) {
        this.type = (byte) type.ordinal();
        this.category = (category == null) ? "" : category;
    }

    private PacketKnowledgeGain(byte type, String category) {
        this.type = type;
        this.category = category;
    }

    public static void encode(PacketKnowledgeGain packet, FriendlyByteBuf buf) {
        buf.writeByte(packet.type);
        buf.writeUtf(packet.category);
    }

    public static PacketKnowledgeGain decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketKnowledgeGain(
            buf.readByte(),
            buf.readUtf(32767)
        );
    }

    public static void handle(PacketKnowledgeGain packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleKnowledgeGain(packet.type, packet.category)));
        
    }
}
