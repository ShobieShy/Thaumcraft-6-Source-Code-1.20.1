package thaumcraft.common.lib.network.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * PacketFXBoreDig - Visual effect for arcane bore digging blocks.
 * Creates particle streams from the bore to the block being mined.
 *
 * Server -> Client
 */
public class PacketFXBoreDig {

    private final int x;
    private final int y;
    private final int z;
    private final int boreId;
    private final int delay;

    public PacketFXBoreDig(BlockPos pos, Entity bore, int delay) {
        this.x = pos.getX();
        this.y = pos.getY();
        this.z = pos.getZ();
        this.boreId = bore.getId();
        this.delay = delay;
    }

    private PacketFXBoreDig(int x, int y, int z, int boreId, int delay) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.boreId = boreId;
        this.delay = delay;
    }

    public static void encode(PacketFXBoreDig packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.x);
        buffer.writeInt(packet.y);
        buffer.writeInt(packet.z);
        buffer.writeInt(packet.boreId);
        buffer.writeInt(packet.delay);
    }

    public static PacketFXBoreDig decode(FriendlyByteBuf buffer) {
        int x = buffer.readInt();
        int y = buffer.readInt();
        int z = buffer.readInt();
        int boreId = buffer.readInt();
        int delay = buffer.readInt();
        return new PacketFXBoreDig(x, y, z, boreId, delay);
    }

    public static void handle(PacketFXBoreDig packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            int x = packet.x;
            int y = packet.y;
            int z = packet.z;
            int boreId = packet.boreId;
            int delay = packet.delay;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handleBoreDigFx(x, y, z, boreId, delay));
        });
        ctx.get().setPacketHandled(true);
    }
}
