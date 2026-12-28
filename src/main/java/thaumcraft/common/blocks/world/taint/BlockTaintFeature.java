package thaumcraft.common.blocks.world.taint;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModSounds;

/**
 * Taint tendril / growth attached to a surface. Dies into flux goo without a
 * nearby seed and can become a geyser on a vertical taint log.
 */
public class BlockTaintFeature extends DirectionalBlock implements ITaintBlock {
    public static final MapCodec<BlockTaintFeature> CODEC = simpleCodec(properties -> new BlockTaintFeature());

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }


    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final VoxelShape SHAPE_DOWN = Block.box(2, 10, 2, 14, 16, 14);
    private static final VoxelShape SHAPE_UP = Block.box(2, 0, 2, 14, 6, 14);
    private static final VoxelShape SHAPE_NORTH = Block.box(2, 2, 10, 14, 14, 16);
    private static final VoxelShape SHAPE_SOUTH = Block.box(2, 2, 0, 14, 14, 6);
    private static final VoxelShape SHAPE_WEST = Block.box(10, 2, 2, 16, 14, 14);
    private static final VoxelShape SHAPE_EAST = Block.box(0, 2, 2, 6, 14, 14);

    public BlockTaintFeature() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(0.1f)
                .sound(ModSounds.GORE_TYPE)
                .lightLevel(state -> 10)
                .noOcclusion()
                .noCollission()
                .randomTicks());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> SHAPE_DOWN;
            case UP -> SHAPE_UP;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos attachPos = pos.relative(facing.getOpposite());
        BlockState attachState = level.getBlockState(attachPos);
        return attachState.isFaceSturdy(level, attachPos, facing);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                   LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        if (direction == facing.getOpposite() && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public void die(Level level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, ModBlocks.FLUX_GOO.get().defaultBlockState());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!TaintHelper.isNearTaintSeed(level, pos) && random.nextInt(10) == 0) {
            die(level, pos, state);
            return;
        }

        TaintHelper.spreadFibres(level, pos);

        if (random.nextInt(100) == 0) {
            BlockState belowState = level.getBlockState(pos.below());
            if (belowState.is(ModBlocks.TAINT_LOG.get())
                    && belowState.getValue(BlockTaintLog.AXIS) == Direction.Axis.Y) {
                level.setBlockAndUpdate(pos, ModBlocks.TAINT_GEYSER.get().defaultBlockState());
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            RandomSource random = level.random;
            if (random.nextFloat() < 0.333f) {
                EntityTaintCrawler crawler = new EntityTaintCrawler(level);
                crawler.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        random.nextInt(360), 0.0f);
                level.addFreshEntity(crawler);
            } else {
                AuraHelper.polluteAura(level, pos, 1.0f, true);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }
}
