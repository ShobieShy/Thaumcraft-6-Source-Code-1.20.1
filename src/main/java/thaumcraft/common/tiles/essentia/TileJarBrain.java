package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

import java.util.List;

/**
 * Brain in a Jar. Attracts experience orbs, stores up to 2000 XP, and releases XP when clicked.
 */
public class TileJarBrain extends TileThaumcraft {

    public static final int MAX_XP = 2000;

    public int xp = 0;
    public int xpMax = MAX_XP;
    public int eatDelay = 0;

    public float brainRotation = 0;
    public float brainRotationPrev = 0;
    public float brainY = 0;
    public float brainYPrev = 0;

    private float lookYaw = 0;
    private float twitch;
    private long lastSigh = System.currentTimeMillis() + 1500L;

    public TileJarBrain(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public TileJarBrain(BlockPos pos, BlockState state) {
        this(ModBlockEntities.JAR_BRAIN.get(), pos, state);
    }

    @Override
    protected void writeSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeSyncNBT(tag, registries);
        tag.putInt("XP", xp);
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.readSyncNBT(tag, registries);
        xp = tag.getInt("XP");
        if (xp > xpMax) {
            xp = xpMax;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileJarBrain tile) {
        if (tile.xp > tile.xpMax) {
            tile.xp = tile.xpMax;
        }

        ExperienceOrb orb = tile.getClosestXPOrb();
        if (orb != null && tile.eatDelay == 0 && tile.xp < tile.xpMax) {
            tile.attractOrb(orb);
        }

        if (tile.eatDelay > 0) {
            tile.eatDelay--;
        } else if (tile.xp < tile.xpMax) {
            tile.eatNearbyOrbs();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileJarBrain tile) {
        tile.brainRotationPrev = tile.brainRotation;
        tile.brainYPrev = tile.brainY;

        ExperienceOrb orb = tile.getClosestXPOrb();
        Player player = null;
        if (orb == null) {
            player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6.0, false);
            if (player != null && tile.lastSigh < System.currentTimeMillis()) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        ModSounds.BRAIN.get(), SoundSource.AMBIENT,
                        0.15f, 0.8f + level.random.nextFloat() * 0.4f, false);
                tile.lastSigh = System.currentTimeMillis() + 5000L + level.random.nextInt(25000);
            }
        }

        if (orb != null) {
            double dx = orb.getX() - (pos.getX() + 0.5);
            double dz = orb.getZ() - (pos.getZ() + 0.5);
            tile.lookYaw = (float) Math.atan2(dz, dx);
            tile.twitch += 0.1f;
        } else if (player != null) {
            double dx = player.getX() - (pos.getX() + 0.5);
            double dz = player.getZ() - (pos.getZ() + 0.5);
            tile.lookYaw = (float) Math.atan2(dz, dx);
            tile.twitch += 0.1f;
        } else {
            tile.lookYaw += 0.01f;
        }

        float current = tile.brainRotation * Mth.DEG_TO_RAD;
        float delta = Mth.wrapDegrees((tile.lookYaw - current) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        current += delta * 0.04f;
        tile.brainRotation = current * Mth.RAD_TO_DEG;
        tile.brainY = Mth.sin(tile.twitch) * 0.03f;
    }

    private void attractOrb(ExperienceOrb orb) {
        double dx = (worldPosition.getX() + 0.5 - orb.getX()) / 25.0;
        double dy = (worldPosition.getY() + 0.5 - orb.getY()) / 25.0;
        double dz = (worldPosition.getZ() + 0.5 - orb.getZ()) / 25.0;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double pull = 1.0 - dist;
        if (pull > 0.0) {
            pull *= pull;
            Vec3 motion = orb.getDeltaMovement();
            orb.setDeltaMovement(
                    motion.x + dx / dist * pull * 0.3,
                    motion.y + dy / dist * pull * 0.5,
                    motion.z + dz / dist * pull * 0.3
            );
        }
    }

    private void eatNearbyOrbs() {
        if (level == null) {
            return;
        }
        AABB box = new AABB(
                worldPosition.getX() - 0.1, worldPosition.getY() - 0.1, worldPosition.getZ() - 0.1,
                worldPosition.getX() + 1.1, worldPosition.getY() + 1.1, worldPosition.getZ() + 1.1
        );
        List<ExperienceOrb> orbs = level.getEntitiesOfClass(ExperienceOrb.class, box);
        if (orbs.isEmpty()) {
            return;
        }
        for (ExperienceOrb orb : orbs) {
            if (!orb.isAlive()) {
                continue;
            }
            xp += orb.getValue();
            if (xp > xpMax) {
                xp = xpMax;
            }
            orb.playSound(SoundEvents.GENERIC_EAT, 0.1f,
                    (level.random.nextFloat() - level.random.nextFloat()) * 0.2f + 1.0f);
            orb.discard();
        }
        markDirtyAndSync();
    }

    public ExperienceOrb getClosestXPOrb() {
        if (level == null) {
            return null;
        }
        double closest = Double.MAX_VALUE;
        ExperienceOrb found = null;
        AABB box = new AABB(worldPosition).inflate(8.0);
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box)) {
            double dist = orb.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
            if (dist < closest) {
                found = orb;
                closest = dist;
            }
        }
        return found;
    }

    public int getXP() {
        return xp;
    }

    public float getFillPercent() {
        return (float) xp / xpMax;
    }

    public int getComparatorOutput() {
        if (xp == 0) {
            return 0;
        }
        return 1 + (int) ((xp / (float) xpMax) * 14);
    }
}
