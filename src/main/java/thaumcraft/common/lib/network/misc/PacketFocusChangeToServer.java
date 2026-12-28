package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.CasterManager;


/**
 * Packet sent from client to server when the player wants to change their caster's focus.
 * Triggered by the focus change keybind (default: F).
 * 
 * Ported to 1.20.1
 */
public class PacketFocusChangeToServer implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFocusChangeToServer> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfocuschangetoserver"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFocusChangeToServer> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFocusChangeToServer::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    
    private final String focus;
    
    public PacketFocusChangeToServer(String focus) {
        this.focus = focus;
    }
    
    public static void encode(PacketFocusChangeToServer packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.focus);
    }
    
    public static PacketFocusChangeToServer decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketFocusChangeToServer(buf.readUtf(32767));
    }
    
    public static void handle(PacketFocusChangeToServer packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (net.minecraft.server.level.ServerPlayer) ctx.player();
            if (player == null) {
                return;
            }
            
            // Check main hand first
            ItemStack mainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
            if (!mainHand.isEmpty() && mainHand.getItem() instanceof ICaster) {
                CasterManager.changeFocus(mainHand, player.level(), player, packet.focus);
                return;
            }
            
            // Then check off hand
            ItemStack offHand = player.getItemInHand(InteractionHand.OFF_HAND);
            if (!offHand.isEmpty() && offHand.getItem() instanceof ICaster) {
                CasterManager.changeFocus(offHand, player.level(), player, packet.focus);
            }
        });
        
    }
}
