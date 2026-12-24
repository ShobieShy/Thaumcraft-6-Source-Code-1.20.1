package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;
import thaumcraft.common.world.aura.AuraChunk;

import java.util.function.Supplier;

/**
 * Syncs the local chunk aura from server to client for the Thaumometer and caster HUD.
 */
public class PacketAuraToClient {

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

    public static PacketAuraToClient decode(FriendlyByteBuf buf) {
        PacketAuraToClient msg = new PacketAuraToClient();
        msg.base = buf.readShort();
        msg.vis = buf.readFloat();
        msg.flux = buf.readFloat();
        return msg;
    }

    public static void handle(PacketAuraToClient msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        short base = msg.base;
        float vis = msg.vis;
        float flux = msg.flux;
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.updateAura(base, vis, flux)));
        ctx.setPacketHandled(true);
    }
}
