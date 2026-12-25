package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CoralBlock;
import net.minecraft.world.level.block.CoralPlantBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.IPlantable;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.config.ModConfig;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.lib.utils.Utils;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;

import java.util.List;

/**
 * Taint spread and seed tracking. Spread radius comes from {@link ModConfig#taintSpreadArea}.
 */
public final class TaintHelper {

    private TaintHelper() {
    }

    public static void addTaintSeed(Level level, BlockPos pos) {
        TaintSeedTracker.add(level, pos);
    }

    public static void removeTaintSeed(Level level, BlockPos pos) {
        TaintSeedTracker.remove(level, pos);
    }

    /**
     * True when a live taint seed covers {@code pos}. Stale seed entries whose
     * entity is gone are dropped, matching 1.12.
     */
    public static boolean isNearTaintSeed(Level level, BlockPos pos) {
        int area = ModConfig.taintSpreadArea;
        double areaSq = (double) area * area;
        List<BlockPos> seeds = TaintSeedTracker.nearby(level, pos, area);
        for (BlockPos seedPos : seeds) {
            if (seedPos.distSqr(pos) > areaSq) {
                continue;
            }
            if (!level.isLoaded(seedPos)) {
                return true;
            }
            if (EntityUtils.getEntitiesInRange(level, seedPos, 1.0, EntityTaintSeed.class).isEmpty()) {
                removeTaintSeed(level, seedPos);
                return false;
            }
            return true;
        }
        return false;
    }

    public static boolean isAtTaintSeedEdge(Level level, BlockPos pos) {
        int area = ModConfig.taintSpreadArea;
        double areaSq = (double) area * area;
        double fringeSq = (area * 0.8) * (area * 0.8);
        List<BlockPos> seeds = TaintSeedTracker.nearby(level, pos, area);
        for (BlockPos seedPos : seeds) {
            double distSq = seedPos.distSqr(pos);
            if (distSq < areaSq && distSq > fringeSq) {
                return true;
            }
        }
        return false;
    }

    public static void spreadFibres(Level level, BlockPos pos) {
        spreadFibres(level, pos, false);
    }

    public static void spreadFibres(Level level, BlockPos pos, boolean ignore) {
        if (level.isClientSide) {
            return;
        }
        if (!ignore && ModConfig.wussMode) {
            return;
        }

        float fluxMod = 0.001f + AuraHandler.getFluxSaturation(level, pos) * 2.0f;
        if (!ignore && level.random.nextFloat() > ModConfig.taintSpreadRate / 100.0f * fluxMod) {
            return;
        }
        if (!isNearTaintSeed(level, pos)) {
            return;
        }

        BlockPos target = pos.offset(
                level.random.nextInt(3) - 1,
                level.random.nextInt(3) - 1,
                level.random.nextInt(3) - 1);
        if (target.equals(pos) || !level.isLoaded(target)) {
            return;
        }

        BlockState targetState = level.getBlockState(target);
        Block targetBlock = targetState.getBlock();
        float hardness = targetState.getDestroySpeed(level, target);
        if (hardness < 0.0f || hardness > 10.0f) {
            return;
        }

        if (trySpreadFibre(level, target, targetState, targetBlock)) {
            return;
        }
        if (tryConvertLeaves(level, target, targetState)) {
            return;
        }
        if (tryConvertHemmedBlock(level, target, targetState, targetBlock, hardness)) {
            return;
        }
        trySpawnSeed(level, target, targetState);
    }

    public static boolean isTaintBlock(BlockState state) {
        return state.getBlock() instanceof ITaintBlock;
    }

    public static boolean isWoodLog(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return Utils.isWoodLog(level, pos) || state.is(ModBlocks.TAINT_LOG.get());
    }

    public static void clearDimension(ResourceKey<Level> dimension) {
        TaintSeedTracker.clear(dimension);
    }

    public static void clearAll() {
        TaintSeedTracker.clearAll();
    }

    private static boolean trySpreadFibre(Level level, BlockPos target, BlockState state, Block block) {
        if (state.is(BlockTags.LEAVES) || !state.getFluidState().isEmpty()) {
            return false;
        }
        boolean plantLike = level.isEmptyBlock(target)
                || state.canBeReplaced()
                || block instanceof BushBlock
                || block instanceof IPlantable;
        if (!plantLike) {
            return false;
        }
        if (!BlockUtils.isAdjacentToSolidBlock(level, target) || BlockTaintFibre.isOnlyAdjacentToTaint(level, target)) {
            return false;
        }
        placeFibre(level, target);
        return true;
    }

    private static boolean tryConvertLeaves(Level level, BlockPos target, BlockState state) {
        if (!state.is(BlockTags.LEAVES)) {
            return false;
        }
        Direction face = BlockUtils.getFaceBlockTouching(level, target, ModBlocks.TAINT_LOG.get());
        if (level.random.nextFloat() < 0.6f && face != null) {
            BlockState feature = ModBlocks.TAINT_FEATURE.get().defaultBlockState()
                    .setValue(BlockTaintFeature.FACING, face.getOpposite());
            level.setBlockAndUpdate(target, feature);
        } else {
            placeFibre(level, target);
        }
        return true;
    }

    private static boolean tryConvertHemmedBlock(Level level, BlockPos target, BlockState state, Block block, float hardness) {
        if (!BlockTaintFibre.isHemmedByTaint(level, target) || hardness >= 5.0f) {
            return false;
        }
        if (isWoodLog(level, target) && !isTaintBlock(state)) {
            Direction.Axis axis = Direction.Axis.Y;
            if (state.hasProperty(BlockStateProperties.AXIS)) {
                axis = state.getValue(BlockStateProperties.AXIS);
            } else if (state.getBlock() instanceof RotatedPillarBlock && state.hasProperty(RotatedPillarBlock.AXIS)) {
                axis = state.getValue(RotatedPillarBlock.AXIS);
            }
            level.setBlockAndUpdate(target, ModBlocks.TAINT_LOG.get().defaultBlockState().setValue(BlockTaintLog.AXIS, axis));
            return true;
        }
        if (isCrustMaterial(level, target, state, block)) {
            convertTaint(level, target, ModBlocks.TAINT_CRUST.get());
            return true;
        }
        if (isSoilMaterial(level, target, state, block)) {
            convertTaint(level, target, ModBlocks.TAINT_SOIL.get());
            return true;
        }
        if (isRockMaterial(level, target, state)) {
            convertTaint(level, target, ModBlocks.TAINT_ROCK.get());
            return true;
        }
        return false;
    }

    private static void trySpawnSeed(Level level, BlockPos target, BlockState state) {
        if (!state.is(ModBlocks.TAINT_SOIL.get()) && !state.is(ModBlocks.TAINT_ROCK.get())) {
            return;
        }
        if (!level.isEmptyBlock(target.above())) {
            return;
        }
        if (AuraHelper.getFlux(level, target) < 5.0f) {
            return;
        }
        if (level.random.nextFloat() >= ModConfig.taintSpreadRate / 100.0f * 0.33f) {
            return;
        }
        if (!isAtTaintSeedEdge(level, target)) {
            return;
        }
        EntityTaintSeed seed = new EntityTaintSeed(ModEntities.TAINT_SEED.get(), level);
        seed.moveTo(target.getX() + 0.5, target.above().getY(), target.getZ() + 0.5,
                level.random.nextInt(360), 0.0f);
        if (seed.checkSpawnRules(level, net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED)) {
            AuraHelper.drainFlux(level, target, 5.0f, false);
            level.addFreshEntity(seed);
        }
    }

    private static void placeFibre(Level level, BlockPos target) {
        Block taintFibre = ModBlocks.TAINT_FIBRE.get();
        BlockState fibreState = taintFibre instanceof BlockTaintFibre fibre
                ? fibre.stateForPlacement(level, target)
                : taintFibre.defaultBlockState();
        level.setBlockAndUpdate(target, fibreState);
        level.blockEvent(target, taintFibre, 1, 0);
        AuraHelper.drainFlux(level, target, 0.01f, false);
    }

    private static void convertTaint(Level level, BlockPos target, Block block) {
        level.setBlockAndUpdate(target, block.defaultBlockState());
        level.blockEvent(target, block, 1, 0);
        AuraHelper.drainFlux(level, target, 0.01f, false);
    }

    /**
     * 1.12 converted mushroom blocks, gourds, cactus, coral, sponge, and wood into taint crust.
     */
    static boolean isCrustMaterial(Level level, BlockPos pos, BlockState state, Block block) {
        if (block == Blocks.RED_MUSHROOM_BLOCK || block == Blocks.BROWN_MUSHROOM_BLOCK
                || block == Blocks.MUSHROOM_STEM
                || block == Blocks.CACTUS
                || block == Blocks.SPONGE || block == Blocks.WET_SPONGE
                || block == Blocks.MELON || block == Blocks.PUMPKIN
                || block == Blocks.CARVED_PUMPKIN || block == Blocks.JACK_O_LANTERN) {
            return true;
        }
        if (block instanceof CoralBlock || block instanceof CoralPlantBlock) {
            return true;
        }
        if (state.is(BlockTags.CORAL_BLOCKS) || state.is(BlockTags.CORAL_PLANTS)
                || state.is(BlockTags.WALL_CORALS) || state.is(BlockTags.PLANKS)
                || state.is(BlockTags.WOODEN_FENCES) || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_DOORS)
                || state.is(BlockTags.WOODEN_TRAPDOORS) || state.is(BlockTags.FENCE_GATES)) {
            return true;
        }
        return state.getMapColor(level, pos) == MapColor.WOOD;
    }

    /**
     * 1.12 converted sand, ground, grass, and clay into taint soil. Gravel used sand material.
     */
    static boolean isSoilMaterial(Level level, BlockPos pos, BlockState state, Block block) {
        if (state.is(BlockTags.SAND) || state.is(BlockTags.DIRT)
                || block == Blocks.GRAVEL || block == Blocks.CLAY
                || block == Blocks.GRASS_BLOCK || block == Blocks.MYCELIUM
                || block == Blocks.PODZOL || block == Blocks.DIRT_PATH
                || block == Blocks.FARMLAND || block == Blocks.MUD
                || block == Blocks.MUDDY_MANGROVE_ROOTS || block == Blocks.ROOTED_DIRT
                || block == Blocks.HAY_BLOCK) {
            return true;
        }
        MapColor color = state.getMapColor(level, pos);
        return color == MapColor.SAND || color == MapColor.DIRT
                || color == MapColor.GRASS || color == MapColor.CLAY;
    }

    static boolean isRockMaterial(Level level, BlockPos pos, BlockState state) {
        if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(BlockTags.STONE_BRICKS) || state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) || state.is(BlockTags.TERRACOTTA)) {
            return true;
        }
        MapColor color = state.getMapColor(level, pos);
        return color == MapColor.STONE || color == MapColor.DEEPSLATE || color == MapColor.NETHER;
    }
}
