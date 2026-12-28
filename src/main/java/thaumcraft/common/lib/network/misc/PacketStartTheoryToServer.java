package thaumcraft.common.lib.network.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.common.tiles.crafting.TileResearchTable;

import java.util.HashSet;
import java.util.Set;

/**
 * Packet sent from client to start a new research theory at a research table.
 * Contains the position of the research table and the set of research aids being used.
 * 
 * Ported to 1.20.1
 */
public class PacketStartTheoryToServer implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketStartTheoryToServer> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetstarttheorytoserver"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketStartTheoryToServer> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketStartTheoryToServer::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    
    private final long pos;
    private final Set<String> aids;
    
    public PacketStartTheoryToServer(BlockPos pos, Set<String> aids) {
        this.pos = pos.asLong();
        this.aids = aids != null ? aids : new HashSet<>();
    }
    
    private PacketStartTheoryToServer(long pos, Set<String> aids) {
        this.pos = pos;
        this.aids = aids;
    }
    
    public static void encode(PacketStartTheoryToServer packet, FriendlyByteBuf buf) {
        buf.writeLong(packet.pos);
        buf.writeByte(packet.aids.size());
        for (String aid : packet.aids) {
            buf.writeUtf(aid);
        }
    }
    
    public static PacketStartTheoryToServer decode(net.minecraft.network.FriendlyByteBuf buf) {
        long pos = buf.readLong();
        int size = buf.readByte();
        Set<String> aids = new HashSet<>();
        for (int i = 0; i < size; i++) {
            aids.add(buf.readUtf(32767));
        }
        return new PacketStartTheoryToServer(pos, aids);
    }
    
    public static void handle(PacketStartTheoryToServer packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (net.minecraft.server.level.ServerPlayer) ctx.player();
            if (player == null) return;

            Level level = player.level();
            if (level == null) return;

            BlockPos blockPos = BlockPos.of(packet.pos);
            if (!level.isLoaded(blockPos)) return;
            
            BlockEntity be = level.getBlockEntity(blockPos);
            if (be instanceof TileResearchTable researchTable) {
                researchTable.startNewTheory(player, packet.aids);
            }
        });
        
    }
}
