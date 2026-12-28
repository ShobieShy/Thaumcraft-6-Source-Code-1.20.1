package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * PacketFXSlash - Sends slash visual effect between two entities.
 * Used by ARCING infusion enchantment to show chain lightning.
 *
 * Server -> Client
 */
public class PacketFXSlash implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXSlash> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxslash"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXSlash> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXSlash::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private final int sourceId;
    private final int targetId;

    public PacketFXSlash(int sourceId, int targetId) {
        this.sourceId = sourceId;
        this.targetId = targetId;
    }

    public PacketFXSlash(Entity source, Entity target) {
        this.sourceId = source.getId();
        this.targetId = target.getId();
    }

    public static void encode(PacketFXSlash packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.sourceId);
        buffer.writeInt(packet.targetId);
    }

    public static PacketFXSlash decode(FriendlyByteBuf buffer) {
        return new PacketFXSlash(buffer.readInt(), buffer.readInt());
    }

    public static void handle(PacketFXSlash packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            int source = packet.sourceId;
            int target = packet.targetId;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleSlashFx(source, target));
        });
        
    }
}
