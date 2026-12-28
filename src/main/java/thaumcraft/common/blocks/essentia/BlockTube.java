package thaumcraft.common.blocks.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.tools.ItemResonator;
import thaumcraft.common.tiles.essentia.TileTube;
import thaumcraft.common.tiles.essentia.TileTubeBuffer;
import thaumcraft.common.tiles.essentia.TileTubeFilter;
import thaumcraft.common.tiles.essentia.TileTubeOneway;
import thaumcraft.common.tiles.essentia.TileTubeRestrict;
import thaumcraft.common.tiles.essentia.TileTubeValve;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

import javax.annotation.Nullable;

/**
 * Essentia tubes for transporting essentia between containers.
 * Variants:
 * - Normal: Basic transport
 * - Restricted: One-way flow
 * - Filter: Only allows specific aspect
 * - Valve: Can be toggled on/off
 * - Buffer: Stores small amount of essentia
 */
public class BlockTube extends Block implements EntityBlock {

    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");

    // Center tube shape
    private static final VoxelShape CENTER = Block.box(5.0, 5.0, 5.0, 11.0, 11.0, 11.0);

    // Connection shapes for each direction
    private static final VoxelShape NORTH_AABB = Block.box(5.0, 5.0, 0.0, 11.0, 11.0, 5.0);
    private static final VoxelShape SOUTH_AABB = Block.box(5.0, 5.0, 11.0, 11.0, 11.0, 16.0);
    private static final VoxelShape EAST_AABB = Block.box(11.0, 5.0, 5.0, 16.0, 11.0, 11.0);
    private static final VoxelShape WEST_AABB = Block.box(0.0, 5.0, 5.0, 5.0, 11.0, 11.0);
    private static final VoxelShape UP_AABB = Block.box(5.0, 11.0, 5.0, 11.0, 16.0, 11.0);
    private static final VoxelShape DOWN_AABB = Block.box(5.0, 0.0, 5.0, 11.0, 5.0, 11.0);

    public enum TubeType {
        NORMAL,
        RESTRICTED,
        FILTER,
        VALVE,
        BUFFER,
        ONEWAY
    }

    private final TubeType tubeType;

    public BlockTube(TubeType type) {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(0.5f, 5.0f)
                .sound(SoundType.METAL)
                .noOcclusion());
        this.tubeType = type;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false));
    }

    public TubeType getTubeType() {
        return tubeType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CENTER;

        if (state.getValue(NORTH)) shape = Shapes.or(shape, NORTH_AABB);
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, SOUTH_AABB);
        if (state.getValue(EAST)) shape = Shapes.or(shape, EAST_AABB);
        if (state.getValue(WEST)) shape = Shapes.or(shape, WEST_AABB);
        if (state.getValue(UP)) shape = Shapes.or(shape, UP_AABB);
        if (state.getValue(DOWN)) shape = Shapes.or(shape, DOWN_AABB);

        return shape;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction dir : Direction.values()) {
            state = state.setValue(getPropertyForDirection(dir), canConnectTo(level, pos.relative(dir), dir.getOpposite(), pos));
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile instanceof TileTube tube && placer != null) {
            tube.facing = Direction.getNearest(placer.getLookAngle().x, placer.getLookAngle().y, placer.getLookAngle().z);
            tube.markDirtyAndSync();
        }
        if (!level.isClientSide) {
            BlockState connected = state;
            for (Direction dir : Direction.values()) {
                connected = connected.setValue(getPropertyForDirection(dir),
                        canConnectTo(level, pos.relative(dir), dir.getOpposite(), pos));
            }
            if (connected != state) {
                level.setBlock(pos, connected, 3);
            }
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                   LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean connected = canConnectTo(level, neighborPos, direction.getOpposite(), pos);
        return state.setValue(getPropertyForDirection(direction), connected);
    }

    private BooleanProperty getPropertyForDirection(Direction dir) {
        return switch (dir) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    private boolean canConnectTo(LevelAccessor level, BlockPos neighborPos, Direction neighborSide, BlockPos tubePos) {
        BlockEntity self = level.getBlockEntity(tubePos);
        if (self instanceof IEssentiaTransport tube && !tube.isConnectable(neighborSide.getOpposite())) {
            return false;
        }
        BlockEntity te = level.getBlockEntity(neighborPos);
        if (te instanceof IEssentiaTransport transport) {
            return transport.isConnectable(neighborSide);
        }
        return false;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        BlockEntity blockEntity = level.getBlockEntity(pos);

        if (tubeType == TubeType.VALVE) {
            if (held.getItem() instanceof ICaster || held.getItem() instanceof ItemResonator
                    || held.getItem() == this.asItem()) {
                return InteractionResult.PASS;
            }
            if (blockEntity instanceof TileTubeValve valve) {
                if (!level.isClientSide) {
                    valve.setOpen(!valve.isOpen());
                    level.playSound(null, pos, ModSounds.SQUEEK.get(), SoundSource.BLOCKS,
                            0.7f, 0.9f + level.random.nextFloat() * 0.2f);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        } else if (tubeType == TubeType.FILTER && blockEntity instanceof TileTubeFilter filter) {
            if (player.isShiftKeyDown() && filter.getFilter() != null) {
                if (!level.isClientSide) {
                    filter.clearFilter();
                } else {
                    level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                            SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 1.0f, false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (filter.getFilter() == null && held.getItem() instanceof IEssentiaContainerItem container) {
                AspectList aspects = container.getAspects(held);
                if (aspects != null && aspects.size() > 0) {
                    if (!level.isClientSide) {
                        filter.setFilter(aspects.getAspects()[0]);
                    } else {
                        level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                                SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 1.0f, false);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            int spilled = 0;
            if (blockEntity instanceof TileTubeBuffer buffer) {
                spilled = buffer.aspects.visSize();
            } else if (blockEntity instanceof TileTube tube) {
                spilled = tube.getEssentiaAmount(Direction.UP);
            }
            if (spilled > 0) {
                if (!level.isClientSide) {
                    AuraHelper.polluteAura(level, pos, spilled, true);
                } else {
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                            0.1f, 1.0f + level.random.nextFloat() * 0.1f, false);
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof TileTubeBuffer buffer) {
            float ratio = buffer.aspects.visSize() / 10.0f;
            return Mth.floor(ratio * 14.0f) + (buffer.aspects.visSize() > 0 ? 1 : 0);
        }
        return 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (tubeType) {
            case FILTER -> new TileTubeFilter(pos, state);
            case VALVE -> new TileTubeValve(pos, state);
            case BUFFER -> new TileTubeBuffer(pos, state);
            case ONEWAY -> new TileTubeOneway(pos, state);
            case RESTRICTED -> new TileTubeRestrict(pos, state);
            default -> new TileTube(pos, state);
        };
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return switch (tubeType) {
            case FILTER -> tickIf(type, ModBlockEntities.TUBE_FILTER.get(), level,
                    (lvl, pos, st, te) -> TileTube.serverTick(lvl, pos, st, (TileTube) te),
                    (lvl, pos, st, te) -> TileTube.clientTick(lvl, pos, st, (TileTube) te));
            case VALVE -> tickIf(type, ModBlockEntities.TUBE_VALVE.get(), level,
                    (lvl, pos, st, te) -> TileTubeValve.serverTickValve(lvl, pos, st, (TileTubeValve) te),
                    (lvl, pos, st, te) -> TileTubeValve.clientTickValve(lvl, pos, st, (TileTubeValve) te));
            case BUFFER -> tickIf(type, ModBlockEntities.TUBE_BUFFER.get(), level,
                    (lvl, pos, st, te) -> TileTubeBuffer.serverTickBuffer(lvl, pos, st, (TileTubeBuffer) te),
                    (lvl, pos, st, te) -> TileTube.clientTick(lvl, pos, st, (TileTube) te));
            case ONEWAY -> tickIf(type, ModBlockEntities.TUBE_ONEWAY.get(), level,
                    (lvl, pos, st, te) -> TileTube.serverTick(lvl, pos, st, (TileTube) te),
                    (lvl, pos, st, te) -> TileTube.clientTick(lvl, pos, st, (TileTube) te));
            case RESTRICTED -> tickIf(type, ModBlockEntities.TUBE_RESTRICT.get(), level,
                    (lvl, pos, st, te) -> TileTube.serverTick(lvl, pos, st, (TileTube) te),
                    (lvl, pos, st, te) -> TileTube.clientTick(lvl, pos, st, (TileTube) te));
            default -> tickIf(type, ModBlockEntities.TUBE.get(), level,
                    (lvl, pos, st, te) -> TileTube.serverTick(lvl, pos, st, (TileTube) te),
                    (lvl, pos, st, te) -> TileTube.clientTick(lvl, pos, st, (TileTube) te));
        };
    }

    @Nullable
    private static <T extends BlockEntity> BlockEntityTicker<T> tickIf(
            BlockEntityType<T> given, BlockEntityType<?> expected, Level level,
            BlockEntityTicker<? super T> serverTicker, BlockEntityTicker<? super T> clientTicker) {
        if (given != expected) {
            return null;
        }
        @SuppressWarnings("unchecked")
        BlockEntityTicker<T> ticker = (BlockEntityTicker<T>) (level.isClientSide ? clientTicker : serverTicker);
        return ticker;
    }

    /**
     * Create a normal essentia tube.
     */
    public static BlockTube createNormal() {
        return new BlockTube(TubeType.NORMAL);
    }

    /**
     * Create a restricted tube (one-way flow).
     */
    public static BlockTube createRestricted() {
        return new BlockTube(TubeType.RESTRICTED);
    }

    /**
     * Create a filter tube (aspect filtering).
     */
    public static BlockTube createFilter() {
        return new BlockTube(TubeType.FILTER);
    }

    /**
     * Create a valve tube (toggleable).
     */
    public static BlockTube createValve() {
        return new BlockTube(TubeType.VALVE);
    }

    /**
     * Create a buffer tube (small storage).
     */
    public static BlockTube createBuffer() {
        return new BlockTube(TubeType.BUFFER);
    }

    /**
     * Create a one-way tube (directional flow only).
     */
    public static BlockTube createOneway() {
        return new BlockTube(TubeType.ONEWAY);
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
