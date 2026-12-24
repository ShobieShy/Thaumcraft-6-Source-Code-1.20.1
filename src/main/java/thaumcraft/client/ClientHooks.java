package thaumcraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.client.gui.ResearchToast;
import thaumcraft.client.gui.screens.ResearchBrowserScreen;

/**
 * Client-only entry points used by common items, packets, and entities.
 * Keep every Minecraft/client import in this class or other client packages.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientHooks {

    private ClientHooks() {
    }

    public static Minecraft minecraft() {
        return Minecraft.getInstance();
    }

    public static Level level() {
        return Minecraft.getInstance().level;
    }

    public static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    public static void openThaumonomicon() {
        Minecraft.getInstance().setScreen(new ResearchBrowserScreen());
    }

    public static void syncKnowledge(CompoundTag data) {
        Player player = Minecraft.getInstance().player;
        if (player == null || data == null) {
            return;
        }

        IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (knowledge == null) {
            return;
        }

        knowledge.deserializeNBT(data);
        for (String key : knowledge.getResearchList()) {
            if (knowledge.hasResearchFlag(key, IPlayerKnowledge.EnumResearchFlag.POPUP)) {
                ResearchEntry entry = ResearchCategories.getResearch(key);
                if (entry != null) {
                    Minecraft.getInstance().getToasts().addToast(new ResearchToast(entry));
                }
                knowledge.clearResearchFlag(key, IPlayerKnowledge.EnumResearchFlag.POPUP);
            }
        }
    }

    public static void scanHighlight(Entity entity) {
        if (entity != null) {
            FXDispatcher.INSTANCE.scanHighlight(entity);
        }
    }

    public static void scanHighlight(AABB box) {
        if (box != null) {
            FXDispatcher.INSTANCE.scanHighlight(box);
        }
    }
}
