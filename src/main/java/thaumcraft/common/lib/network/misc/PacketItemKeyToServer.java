package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.items.tools.ItemElementalShovel;


/**
 * Packet sent from client to server when the player presses an item-specific key.
 * Used for:
 * - Key 0: Golem bell actions
 * - Key 1: Misc caster toggle (with modifier keys)
 * - Key 1: Elemental shovel orientation toggle
 * 
 * Modifier values:
 * - 0: No modifier
 * - 1: Ctrl key held
 * - 2: Shift key held
 * 
 * Ported to 1.20.1
 */
public class PacketItemKeyToServer implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketItemKeyToServer> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetitemkeytoserver"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketItemKeyToServer> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketItemKeyToServer::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    
    private final byte key;
    private final byte modifier;
    
    public PacketItemKeyToServer(int key) {
        this.key = (byte) key;
        this.modifier = 0;
    }
    
    public PacketItemKeyToServer(int key, int modifier) {
        this.key = (byte) key;
        this.modifier = (byte) modifier;
    }
    
    private PacketItemKeyToServer(byte key, byte modifier) {
        this.key = key;
        this.modifier = modifier;
    }
    
    public static void encode(PacketItemKeyToServer packet, FriendlyByteBuf buf) {
        buf.writeByte(packet.key);
        buf.writeByte(packet.modifier);
    }
    
    public static PacketItemKeyToServer decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketItemKeyToServer(buf.readByte(), buf.readByte());
    }
    
    public static void handle(PacketItemKeyToServer packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (net.minecraft.server.level.ServerPlayer) ctx.player();
            if (player == null) {
                return;
            }
            
            ItemStack mainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
            ItemStack offHand = player.getItemInHand(InteractionHand.OFF_HAND);
            
            boolean handled = false;
            
            if (!mainHand.isEmpty()) {
                // Key 1: Misc toggle for casters
                if (packet.key == 1 && mainHand.getItem() instanceof ICaster) {
                    CasterManager.toggleMisc(mainHand, player.level(), player, packet.modifier);
                    handled = true;
                }
                
                // Key 1: Elemental shovel orientation toggle
                if (!handled && packet.key == 1 && mainHand.getItem() instanceof ItemElementalShovel) {
                    byte orientation = ItemElementalShovel.getOrientation(mainHand);
                    ItemElementalShovel.setOrientation(mainHand, (byte) ((orientation + 1) % 3));
                    handled = true;
                }
                
                // Key 0: Golem bell. 1.12 sent this packet from KeyHandler, but the
                // original PacketItemKeyToServer handler did not act on key 0.
            }
            
            // Check offhand for casters if main hand didn't handle it
            if (!handled && !offHand.isEmpty()) {
                if (packet.key == 1 && offHand.getItem() instanceof ICaster) {
                    CasterManager.toggleMisc(offHand, player.level(), player, packet.modifier);
                }
            }
        });
        
    }
}
