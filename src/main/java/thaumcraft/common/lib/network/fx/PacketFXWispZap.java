package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * Packet to spawn a wisp zap lightning effect between two entities.
 * Used when wisps attack their targets.
 */
public class PacketFXWispZap {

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

    public static PacketFXWispZap decode(FriendlyByteBuf buf) {
        return new PacketFXWispZap(buf.readInt(), buf.readInt());
    }

    public static void handle(PacketFXWispZap packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            int source = packet.sourceEntityId;
            int target = packet.targetEntityId;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleWispZapFx(source, target));
        });
        ctx.get().setPacketHandled(true);
    }
}
