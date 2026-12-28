package thaumcraft.common.lib.capabilities;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.IPlayerWarp;
import thaumcraft.common.golems.seals.SealHandler;

/**
 * Syncs Thaumcraft player attachments on login, respawn, and dimension change.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ThaumcraftCapabilities {

    public static IPlayerKnowledge getKnowledge(Player player) {
        return thaumcraft.api.capabilities.ThaumcraftCapabilities.getKnowledge(player);
    }

    public static IPlayerWarp getWarp(Player player) {
        return thaumcraft.api.capabilities.ThaumcraftCapabilities.getWarp(player);
    }

    public static boolean isResearchKnown(Player player, String research) {
        return thaumcraft.api.capabilities.ThaumcraftCapabilities.isResearchKnown(player, research);
    }

    public static boolean isResearchComplete(Player player, String research) {
        IPlayerKnowledge knowledge = getKnowledge(player);
        return knowledge != null && knowledge.isResearchComplete(research);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            IPlayerKnowledge oldKnowledge = getKnowledge(event.getOriginal());
            IPlayerKnowledge newKnowledge = getKnowledge(event.getEntity());
            if (oldKnowledge != null && newKnowledge != null) {
                newKnowledge.deserializeNBT(oldKnowledge.serializeNBT());
            }
            IPlayerWarp oldWarp = getWarp(event.getOriginal());
            IPlayerWarp newWarp = getWarp(event.getEntity());
            if (oldWarp != null && newWarp != null) {
                newWarp.deserializeNBT(oldWarp.serializeNBT());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            sync(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            sync(serverPlayer);
            SealHandler.syncAllSealsToPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            sync(serverPlayer);
            SealHandler.syncAllSealsToPlayer(serverPlayer);
        }
    }

    private static void sync(ServerPlayer serverPlayer) {
        IPlayerKnowledge knowledge = getKnowledge(serverPlayer);
        if (knowledge != null) {
            knowledge.sync(serverPlayer);
        }
        IPlayerWarp warp = getWarp(serverPlayer);
        if (warp != null) {
            warp.sync(serverPlayer);
        }
    }
}
