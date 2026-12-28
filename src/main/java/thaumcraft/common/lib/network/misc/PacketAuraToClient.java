package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.lib.utils.DistHelper;
import thaumcraft.common.world.aura.AuraChunk;


/**
 * Syncs the local chunk aura from server to client for the Thaumometer and caster HUD.
 */
public class PacketAuraToClient implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketAuraToClient> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetauratoclient"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketAuraToClient> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketAuraToClient::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private short base;
    private float vis;
    private float flux;

    public PacketAuraToClient() {
    }

    public PacketAuraToClient(AuraChunk auraChunk) {
        this.base = auraChunk.getBase();
        this.vis = auraChunk.getVis();
        this.flux = auraChunk.getFlux();
    }

    public PacketAuraToClient(short base, float vis, float flux) {
        this.base = base;
        this.vis = vis;
        this.flux = flux;
    }

    public static void encode(PacketAuraToClient msg, FriendlyByteBuf buf) {
        buf.writeShort(msg.base);
        buf.writeFloat(msg.vis);
        buf.writeFloat(msg.flux);
    }

    public static PacketAuraToClient decode(net.minecraft.network.FriendlyByteBuf buf) {
        PacketAuraToClient msg = new PacketAuraToClient();
        msg.base = buf.readShort();
        msg.vis = buf.readFloat();
        msg.flux = buf.readFloat();
        return msg;
    }

    public static void handle(PacketAuraToClient msg, IPayloadContext ctx) {
        short base = msg.base;
        float vis = msg.vis;
        float flux = msg.flux;
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.updateAura(base, vis, flux)));
        
    }
}
