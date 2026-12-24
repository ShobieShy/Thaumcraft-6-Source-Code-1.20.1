package thaumcraft.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.client.fx.other.FXShieldRunes;
import thaumcraft.client.fx.other.FXSonic;
import thaumcraft.common.entities.monster.EntityWisp;

import java.awt.Color;

/**
 * Client-only FX packet handlers. Common packet classes must call these through
 * {@code DistHelper.runWhenClient} so dedicated servers never load this class.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientFxHooks {

    private ClientFxHooks() {
    }

    public static void handleShield(int sourceEntityId, int targetEntityId) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }

        Entity source = level.getEntity(sourceEntityId);
        if (source == null) {
            return;
        }

        if (targetEntityId >= 0) {
            Entity target = level.getEntity(targetEntityId);
            float yaw;
            float pitch;
            if (target != null) {
                double dx = source.getX() - target.getX();
                AABB sourceBB = source.getBoundingBox();
                AABB targetBB = target.getBoundingBox();
                double dy = (sourceBB.minY + sourceBB.maxY) / 2.0 - (targetBB.minY + targetBB.maxY) / 2.0;
                double dz = source.getZ() - target.getZ();
                double horizontal = Math.sqrt(dx * dx + dz * dz);
                yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
                pitch = (float) (-(Math.atan2(dy, horizontal) * 180.0 / Math.PI));
            } else {
                pitch = 90.0f;
                yaw = 0.0f;
            }
            spawnShield(level, source, yaw, pitch);
        } else if (targetEntityId == -1) {
            spawnShield(level, source, 0.0f, 90.0f);
            spawnShield(level, source, 0.0f, 270.0f);
        } else if (targetEntityId == -2) {
            spawnShield(level, source, 0.0f, 270.0f);
        } else if (targetEntityId == -3) {
            spawnShield(level, source, 0.0f, 90.0f);
        }
    }

    private static void spawnShield(ClientLevel level, Entity source, float yaw, float pitch) {
        FXShieldRunes fx = new FXShieldRunes(level, source.getX(), source.getY(), source.getZ(), source, 8, yaw, pitch);
        Minecraft.getInstance().particleEngine.add(fx);
    }

    public static void handleWispZap(int sourceEntityId, int targetEntityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity source = getEntityById(sourceEntityId, mc);
        Entity target = getEntityById(targetEntityId, mc);
        if (source == null || target == null) {
            return;
        }

        float r = 1.0f;
        float g = 1.0f;
        float b = 1.0f;
        if (source instanceof EntityWisp wisp) {
            Aspect aspect = wisp.getAspect();
            if (aspect != null) {
                Color c = new Color(aspect.getColor());
                r = c.getRed() / 255.0f;
                g = c.getGreen() / 255.0f;
                b = c.getBlue() / 255.0f;
            }
        }

        FXDispatcher.INSTANCE.arcBolt(
                source.getX(), source.getY(), source.getZ(),
                target.getX(), target.getY(), target.getZ(),
                r, g, b, 0.6f);
    }

    public static void handleZap(double sx, double sy, double sz, double tx, double ty, double tz, int color, float width) {
        float r = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;
        FXDispatcher.INSTANCE.arcBolt(sx, sy, sz, tx, ty, tz, r, g, b, width);
    }

    public static void handleSlash(int sourceId, int targetId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity source = mc.level.getEntity(sourceId);
        Entity target = mc.level.getEntity(targetId);
        if (source != null && target != null) {
            double sourceY = source.getBoundingBox().minY + source.getBbHeight() / 2.0f;
            double targetY = target.getBoundingBox().minY + target.getBbHeight() / 2.0f;
            FXDispatcher.INSTANCE.drawSlash(
                    source.getX(), sourceY, source.getZ(),
                    target.getX(), targetY, target.getZ(),
                    8);
        }
    }

    public static void handleSonic(int sourceId) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        Entity source = level.getEntity(sourceId);
        if (source != null) {
            FXSonic fx = new FXSonic(level, source.getX(), source.getY(), source.getZ(), source, 10);
            mc.particleEngine.add(fx);
        }
    }

    public static void handleBlockArc(int x, int y, int z, float tx, float ty, float tz, float r, float g, float b) {
        FXDispatcher.INSTANCE.arcLightning(tx, ty, tz, x + 0.5, y + 0.5, z + 0.5, r, g, b, 0.5f);
    }

    public static void handleBlockBamf(double x, double y, double z, int color, byte flags, byte face) {
        Direction side = null;
        if (face >= 0 && face < Direction.values().length) {
            side = Direction.values()[face];
        }
        boolean sound = (flags & 1) != 0;
        boolean flair = (flags & 2) != 0;
        if (color != -9999) {
            FXDispatcher.INSTANCE.drawBamf(x, y, z, color, sound, flair, side);
        } else {
            FXDispatcher.INSTANCE.drawBamf(x, y, z, sound, flair, side);
        }
    }

    public static void handleBlockMist(long loc, int color) {
        FXDispatcher.INSTANCE.drawBlockMistParticles(BlockPos.of(loc), color);
    }

    public static void handlePollute(int x, int y, int z, byte amount) {
        BlockPos pos = new BlockPos(x, y, z);
        int particleCount = Math.min(40, Math.abs(amount));
        for (int a = 0; a < particleCount; a++) {
            FXDispatcher.INSTANCE.drawPollutionParticles(pos);
        }
    }

    public static void handleBoreDig(int x, int y, int z, int boreId, int delay) {
        try {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level == null) {
                return;
            }
            BlockPos pos = new BlockPos(x, y, z);
            Entity bore = level.getEntity(boreId);
            if (bore == null) {
                return;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.AIR)) {
                return;
            }
            int safeDelay = Math.max(1, delay);
            FXDispatcher.INSTANCE.boreDigFx(pos.getX(), pos.getY(), pos.getZ(), bore, state, 0, safeDelay);
        } catch (Exception ignored) {
            // Client FX should never crash packet handling.
        }
    }

    public static void slimyBubble(float x, float y, float z, float scale, float r, float g, float b) {
        FXDispatcher.INSTANCE.slimyBubbleFX(x, y, z, scale, r, g, b);
    }

    public static void sparkle(float x, float y, float z, float r, float g, float b) {
        FXDispatcher.INSTANCE.sparkle(x, y, z, r, g, b);
    }

    public static void wispyMotes(BlockPos pos, int age, float grav) {
        FXDispatcher.INSTANCE.drawWispyMotesOnBlock(pos, age, grav);
    }

    public static void blockRunes(double x, double y, double z, float r, float g, float b, int dur, float grav) {
        FXDispatcher.INSTANCE.blockRunes(x, y, z, r, g, b, dur, grav);
    }

    public static void levitatorParticles(double x, double y, double z, double x2, double y2, double z2) {
        FXDispatcher.INSTANCE.drawLevitatorParticles(x, y, z, x2, y2, z2);
    }

    public static void ventParticles(double x, double y, double z, double x2, double y2, double z2, int color, float scale) {
        FXDispatcher.INSTANCE.drawVentParticles2(x, y, z, x2, y2, z2, color, scale);
    }

    public static void visSparkle(int x, int y, int z, int x2, int y2, int z2, int color) {
        FXDispatcher.INSTANCE.visSparkle(x, y, z, x2, y2, z2, color);
    }

    public static void voidStreak(double x, double y, double z, double x2, double y2, double z2, int seed, float scale) {
        FXDispatcher.INSTANCE.voidStreak(x, y, z, x2, y2, z2, seed, scale);
    }

    public static void essentiaTrail(BlockPos source, BlockPos target, int color, int ext) {
        FXDispatcher.INSTANCE.essentiaTrailFx(source, target, 1, color, 0.1f, ext);
    }

    private static Entity getEntityById(int entityId, Minecraft mc) {
        if (mc.player != null && entityId == mc.player.getId()) {
            return mc.player;
        }
        return mc.level != null ? mc.level.getEntity(entityId) : null;
    }
}
