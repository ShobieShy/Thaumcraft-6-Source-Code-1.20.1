package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.entities.EntityFallingTaint;
import thaumcraft.common.entities.monster.tainted.EntityTaintSwarm;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEffects;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

import java.util.Collections;
import java.util.List;

/**
 * Solid taint blocks: soil, rock, crust, and geyser.
 */
public class BlockTaint extends Block implements ITaintBlock {

    public enum TaintType {
        SOIL,
        ROCK,
        CRUST,
        GEYSER
    }

    private final TaintType type;

    public BlockTaint(TaintType type) {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(10.0f, 100.0f)
                .sound(ModSounds.GORE_TYPE)
                .randomTicks());
        this.type = type;
    }

    public TaintType getTaintType() {
        return type;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public void die(Level level, BlockPos pos, BlockState state) {
        switch (type) {
            case ROCK -> level.setBlockAndUpdate(pos, ModBlocks.POROUS_STONE.get().defaultBlockState());
            case SOIL -> level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            case CRUST, GEYSER -> level.setBlockAndUpdate(pos, ModBlocks.FLUX_GOO.get().defaultBlockState());
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!TaintHelper.isNearTaintSeed(level, pos) && random.nextInt(10) == 0) {
            die(level, pos, state);
            return;
        }

        switch (type) {
            case ROCK -> TaintHelper.spreadFibres(level, pos);
            case CRUST -> tickCrust(level, pos, random);
            case GEYSER -> tickGeyser(level, pos, random);
            default -> {
            }
        }
    }

    private void tickCrust(ServerLevel level, BlockPos pos, RandomSource random) {
        if (tryToFall(level, pos, pos)) {
            return;
        }
        if (level.isEmptyBlock(pos.above())) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            boolean doIt = true;
            for (int a = 1; a < 4; a++) {
                if (!level.isEmptyBlock(pos.relative(dir).below(a))) {
                    doIt = false;
                    break;
                }
                if (level.getBlockState(pos.below(a)).getBlock() != this) {
                    doIt = false;
                    break;
                }
            }
            if (doIt && tryToFall(level, pos, pos.relative(dir))) {
                return;
            }
        }
    }

    private void tickGeyser(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.2f
                && level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 32.0)
                && EntityUtils.getEntitiesInRange(level, pos, 32.0, EntityTaintSwarm.class).isEmpty()) {
            EntityTaintSwarm swarm = new EntityTaintSwarm(level);
            swarm.moveTo(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5,
                    random.nextInt(360), 0.0f);
            level.addFreshEntity(swarm);
        } else if (AuraHelper.getFlux(level, pos) < 2.0f) {
            AuraHelper.polluteAura(level, pos, 0.25f, true);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living
                && !(living instanceof ITaintedMob)
                && !living.isInvertedHealAndHarm()
                && level.random.nextInt(250) == 0) {
            living.addEffect(new MobEffectInstance(ModEffects.FLUX_TAINT, 200, 0, false, true));
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int eventId, int eventParam) {
        if (eventId == 1) {
            if (level.isClientSide) {
                level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                        SoundEvents.CHORUS_FLOWER_DEATH, SoundSource.BLOCKS,
                        0.1f, 0.9f + level.random.nextFloat() * 0.2f, false);
            }
            return true;
        }
        return super.triggerEvent(state, level, pos, eventId, eventParam);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (type == TaintType.ROCK) {
            ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
            int fortune = tool == null ? 0 : thaumcraft.common.lib.utils.EnchantmentLookup.itemLevel(tool, Enchantments.FORTUNE);
            if (builder.getLevel().random.nextInt(15) + fortune > 13) {
                return Collections.singletonList(new ItemStack(ModItems.FLUX_CRYSTAL.get()));
            }
            return Collections.emptyList();
        }
        return Collections.emptyList();
    }

    /**
     * Falling crust can enter air, fire, fibre, replaceable blocks, liquids, and
     * partial flux goo. Nearby logs hold the crust in place.
     */
    public static boolean canFallBelow(Level level, BlockPos pos) {
        for (int xx = -1; xx <= 1; xx++) {
            for (int zz = -1; zz <= 1; zz++) {
                for (int yy = -1; yy <= 1; yy++) {
                    if (TaintHelper.isWoodLog(level, pos.offset(xx, yy, zz))) {
                        return false;
                    }
                }
            }
        }

        BlockState bs = level.getBlockState(pos);
        Block block = bs.getBlock();
        if (bs.isAir()) {
            return true;
        }
        if (block == ModBlocks.FLUX_GOO.get() && bs.getValue(BlockFluxGoo.LEVEL) >= 4) {
            return false;
        }
        return block == Blocks.FIRE
                || block instanceof BlockTaintFibre
                || bs.canBeReplaced()
                || !bs.getFluidState().isEmpty()
                || block == ModBlocks.FLUX_GOO.get();
    }

    private boolean tryToFall(Level level, BlockPos pos, BlockPos fallPos) {
        if (!BlockTaintFibre.isOnlyAdjacentToTaint(level, pos)) {
            return false;
        }

        if (canFallBelow(level, fallPos.below()) && fallPos.getY() >= level.getMinBuildHeight()) {
            int range = 32;
            if (level.isAreaLoaded(fallPos, range)) {
                if (!level.isClientSide) {
                    EntityFallingTaint fallingTaint = new EntityFallingTaint(
                            level,
                            fallPos.getX() + 0.5,
                            fallPos.getY() + 0.5,
                            fallPos.getZ() + 0.5,
                            level.getBlockState(pos),
                            pos);
                    level.addFreshEntity(fallingTaint);
                    return true;
                }
            } else {
                level.removeBlock(pos, false);
                BlockPos landPos = fallPos;
                while (canFallBelow(level, landPos.below()) && landPos.getY() > level.getMinBuildHeight()) {
                    landPos = landPos.below();
                }
                if (landPos.getY() > level.getMinBuildHeight()) {
                    level.setBlockAndUpdate(landPos, ModBlocks.TAINT_CRUST.get().defaultBlockState());
                }
            }
        }
        return false;
    }
}
