package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * PacketFXZap - Electric arc/bolt visual effect between two points.
 * Used for shock effects, wand zaps, and electrical damage.
 *
 * Server -> Client
 */
public class PacketFXZap implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXZap> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxzap"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXZap> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXZap::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private final Vec3 source;
    private final Vec3 target;
    private final int color;
    private final float width;

    public PacketFXZap(Vec3 source, Vec3 target, int color, float width) {
        this.source = source;
        this.target = target;
        this.color = color;
        this.width = width;
    }

    public PacketFXZap(double sx, double sy, double sz, double tx, double ty, double tz, int color, float width) {
        this(new Vec3(sx, sy, sz), new Vec3(tx, ty, tz), color, width);
    }

    public static void encode(PacketFXZap packet, FriendlyByteBuf buffer) {
        buffer.writeDouble(packet.source.x);
        buffer.writeDouble(packet.source.y);
        buffer.writeDouble(packet.source.z);
        buffer.writeDouble(packet.target.x);
        buffer.writeDouble(packet.target.y);
        buffer.writeDouble(packet.target.z);
        buffer.writeInt(packet.color);
        buffer.writeFloat(packet.width);
    }

    public static PacketFXZap decode(FriendlyByteBuf buffer) {
        return new PacketFXZap(
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readInt(),
                buffer.readFloat()
        );
    }

    public static void handle(PacketFXZap packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            double sx = packet.source.x;
            double sy = packet.source.y;
            double sz = packet.source.z;
            double tx = packet.target.x;
            double ty = packet.target.y;
            double tz = packet.target.z;
            int color = packet.color;
            float width = packet.width;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleZapFx(sx, sy, sz, tx, ty, tz, color, width));
        });
        
    }
}
