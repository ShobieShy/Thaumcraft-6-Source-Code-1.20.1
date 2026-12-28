package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * Packet to spawn focus effect particles along a trajectory.
 * Used when a focus spell is traveling through the air.
 * 
 * Multiple effect parts can be combined (e.g., fire + air creates
 * a fiery wind effect).
 * 
 * Ported to 1.20.1
 */
public class PacketFXFocusEffect implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFXFocusEffect> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfxfocuseffect"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFXFocusEffect> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFXFocusEffect::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    
    private final float x, y, z;
    private final float motionX, motionY, motionZ;
    private final String parts;
    
    public PacketFXFocusEffect(float x, float y, float z, float motionX, float motionY, float motionZ, String[] parts) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        
        // Join parts with % separator
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append("%");
            sb.append(parts[i]);
        }
        this.parts = sb.toString();
    }
    
    private PacketFXFocusEffect(float x, float y, float z, float motionX, float motionY, float motionZ, String parts) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        this.parts = parts;
    }
    
    public static void encode(PacketFXFocusEffect packet, FriendlyByteBuf buf) {
        buf.writeFloat(packet.x);
        buf.writeFloat(packet.y);
        buf.writeFloat(packet.z);
        buf.writeFloat(packet.motionX);
        buf.writeFloat(packet.motionY);
        buf.writeFloat(packet.motionZ);
        buf.writeUtf(packet.parts);
    }
    
    public static PacketFXFocusEffect decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketFXFocusEffect(
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readUtf(32767)
        );
    }
    
    public static void handle(PacketFXFocusEffect packet, IPayloadContext ctx) {
        float x = packet.x, y = packet.y, z = packet.z;
        float mx = packet.motionX, my = packet.motionY, mz = packet.motionZ;
        String parts = packet.parts;
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() ->
                thaumcraft.client.ClientHooks.handleFocusTrail(x, y, z, mx, my, mz, parts)));
        
    }
}
