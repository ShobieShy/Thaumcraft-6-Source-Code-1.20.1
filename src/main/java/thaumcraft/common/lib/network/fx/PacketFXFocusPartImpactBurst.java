package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * Packet to spawn a burst of focus impact particles at a specific location.
 * Similar to PacketFXFocusPartImpact but with more spread/velocity for
 * dramatic explosion effects.
 * 
 * Used when a focus spell creates a large impact (e.g., explosion effects).
 * 
 * Ported to 1.20.1
 */
public class PacketFXFocusPartImpactBurst implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXFocusPartImpactBurst> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxfocuspartimpactburst"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXFocusPartImpactBurst> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXFocusPartImpactBurst::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    
    private final float x, y, z;
    private final String parts;
    
    public PacketFXFocusPartImpactBurst(double x, double y, double z, String[] parts) {
        this.x = (float) x;
        this.y = (float) y;
        this.z = (float) z;
        
        // Join parts with % separator
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append("%");
            sb.append(parts[i]);
        }
        this.parts = sb.toString();
    }
    
    private PacketFXFocusPartImpactBurst(float x, float y, float z, String parts) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.parts = parts;
    }
    
    public static void encode(PacketFXFocusPartImpactBurst packet, FriendlyByteBuf buf) {
        buf.writeFloat(packet.x);
        buf.writeFloat(packet.y);
        buf.writeFloat(packet.z);
        buf.writeUtf(packet.parts);
    }
    
    public static PacketFXFocusPartImpactBurst decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketFXFocusPartImpactBurst(
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readUtf(32767)
        );
    }
    
    public static void handle(PacketFXFocusPartImpactBurst packet, IPayloadContext ctx) {
        float x = packet.x, y = packet.y, z = packet.z;
        String parts = packet.parts;
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() ->
                thaumcraft.client.ClientHooks.handleFocusImpact(x, y, z, parts, true)));
        
    }
}
