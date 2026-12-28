package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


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
public class PacketFXShield implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXShield> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxshield"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXShield> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXShield::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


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

    public static PacketFXShield decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketFXShield(buf.readInt(), buf.readInt());
    }

    public static void handle(PacketFXShield packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            int source = packet.sourceEntityId;
            int target = packet.targetEntityId;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleShieldFx(source, target));
        });
        
    }
}
