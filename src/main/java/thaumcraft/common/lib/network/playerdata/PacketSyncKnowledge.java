package thaumcraft.common.lib.network.playerdata;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.lib.utils.DistHelper;


/**
 * Syncs player research and knowledge from server to client.
 */
public class PacketSyncKnowledge implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<PacketSyncKnowledge> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(thaumcraft.Thaumcraft.MODID, "packetsyncknowledge"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, PacketSyncKnowledge> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buf, msg) -> encode(msg, buf), PacketSyncKnowledge::decode);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }


    private CompoundTag data;

    public PacketSyncKnowledge() {
        this.data = new CompoundTag();
    }

    public PacketSyncKnowledge(Player player) {
        IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (knowledge != null) {
            this.data = knowledge.serializeNBT();
            for (String key : knowledge.getResearchList()) {
                knowledge.clearResearchFlag(key, IPlayerKnowledge.EnumResearchFlag.POPUP);
            }
        } else {
            this.data = new CompoundTag();
        }
    }

    public static void encode(PacketSyncKnowledge msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.data);
    }

    public static PacketSyncKnowledge decode(net.minecraft.network.FriendlyByteBuf buf) {
        PacketSyncKnowledge msg = new PacketSyncKnowledge();
        msg.data = buf.readNbt();
        return msg;
    }

    public static void handle(PacketSyncKnowledge msg, IPayloadContext ctx) {
        CompoundTag data = msg.data;
        ctx.enqueueWork(() -> DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.syncKnowledge(data)));
        
    }
}
