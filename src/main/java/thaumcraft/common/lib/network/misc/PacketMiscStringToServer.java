package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.menu.LogisticsMenu;


/**
 * Packet for sending misc string data from client to server.
 * Used for things like search text in the logistics GUI.
 * 
 * Message IDs:
 * - 0: Logistics search text
 * - 1-99: Reserved for future string operations
 * 
 * Ported from 1.12.2.
 */
public class PacketMiscStringToServer implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketMiscStringToServer> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetmiscstringtoserver"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketMiscStringToServer> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketMiscStringToServer::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    
    private final int messageId;
    private final String text;
    
    public PacketMiscStringToServer(int messageId, String text) {
        this.messageId = messageId;
        this.text = text != null ? text : "";
    }
    
    public static void encode(PacketMiscStringToServer packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.messageId);
        buf.writeUtf(packet.text, 256); // Max 256 characters
    }
    
    public static PacketMiscStringToServer decode(net.minecraft.network.FriendlyByteBuf buf) {
        int messageId = buf.readInt();
        String text = buf.readUtf(256);
        return new PacketMiscStringToServer(messageId, text);
    }
    
    public static void handle(PacketMiscStringToServer packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (net.minecraft.server.level.ServerPlayer) ctx.player();
            if (player == null) return;
            
            switch (packet.messageId) {
                case 0 -> {
                    // Logistics search text
                    if (player.containerMenu instanceof LogisticsMenu logisticsMenu) {
                        logisticsMenu.setSearchText(packet.text);
                    }
                }
                // Add more message IDs as needed
            }
        });
        
    }
}
