package thaumcraft.common.lib.network.playerdata;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;


/**
 * Packet sent from client to update the name of a focus being crafted
 * in the Focal Manipulator.
 * 
 * Ported to 1.20.1
 */
public class PacketFocusNameToServer implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketFocusNameToServer> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetfocusnametoserver"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketFocusNameToServer> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketFocusNameToServer::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    
    private final long pos;
    private final String name;
    
    public PacketFocusNameToServer(BlockPos pos, String name) {
        this.pos = pos.asLong();
        this.name = name;
    }
    
    private PacketFocusNameToServer(long pos, String name) {
        this.pos = pos;
        this.name = name;
    }
    
    public static void encode(PacketFocusNameToServer packet, FriendlyByteBuf buf) {
        buf.writeLong(packet.pos);
        buf.writeUtf(packet.name);
    }
    
    public static PacketFocusNameToServer decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new PacketFocusNameToServer(
            buf.readLong(),
            buf.readUtf(32767)
        );
    }
    
    public static void handle(PacketFocusNameToServer packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (net.minecraft.server.level.ServerPlayer) ctx.player();
            if (player == null) return;
            
            Level level = player.level();
            BlockPos blockPos = BlockPos.of(packet.pos);

            if (!level.isLoaded(blockPos)) return;
            if (player.distanceToSqr(blockPos.getX(), blockPos.getY(), blockPos.getZ()) > 64.0) return;

            BlockEntity be = level.getBlockEntity(blockPos);
            if (be instanceof TileFocalManipulator focalManipulator) {
                focalManipulator.focusName = packet.name;
                focalManipulator.setChanged();
            }
        });
        
    }
}
