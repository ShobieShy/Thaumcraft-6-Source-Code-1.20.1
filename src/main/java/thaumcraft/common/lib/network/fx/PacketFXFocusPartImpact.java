package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * Packet to spawn focus impact particles at a specific location.
 * Used when a focus spell hits a block or entity.
 * 
 * Creates a burst of particles at the impact point, spreading outward.
 * 
 * Ported to 1.20.1
 */
public class PacketFXFocusPartImpact {
    
    private final float x, y, z;
    private final String parts;
    
    public PacketFXFocusPartImpact(double x, double y, double z, String[] parts) {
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
    
    private PacketFXFocusPartImpact(float x, float y, float z, String parts) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.parts = parts;
    }
    
    public static void encode(PacketFXFocusPartImpact packet, FriendlyByteBuf buf) {
        buf.writeFloat(packet.x);
        buf.writeFloat(packet.y);
        buf.writeFloat(packet.z);
        buf.writeUtf(packet.parts);
    }
    
    public static PacketFXFocusPartImpact decode(FriendlyByteBuf buf) {
        return new PacketFXFocusPartImpact(
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readUtf(32767)
        );
    }
    
    public static void handle(PacketFXFocusPartImpact packet, Supplier<NetworkEvent.Context> ctx) {
        float x = packet.x, y = packet.y, z = packet.z;
        String parts = packet.parts;
        ctx.get().enqueueWork(() -> DistHelper.runWhenClient(() ->
                thaumcraft.client.ClientHooks.handleFocusImpact(x, y, z, parts, false)));
        ctx.get().setPacketHandled(true);
    }
}
