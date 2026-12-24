package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * Packet sent to client when player gains knowledge (observation, theory, etc).
 * Triggers the knowledge gain visual effect and sound on the client.
 *
 * Ported to 1.20.1
 */
public class PacketKnowledgeGain {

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

    public static PacketKnowledgeGain decode(FriendlyByteBuf buf) {
        return new PacketKnowledgeGain(
            buf.readByte(),
            buf.readUtf(32767)
        );
    }

    public static void handle(PacketKnowledgeGain packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleKnowledgeGain(packet.type, packet.category)));
        ctx.setPacketHandled(true);
    }
}
