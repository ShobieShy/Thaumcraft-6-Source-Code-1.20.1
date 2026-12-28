package thaumcraft.common.blocks.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.crafting.IInfusionStabiliserExt;
import thaumcraft.common.blocks.BlockTC;
import thaumcraft.common.tiles.crafting.TilePedestal;

import javax.annotation.Nullable;

/**
 * Pedestal block for displaying items and use in infusion crafting.
 * Different variants (arcane, ancient, eldritch) provide different stability bonuses.
 * CHARGE is shared with {@link BlockInlay} so stabilizer energy can flow into the pedestal.
 */
public class BlockPedestal extends BlockTC implements EntityBlock, IInfusionStabiliserExt {

    /**
     * Same property instance as {@link BlockInlay#CHARGE}. BlockInlay.getMaxStrength reads this
     * property from pedestal states, so a separately created IntegerProperty would crash.
     */
    public static final IntegerProperty CHARGE = BlockInlay.CHARGE;

    public enum PedestalType {
        ARCANE(0.0f),
        ANCIENT(0.0f),
        ELDRITCH(0.1f); // Eldritch provides stability bonus

        private final float stabilityBonus;

        PedestalType(float stabilityBonus) {
            this.stabilityBonus = stabilityBonus;
        }

        public float getStabilityBonus() {
            return stabilityBonus;
        }
    }

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0),   // Base
            Block.box(3.0, 4.0, 3.0, 13.0, 10.0, 13.0),  // Middle
            Block.box(1.0, 10.0, 1.0, 15.0, 14.0, 15.0)  // Top
    );

    private final PedestalType pedestalType;

    public BlockPedestal(PedestalType type) {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(2.0f, 10.0f)
                .sound(SoundType.STONE)
                .noOcclusion());
        this.pedestalType = type;
        registerDefaultState(stateDefinition.any().setValue(CHARGE, 0));
    }

    public PedestalType getPedestalType() {
        return pedestalType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof TilePedestal pedestal) {
            ItemStack heldItem = player.getItemInHand(hand);

            if (pedestal.getDisplayedItem().isEmpty() && !heldItem.isEmpty()) {
                pedestal.tryInsertItem(player, heldItem);
            } else if (!pedestal.getDisplayedItem().isEmpty()) {
                ItemStack taken = pedestal.tryTakeItem(player);
                if (!taken.isEmpty()) {
                    if (!player.getInventory().add(taken)) {
                        player.drop(taken, false);
                    }
                }
            }
        }

        return InteractionResult.CONSUME;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide && !oldState.is(state.getBlock())) {
            BlockInlay.updateSurroundingInlay(level, pos, state);
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockInlay.notifyInlayNeighborsOfStateChange(level, pos.relative(dir));
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof TilePedestal pedestal) {
                pedestal.dropContents();
            }
            super.onRemove(state, level, pos, newState, isMoving);
            if (!level.isClientSide) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    level.updateNeighborsAt(pos.relative(dir), this);
                }
                BlockInlay.updateSurroundingInlay(level, pos, state);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockInlay.notifyInlayNeighborsOfStateChange(level, pos.relative(dir));
                }
            }
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (!level.isClientSide) {
            BlockInlay.updateSurroundingInlay(level, pos, state);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGE) > 0 && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ENCHANT,
                    pos.getX() + 0.2 + random.nextDouble() * 0.6,
                    pos.getY() + 0.2,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                    0.0, 0.05, 0.0);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TilePedestal(pos, state);
    }

    // ==================== IInfusionStabiliserExt ====================

    @Override
    public boolean canStabaliseInfusion(Level level, BlockPos pos) {
        return true;
    }

    @Override
    public float getStabilizationAmount(Level level, BlockPos pos) {
        return pedestalType.getStabilityBonus();
    }

    @Override
    public boolean hasSymmetryPenalty(Level level, BlockPos pos1, BlockPos pos2) {
        BlockEntity te1 = level.getBlockEntity(pos1);
        BlockEntity te2 = level.getBlockEntity(pos2);
        if (te1 instanceof TilePedestal ped1 && te2 instanceof TilePedestal ped2) {
            return ped1.getItem(0).isEmpty() != ped2.getItem(0).isEmpty();
        }
        return false;
    }

    @Override
    public float getSymmetryPenalty(Level level, BlockPos pos) {
        return 0.1f;
    }

    /**
     * Creates an arcane pedestal.
     */
    public static BlockPedestal createArcane() {
        return new BlockPedestal(PedestalType.ARCANE);
    }

    /**
     * Creates an ancient pedestal.
     */
    public static BlockPedestal createAncient() {
        return new BlockPedestal(PedestalType.ANCIENT);
    }

    /**
     * Creates an eldritch pedestal with stability bonus.
     */
    public static BlockPedestal createEldritch() {
        return new BlockPedestal(PedestalType.ELDRITCH);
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
