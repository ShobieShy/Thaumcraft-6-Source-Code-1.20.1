package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * PacketFXSonic - Sonic boom visual effect.
 * Used by the sonic focus and other sonic-based effects.
 *
 * Server -> Client
 */
public class PacketFXSonic {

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

    public static void handle(PacketFXSonic packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            int source = packet.sourceId;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleSonicFx(source));
        });
        ctx.get().setPacketHandled(true);
    }
}
