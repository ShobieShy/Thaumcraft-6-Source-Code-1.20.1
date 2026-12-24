package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.CasterManager;

import java.util.function.Supplier;

/**
 * Packet sent from client to server when the player wants to change their caster's focus.
 * Triggered by the focus change keybind (default: F).
 * 
 * Ported to 1.20.1
 */
public class PacketFocusChangeToServer {
    
    private final String focus;
    
    public PacketFocusChangeToServer(String focus) {
        this.focus = focus;
    }
    
    public static void encode(PacketFocusChangeToServer packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.focus);
    }
    
    public static PacketFocusChangeToServer decode(FriendlyByteBuf buf) {
        return new PacketFocusChangeToServer(buf.readUtf(32767));
    }
    
    public static void handle(PacketFocusChangeToServer packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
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
        ctx.get().setPacketHandled(true);
    }
}
