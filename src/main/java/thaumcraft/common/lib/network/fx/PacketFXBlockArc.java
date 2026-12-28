package thaumcraft.common.lib.network.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * PacketFXBlockArc - Sends arc lightning visual effect from a block to a target.
 * Used for essentia transport, infusion, and various magical effects.
 *
 * Server -> Client
 */
public class PacketFXBlockArc implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXBlockArc> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxblockarc"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXBlockArc> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXBlockArc::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private final int x;
    private final int y;
    private final int z;
    private final float tx;
    private final float ty;
    private final float tz;
    private final float r;
    private final float g;
    private final float b;

    public PacketFXBlockArc(BlockPos pos, Entity target, float r, float g, float b) {
        this.x = pos.getX();
        this.y = pos.getY();
        this.z = pos.getZ();
        this.tx = (float) target.getX();
        this.ty = (float) (target.getBoundingBox().minY + target.getBbHeight() / 2.0f);
        this.tz = (float) target.getZ();
        this.r = r;
        this.g = g;
        this.b = b;
    }

    public PacketFXBlockArc(BlockPos pos, BlockPos target, float r, float g, float b) {
        this.x = pos.getX();
        this.y = pos.getY();
        this.z = pos.getZ();
        this.tx = target.getX() + 0.5f;
        this.ty = target.getY() + 0.5f;
        this.tz = target.getZ() + 0.5f;
        this.r = r;
        this.g = g;
        this.b = b;
    }

    public PacketFXBlockArc(int x, int y, int z, float tx, float ty, float tz, float r, float g, float b) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.tx = tx;
        this.ty = ty;
        this.tz = tz;
        this.r = r;
        this.g = g;
        this.b = b;
    }

    public static void encode(PacketFXBlockArc packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.x);
        buffer.writeInt(packet.y);
        buffer.writeInt(packet.z);
        buffer.writeFloat(packet.tx);
        buffer.writeFloat(packet.ty);
        buffer.writeFloat(packet.tz);
        buffer.writeFloat(packet.r);
        buffer.writeFloat(packet.g);
        buffer.writeFloat(packet.b);
    }

    public static PacketFXBlockArc decode(FriendlyByteBuf buffer) {
        return new PacketFXBlockArc(
                buffer.readInt(),
                buffer.readInt(),
                buffer.readInt(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readFloat()
        );
    }

    public static void handle(PacketFXBlockArc packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            int x = packet.x;
            int y = packet.y;
            int z = packet.z;
            float tx = packet.tx;
            float ty = packet.ty;
            float tz = packet.tz;
            float r = packet.r;
            float g = packet.g;
            float b = packet.b;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleBlockArcFx(x, y, z, tx, ty, tz, r, g, b));
        });
        
    }
}
