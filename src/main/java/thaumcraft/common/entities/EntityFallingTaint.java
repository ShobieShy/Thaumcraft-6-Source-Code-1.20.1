package thaumcraft.common.entities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import thaumcraft.common.blocks.world.taint.BlockTaint;
import thaumcraft.common.blocks.world.taint.BlockTaintFibre;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/**
 * Falling taint crust. Lands on solid ground, flux goo, and taint fibre using
 * the 1.12 placement rules.
 */
public class EntityFallingTaint extends Entity implements IEntityWithComplexSpawn {

    public BlockState fallTile;
    private BlockPos oldPos;
    public int fallTime;
    private int fallHurtMax = 40;
    private float fallHurtAmount = 2.0f;

    public EntityFallingTaint(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public EntityFallingTaint(Level level) {
        this(ModEntities.FALLING_TAINT.get(), level);
    }

    public EntityFallingTaint(Level level, double x, double y, double z, BlockState state, BlockPos originalPos) {
        this(ModEntities.FALLING_TAINT.get(), level);
        this.fallTile = state;
        this.oldPos = originalPos;
        this.blocksBuilding = true;
        setPos(x, y, z);
        setDeltaMovement(Vec3.ZERO);
        xo = x;
        yo = y;
        zo = z;
    }

    public BlockState getBlockState() {
        return fallTile;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected boolean repositionEntityAfterLoad() {
        return false;
    }

    @Override
    public void tick() {
        if (fallTile == null || fallTile.isAir()) {
            discard();
            return;
        }

        xo = getX();
        yo = getY();
        zo = getZ();

        ++fallTime;

        setDeltaMovement(getDeltaMovement().add(0.0, -0.04, 0.0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.98));

        BlockPos currentPos = blockPosition();

        if (!level().isClientSide) {
            if (fallTime == 1) {
                if (oldPos != null && !level().getBlockState(oldPos).equals(fallTile)) {
                    discard();
                    return;
                }
                if (oldPos != null) {
                    level().removeBlock(oldPos, false);
                }
            }

            boolean landedOnGoo = ModBlocks.FLUX_GOO != null
                    && level().getBlockState(currentPos.below()).is(ModBlocks.FLUX_GOO.get());
            if (onGround() || landedOnGoo) {
                setDeltaMovement(getDeltaMovement().multiply(0.7, -0.5, 0.7));

                BlockState occupying = level().getBlockState(currentPos);
                Block occupyingBlock = occupying.getBlock();
                if (!(occupyingBlock instanceof PistonBaseBlock)
                        && !(occupyingBlock instanceof PistonHeadBlock)
                        && !(occupyingBlock instanceof MovingPistonBlock)) {
                    level().playSound(null, currentPos, ModSounds.GORE.get(), SoundSource.BLOCKS,
                            0.5f, ((level().random.nextFloat() - level().random.nextFloat()) * 0.2f + 1.0f) * 0.8f);
                    discard();
                    if (canPlace(currentPos) && !BlockTaint.canFallBelow(level(), currentPos.below())) {
                        level().setBlock(currentPos, fallTile, 3);
                    }
                }
            } else if ((fallTime > 100 && (currentPos.getY() < level().getMinBuildHeight()
                    || currentPos.getY() > level().getMaxBuildHeight())) || fallTime > 600) {
                discard();
            }
        } else if (onGround() || fallTime == 1) {
            for (int j = 0; j < 10; ++j) {
                double angle = level().random.nextFloat() * Math.PI * 2.0;
                double speed = 0.05 + level().random.nextFloat() * 0.05;
                level().addParticle(ParticleTypes.WITCH,
                        getX(), getY() + 0.1, getZ(),
                        Math.cos(angle) * speed, 0.02, Math.sin(angle) * speed);
            }
        }
    }

    private boolean canPlace(BlockPos pos) {
        BlockState currentState = level().getBlockState(pos);
        if (currentState.getBlock() instanceof BlockTaintFibre
                || currentState.is(ModBlocks.FLUX_GOO.get())) {
            return true;
        }
        return currentState.isAir()
                || currentState.canBeReplaced()
                || fallTile.canSurvive(level(), pos);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (fallTile != null) {
            tag.put("BlockState", NbtUtils.writeBlockState(fallTile));
        }
        tag.putInt("Time", fallTime);
        tag.putFloat("FallHurtAmount", fallHurtAmount);
        tag.putInt("FallHurtMax", fallHurtMax);
        if (oldPos != null) {
            tag.putLong("Old", oldPos.asLong());
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("BlockState")) {
            fallTile = NbtUtils.readBlockState(level().holderLookup(net.minecraft.core.registries.Registries.BLOCK), tag.getCompound("BlockState"));
        } else {
            fallTile = Blocks.SAND.defaultBlockState();
        }
        fallTime = tag.getInt("Time");
        if (tag.contains("FallHurtAmount")) {
            fallHurtAmount = tag.getFloat("FallHurtAmount");
            fallHurtMax = tag.getInt("FallHurtMax");
        }
        if (tag.contains("Old")) {
            oldPos = BlockPos.of(tag.getLong("Old"));
        }
    }

    @Override
    public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(fallTile != null ? Block.getId(fallTile) : 0);
    }

    @Override
    public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        int stateId = buffer.readInt();
        fallTile = stateId > 0 ? Block.stateById(stateId) : Blocks.SAND.defaultBlockState();
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.BLOCKS;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }
}
