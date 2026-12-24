package thaumcraft.common.lib.network.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.menu.ThaumatoriumMenu;
import thaumcraft.common.tiles.crafting.TileThaumatorium;
import thaumcraft.common.tiles.crafting.TileThaumatoriumTop;

import java.util.function.Supplier;

/**
 * Client-to-server packet that toggles a crucible recipe in the Thaumatorium queue.
 * Recipe identity is a stable hash of the recipe ResourceLocation.
 */
public class PacketSelectThaumotoriumRecipeToServer {

    private final long pos;
    private final int recipeHash;

    public PacketSelectThaumotoriumRecipeToServer(Player player, BlockPos pos, int recipeHash) {
        this.pos = pos.asLong();
        this.recipeHash = recipeHash;
    }

    private PacketSelectThaumotoriumRecipeToServer(long pos, int recipeHash) {
        this.pos = pos;
        this.recipeHash = recipeHash;
    }

    public static void encode(PacketSelectThaumotoriumRecipeToServer packet, FriendlyByteBuf buf) {
        buf.writeLong(packet.pos);
        buf.writeInt(packet.recipeHash);
    }

    public static PacketSelectThaumotoriumRecipeToServer decode(FriendlyByteBuf buf) {
        return new PacketSelectThaumotoriumRecipeToServer(
            buf.readLong(),
            buf.readInt()
        );
    }

    public static void handle(PacketSelectThaumotoriumRecipeToServer packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }

            Level level = player.level();
            BlockPos blockPos = BlockPos.of(packet.pos);
            if (!level.isLoaded(blockPos)) {
                return;
            }
            if (player.distanceToSqr(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) > 64.0) {
                return;
            }
            if (!(player.containerMenu instanceof ThaumatoriumMenu menu)
                    || menu.getBlockEntity() == null
                    || !menu.getBlockEntity().getBlockPos().equals(blockPos)) {
                return;
            }

            TileThaumatorium thaumatorium = resolveThaumatorium(level, blockPos);
            if (thaumatorium == null || !thaumatorium.stillValid(player)) {
                return;
            }
            thaumatorium.toggleRecipe(player, packet.recipeHash);
        });
        ctx.get().setPacketHandled(true);
    }

    private static TileThaumatorium resolveThaumatorium(Level level, BlockPos blockPos) {
        BlockEntity be = level.getBlockEntity(blockPos);
        if (be instanceof TileThaumatorium thaumatorium) {
            return thaumatorium;
        }
        if (be instanceof TileThaumatoriumTop top) {
            return top.getThaumatorium();
        }
        return null;
    }
}
