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
import thaumcraft.client.lib.events.HudHandler;
import thaumcraft.common.world.aura.AuraChunk;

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

    public static void scanHighlight(net.minecraft.core.BlockPos pos) {
        if (pos != null) {
            FXDispatcher.INSTANCE.scanHighlight(pos);
        }
    }

    public static void scanHighlight(AABB box) {
        if (box != null) {
            FXDispatcher.INSTANCE.scanHighlight(box);
        }
    }

    public static void thaumometerScanFx(Player player) {
        Level level = player.level();
        Entity target = getPointedEntity(player, 9.0);
        if (target != null) {
            for (int i = 0; i < 10; i++) {
                FXDispatcher.INSTANCE.blockRunes(
                        target.getX() - 0.5,
                        target.getY() + target.getEyeHeight() / 2.0f,
                        target.getZ() - 0.5,
                        0.3f + level.random.nextFloat() * 0.7f,
                        0.0f,
                        0.3f + level.random.nextFloat() * 0.7f,
                        (int) (target.getBbHeight() * 15.0f),
                        0.03f);
            }
            return;
        }

        var hit = player.pick(9.0, 0.0f, true);
        if (hit instanceof net.minecraft.world.phys.BlockHitResult blockHit
                && blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            var pos = blockHit.getBlockPos();
            for (int i = 0; i < 10; i++) {
                FXDispatcher.INSTANCE.blockRunes(
                        pos.getX(),
                        pos.getY() + 0.25,
                        pos.getZ(),
                        0.3f + level.random.nextFloat() * 0.7f,
                        0.0f,
                        0.3f + level.random.nextFloat() * 0.7f,
                        15,
                        0.03f);
            }
        }
    }

    public static void highlightScannables(Player player) {
        Entity target = getPointedEntity(player, 16.0);
        if (target != null && thaumcraft.api.research.ScanningManager.isThingStillScannable(player, target)) {
            FXDispatcher.INSTANCE.scanHighlight(target);
        }
        var hit = player.pick(16.0, 0.0f, true);
        if (hit instanceof net.minecraft.world.phys.BlockHitResult blockHit
                && blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && thaumcraft.api.research.ScanningManager.isThingStillScannable(player, blockHit.getBlockPos())) {
            FXDispatcher.INSTANCE.scanHighlight(blockHit.getBlockPos());
        }
    }

    private static Entity getPointedEntity(Player player, double range) {
        var eye = player.getEyePosition();
        var look = player.getLookAngle();
        var end = eye.add(look.scale(range));
        var box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        Entity closest = null;
        double closestDist = range;
        for (Entity entity : player.level().getEntities(player, box, e -> e != player && e.isPickable())) {
            var clip = entity.getBoundingBox().inflate(entity.getPickRadius()).clip(eye, end);
            if (clip.isPresent()) {
                double dist = eye.distanceTo(clip.get());
                if (dist < closestDist) {
                    closest = entity;
                    closestDist = dist;
                }
            }
        }
        return closest;
    }

    public static void updateAura(short base, float vis, float flux) {
        HudHandler.updateAura(base, vis, flux);
        PacketAuraClientCache.store(base, vis, flux);
    }

    public static void handleFocusTrail(float x, float y, float z, float mx, float my, float mz, String parts) {
        Level level = Minecraft.getInstance().level;
        if (level == null || parts == null || parts.isEmpty()) {
            return;
        }
        String[] partKeys = parts.split("%");
        int amount = Math.max(1, 10 / partKeys.length);
        for (String key : partKeys) {
            var element = thaumcraft.api.casters.FocusEngine.getElement(key);
            if (element instanceof thaumcraft.api.casters.FocusEffect effect) {
                for (int i = 0; i < amount; i++) {
                    effect.renderParticleFX(level, x, y, z,
                            mx + level.random.nextGaussian() / 20.0,
                            my + level.random.nextGaussian() / 20.0,
                            mz + level.random.nextGaussian() / 20.0);
                }
            }
        }
    }

    public static void handleFocusImpact(float x, float y, float z, String parts, boolean burst) {
        Level level = Minecraft.getInstance().level;
        if (level == null || parts == null || parts.isEmpty()) {
            return;
        }
        String[] partKeys = parts.split("%");
        int amount = Math.max(1, (burst ? 20 : 15) / partKeys.length);
        double spread = burst ? 0.4 : 0.15;
        for (String key : partKeys) {
            var element = thaumcraft.api.casters.FocusEngine.getElement(key);
            if (element instanceof thaumcraft.api.casters.FocusEffect effect) {
                for (int i = 0; i < amount; i++) {
                    effect.renderParticleFX(level, x, y, z,
                            level.random.nextGaussian() * spread,
                            level.random.nextGaussian() * spread,
                            level.random.nextGaussian() * spread);
                }
            }
        }
    }

    /**
     * Holds the last synced aura for packet-side readers that should not import HUD classes.
     */
    public static final class PacketAuraClientCache {
        private static AuraChunk currentAura;

        private PacketAuraClientCache() {
        }

        static void store(short base, float vis, float flux) {
            currentAura = new AuraChunk(null, base, vis, flux);
        }

        public static AuraChunk get() {
            return currentAura;
        }
    }
}
