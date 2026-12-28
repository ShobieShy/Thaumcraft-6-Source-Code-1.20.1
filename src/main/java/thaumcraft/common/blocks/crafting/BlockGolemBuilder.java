package thaumcraft.common.blocks.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.server.level.ServerPlayer;
import thaumcraft.common.blocks.BlockTCDevice;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

import javax.annotation.Nullable;

/**
 * Golem Press / Golem Builder multiblock core.
 * The original structure is rendered by {@code GolemBuilderRenderer} while the
 * surrounding components become invisible placeholders.
 */
public class BlockGolemBuilder extends BlockTCDevice {

    public static boolean ignore;

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public BlockGolemBuilder() {
        super(Properties.of()
                .strength(2.0f, 6.0f)
                .sound(SoundType.STONE)
                .noOcclusion());
    }

    @Override
    protected boolean hasFacing() {
        return true;
    }

    @Override
    protected boolean hasEnabled() {
        return false;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileGolemBuilder(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return createTickerHelper(type, ModBlockEntities.GOLEM_BUILDER.get(), TileGolemBuilder::clientTick);
        } else {
            return createTickerHelper(type, ModBlockEntities.GOLEM_BUILDER.get(), TileGolemBuilder::serverTick);
        }
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof TileGolemBuilder golemBuilder) {
            ((ServerPlayer) player).openMenu(golemBuilder, pos);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof TileGolemBuilder golemBuilder) {
                golemBuilder.dropContents();
            }
            if (!level.isClientSide) {
                destroy(level, pos, state, pos);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public static void destroy(Level level, BlockPos pos, BlockState state, BlockPos startPos) {
        if (ignore || level.isClientSide) {
            return;
        }
        ignore = true;
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos check = pos.offset(x, y, z);
                    if (check.equals(startPos)) {
                        continue;
                    }
                    BlockState bs = level.getBlockState(check);
                    if (bs.is(ModBlocks.PLACEHOLDER_BARS.get())) {
                        level.setBlock(check, Blocks.IRON_BARS.defaultBlockState(), 3);
                    } else if (bs.is(ModBlocks.PLACEHOLDER_ANVIL.get())) {
                        level.setBlock(check, Blocks.ANVIL.defaultBlockState(), 3);
                    } else if (bs.is(ModBlocks.PLACEHOLDER_CAULDRON.get())) {
                        level.setBlock(check, Blocks.CAULDRON.defaultBlockState(), 3);
                    } else if (bs.is(ModBlocks.PLACEHOLDER_TABLE.get())) {
                        level.setBlock(check, ModBlocks.TABLE_STONE.get().defaultBlockState(), 3);
                    }
                }
            }
        }
        if (!pos.equals(startPos)) {
            level.setBlock(pos, Blocks.PISTON.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, net.minecraft.core.Direction.UP), 3);
        }
        ignore = false;
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        return this.use(state, level, pos, player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        net.minecraft.world.InteractionResult result = this.use(state, level, pos, player, hand, hit);
        return result.consumesAction() ? net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide) : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
