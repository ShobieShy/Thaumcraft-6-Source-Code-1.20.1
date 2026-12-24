package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModSounds;

/**
 * Tainted wood log. Spreads fibres while a seed is nearby and collapses into
 * flux goo when the seed is gone. Sustains leaves the same way 1.12 did.
 */
public class BlockTaintLog extends RotatedPillarBlock implements ITaintBlock {

    public BlockTaintLog() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(3.0f, 100.0f)
                .sound(ModSounds.GORE_TYPE)
                .randomTicks()
                .ignitedByLava());
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 4;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 4;
    }

    @Override
    public void die(Level level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, ModBlocks.FLUX_GOO.get().defaultBlockState());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!TaintHelper.isNearTaintSeed(level, pos)) {
            die(level, pos, state);
        } else {
            TaintHelper.spreadFibres(level, pos);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            int radius = 4;
            int checkRadius = radius + 1;
            if (level.isAreaLoaded(pos, checkRadius)) {
                for (BlockPos checkPos : BlockPos.betweenClosed(
                        pos.offset(-radius, -radius, -radius),
                        pos.offset(radius, radius, radius))) {
                    BlockState checkState = level.getBlockState(checkPos);
                    if (checkState.is(BlockTags.LEAVES)) {
                        level.scheduleTick(checkPos.immutable(), checkState.getBlock(), 1);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
