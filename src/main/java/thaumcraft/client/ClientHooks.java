package thaumcraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.client.gui.ResearchToast;
import thaumcraft.client.gui.screens.ResearchBrowserScreen;
import thaumcraft.client.lib.events.HudHandler;
import thaumcraft.client.research.ScanSourceFx;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.init.ModSounds;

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
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    ModSounds.PAGE.get(), SoundSource.PLAYERS, 1.0f, 1.0f, false);
        }
        mc.setScreen(new ResearchBrowserScreen());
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

    public static void handleKnowledgeGain(byte typeOrdinal, String category) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        IPlayerKnowledge.EnumKnowledgeType[] types = IPlayerKnowledge.EnumKnowledgeType.values();
        if (typeOrdinal < 0 || typeOrdinal >= types.length) {
            return;
        }

        IPlayerKnowledge.EnumKnowledgeType type = types[typeOrdinal];
        ResearchCategory cat = (category != null && !category.isEmpty())
                ? ResearchCategories.getResearchCategory(category)
                : null;

        // HUD knowledge popups live on the FX/HUD stream. Play the discovery sound here.
        if (ModSounds.LEARN.get() != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.LEARN.get(), 1.0f, 1.0f));
        }
        // type/category are retained for a later HUD tracker hook.
        if (type == IPlayerKnowledge.EnumKnowledgeType.THEORY && cat != null) {
            return;
        }
    }

    public static void updateAuraHud(short base, float vis, float flux) {
        HudHandler.updateAura(base, vis, flux);
        HudHandler.currentAura = new AuraChunk(null, base, vis, flux);
    }

    public static void handleScanSource(long loc, int size) {
        ScanSourceFx.startScan(BlockPos.of(loc), size);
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

    public static void scanHighlight(BlockPos pos) {
        if (pos != null) {
            FXDispatcher.INSTANCE.scanHighlight(pos);
        }
    }

    /**
     * Client-side rune burst when the Thaumometer is used.
     */
    public static void drawThaumometerScanFX(Player player) {
        if (player == null || player.level() == null) {
            return;
        }
        Level level = player.level();
        Entity target = getPointedEntity(level, player, 9.0);
        if (target != null) {
            for (int a = 0; a < 10; ++a) {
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

        BlockHitResult mop = rayTrace(player, 9.0, false);
        if (mop.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = mop.getBlockPos();
            for (int a = 0; a < 10; ++a) {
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

    /**
     * Highlight still-scannable entities and blocks while the Thaumometer is held.
     */
    public static void highlightThaumometerTargets(Player player) {
        if (player == null || player.level() == null) {
            return;
        }
        Level level = player.level();
        Entity target = getPointedEntity(level, player, 16.0);
        if (target != null && ScanningManager.isThingStillScannable(player, target)) {
            FXDispatcher.INSTANCE.scanHighlight(target);
        }

        BlockHitResult mop = wildRayTrace(player, 16.0);
        if (mop.getType() == HitResult.Type.BLOCK
                && ScanningManager.isThingStillScannable(player, mop.getBlockPos())) {
            FXDispatcher.INSTANCE.scanHighlight(mop.getBlockPos());
        }
    }

    private static Entity getPointedEntity(Level level, Player player, double range) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 targetPos = eyePos.add(lookVec.scale(range));
        AABB aabb = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(1.0);
        Entity closest = null;
        double closestDist = range;
        for (Entity entity : level.getEntities(player, aabb, e -> e != player && e.isPickable())) {
            AABB entityAABB = entity.getBoundingBox().inflate(entity.getPickRadius());
            var optional = entityAABB.clip(eyePos, targetPos);
            if (optional.isPresent()) {
                double dist = eyePos.distanceTo(optional.get());
                if (dist < closestDist) {
                    closest = entity;
                    closestDist = dist;
                }
            }
        }
        return closest;
    }

    private static BlockHitResult rayTrace(Player player, double range, boolean fluids) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 targetPos = eyePos.add(lookVec.scale(range));
        return player.level().clip(new ClipContext(eyePos, targetPos,
                ClipContext.Block.OUTLINE,
                fluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE,
                player));
    }

    private static BlockHitResult wildRayTrace(Player player, double range) {
        Level level = player.level();
        float pitch = player.getXRot() + level.random.nextInt(25) - level.random.nextInt(25);
        float yaw = player.getYRot() + level.random.nextInt(25) - level.random.nextInt(25);
        Vec3 eyePos = player.getEyePosition();
        float yawRad = -yaw * Mth.DEG_TO_RAD - (float) Math.PI;
        float pitchRad = -pitch * Mth.DEG_TO_RAD;
        float xz = -Mth.cos(pitchRad);
        Vec3 look = new Vec3(Mth.sin(yawRad) * xz, Mth.sin(pitchRad), Mth.cos(yawRad) * xz);
        Vec3 end = eyePos.add(look.scale(range));
        return level.clip(new ClipContext(eyePos, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
    }

    public static void updateAura(short base, float vis, float flux) {
        updateAuraHud(base, vis, flux);
    }

    public static void handleShieldFx(int sourceEntityId, int targetEntityId) {
        thaumcraft.client.fx.ClientFxHooks.handleShield(sourceEntityId, targetEntityId);
    }

    public static void handleWispZapFx(int sourceEntityId, int targetEntityId) {
        thaumcraft.client.fx.ClientFxHooks.handleWispZap(sourceEntityId, targetEntityId);
    }

    public static void handleZapFx(double sx, double sy, double sz, double tx, double ty, double tz, int color, float width) {
        thaumcraft.client.fx.ClientFxHooks.handleZap(sx, sy, sz, tx, ty, tz, color, width);
    }

    public static void handleSlashFx(int sourceId, int targetId) {
        thaumcraft.client.fx.ClientFxHooks.handleSlash(sourceId, targetId);
    }

    public static void handleSonicFx(int sourceId) {
        thaumcraft.client.fx.ClientFxHooks.handleSonic(sourceId);
    }

    public static void handleBlockArcFx(int x, int y, int z, float tx, float ty, float tz, float r, float g, float b) {
        thaumcraft.client.fx.ClientFxHooks.handleBlockArc(x, y, z, tx, ty, tz, r, g, b);
    }

    public static void handleBlockBamfFx(double x, double y, double z, int color, byte flags, byte face) {
        thaumcraft.client.fx.ClientFxHooks.handleBlockBamf(x, y, z, color, flags, face);
    }

    public static void handleBlockMistFx(long loc, int color) {
        thaumcraft.client.fx.ClientFxHooks.handleBlockMist(loc, color);
    }

    public static void handlePolluteFx(int x, int y, int z, byte amount) {
        thaumcraft.client.fx.ClientFxHooks.handlePollute(x, y, z, amount);
    }

    public static void handleBoreDigFx(int x, int y, int z, int boreId, int delay) {
        thaumcraft.client.fx.ClientFxHooks.handleBoreDig(x, y, z, boreId, delay);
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
}
