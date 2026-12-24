package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * Packet to spawn shield rune visual effects on an entity.
 * Used when runic shielding blocks damage.
 *
 * Target values:
 * - >= 0: Entity ID of attacker (shield faces attacker)
 * - -1: Shield above and below (fall damage, etc.)
 * - -2: Shield below only
 * - -3: Shield above only
 */
public class PacketFXShield {

    private final int sourceEntityId;
    private final int targetEntityId;

    public PacketFXShield(int sourceEntityId, int targetEntityId) {
        this.sourceEntityId = sourceEntityId;
        this.targetEntityId = targetEntityId;
    }

    public static void encode(PacketFXShield packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.sourceEntityId);
        buf.writeInt(packet.targetEntityId);
    }

    public static PacketFXShield decode(FriendlyByteBuf buf) {
        return new PacketFXShield(buf.readInt(), buf.readInt());
    }

    public static void handle(PacketFXShield packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            int source = packet.sourceEntityId;
            int target = packet.targetEntityId;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleShieldFx(source, target));
        });
        ctx.get().setPacketHandled(true);
    }
}
