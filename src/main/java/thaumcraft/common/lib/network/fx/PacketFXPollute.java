package thaumcraft.common.lib.network.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import thaumcraft.common.lib.utils.DistHelper;

import java.util.function.Supplier;

/**
 * PacketFXPollute - Visual effect for aura pollution.
 * Shows purple smoke/particles when flux is added to the aura.
 *
 * Server -> Client
 */
public class PacketFXPollute {

    private final int x;
    private final int y;
    private final int z;
    private final byte amount;

    public PacketFXPollute(BlockPos pos, float amt) {
        this.x = pos.getX();
        this.y = pos.getY();
        this.z = pos.getZ();
        if (amt < 1.0f && amt > 0.0f) {
            amt = 1.0f;
        }
        this.amount = (byte) Math.min(amt, 127);
    }

    private PacketFXPollute(int x, int y, int z, byte amount) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.amount = amount;
    }

    public static void encode(PacketFXPollute packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.x);
        buffer.writeInt(packet.y);
        buffer.writeInt(packet.z);
        buffer.writeByte(packet.amount);
    }

    public static PacketFXPollute decode(FriendlyByteBuf buffer) {
        int x = buffer.readInt();
        int y = buffer.readInt();
        int z = buffer.readInt();
        byte amount = buffer.readByte();
        return new PacketFXPollute(x, y, z, amount);
    }

    public static void handle(PacketFXPollute packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            int x = packet.x;
            int y = packet.y;
            int z = packet.z;
            byte amount = packet.amount;
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.handlePolluteFx(x, y, z, amount));
        });
        ctx.get().setPacketHandled(true);
    }
}
