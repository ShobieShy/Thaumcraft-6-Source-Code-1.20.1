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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.init.ModEffects;
import thaumcraft.init.ModSounds;

import java.util.Random;

/**
 * Surface taint growth. Dies without a nearby seed, spreads fibres, and can
 * grow a flux crystal. Connection and crystal state follow the 1.12 rules.
 */
public class BlockTaintFibre extends Block implements ITaintBlock {

    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");
    public static final BooleanProperty HAS_CRYSTAL = BooleanProperty.create("has_crystal");

    protected static final VoxelShape SHAPE_DOWN = Block.box(0, 0, 0, 16, 1, 16);
    protected static final VoxelShape SHAPE_UP = Block.box(0, 15, 0, 16, 16, 16);
    protected static final VoxelShape SHAPE_NORTH = Block.box(0, 0, 0, 16, 16, 1);
    protected static final VoxelShape SHAPE_SOUTH = Block.box(0, 0, 15, 16, 16, 16);
    protected static final VoxelShape SHAPE_WEST = Block.box(0, 0, 0, 1, 16, 16);
    protected static final VoxelShape SHAPE_EAST = Block.box(15, 0, 0, 16, 16, 16);
    protected static final VoxelShape SHAPE_CRYSTAL = Block.box(4, 0, 4, 12, 5, 12);

    public BlockTaintFibre() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(1.0f)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY)
                .randomTicks()
                .ignitedByLava()
                .sound(ModSounds.GORE_TYPE)
                .isViewBlocking((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false));

        registerDefaultState(stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false)
                .setValue(HAS_CRYSTAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, HAS_CRYSTAL);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    public BlockState stateForPlacement(LevelAccessor level, BlockPos pos) {
        return getStateWithConnections(level, pos);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Shapes.empty();
        if (state.getValue(DOWN)) {
            shape = Shapes.or(shape, SHAPE_DOWN);
        }
        if (state.getValue(UP)) {
            shape = Shapes.or(shape, SHAPE_UP);
        }
        if (state.getValue(NORTH)) {
            shape = Shapes.or(shape, SHAPE_NORTH);
        }
        if (state.getValue(SOUTH)) {
            shape = Shapes.or(shape, SHAPE_SOUTH);
        }
        if (state.getValue(WEST)) {
            shape = Shapes.or(shape, SHAPE_WEST);
        }
        if (state.getValue(EAST)) {
            shape = Shapes.or(shape, SHAPE_EAST);
        }
        if (state.getValue(HAS_CRYSTAL)) {
            shape = Shapes.or(shape, SHAPE_CRYSTAL);
        }
        return shape.isEmpty() ? SHAPE_DOWN : shape;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return getStateWithConnections(context.getLevel(), context.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return getStateWithConnections(level, pos);
    }

    private BlockState getStateWithConnections(LevelAccessor level, BlockPos pos) {
        boolean down = canConnectTo(level, pos, Direction.DOWN);
        boolean up = canConnectTo(level, pos, Direction.UP);
        boolean north = canConnectTo(level, pos, Direction.NORTH);
        boolean south = canConnectTo(level, pos, Direction.SOUTH);
        boolean west = canConnectTo(level, pos, Direction.WEST);
        boolean east = canConnectTo(level, pos, Direction.EAST);

        int growthRoll = new Random(pos.asLong()).nextInt(50);
        boolean hasCrystal = down && growthRoll == 6;

        return defaultBlockState()
                .setValue(DOWN, down)
                .setValue(UP, up)
                .setValue(NORTH, north)
                .setValue(SOUTH, south)
                .setValue(WEST, west)
                .setValue(EAST, east)
                .setValue(HAS_CRYSTAL, hasCrystal);
    }

    private boolean canConnectTo(LevelAccessor level, BlockPos pos, Direction face) {
        BlockPos adjacentPos = pos.relative(face);
        BlockState adjacentState = level.getBlockState(adjacentPos);
        Block adjacentBlock = adjacentState.getBlock();
        if (adjacentBlock instanceof BlockTaintFibre || adjacentBlock instanceof BlockTaintFeature) {
            return false;
        }
        return adjacentState.isFaceSturdy(level, adjacentPos, face.getOpposite());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos adjacent = pos.relative(dir);
            if (level.getBlockState(adjacent).isFaceSturdy(level, adjacent, dir.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            if (!(living instanceof ITaintedMob) && !living.isInvertedHealAndHarm()
                    && level.random.nextInt(750) == 0) {
                living.addEffect(new MobEffectInstance(ModEffects.FLUX_TAINT.get(), 200, 0, false, true));
            }
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState connected = getStateWithConnections(level, pos);
        if (!connected.equals(state)) {
            level.setBlock(pos, connected, 2);
            state = connected;
        }
        if (!state.getValue(HAS_CRYSTAL) && isOnlyAdjacentToTaint(level, pos)) {
            die(level, pos, state);
            return;
        }
        if (!TaintHelper.isNearTaintSeed(level, pos)) {
            die(level, pos, state);
            return;
        }
        TaintHelper.spreadFibres(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (!level.isClientSide && !getStateWithConnections(level, pos).getValue(HAS_CRYSTAL)
                && isOnlyAdjacentToTaint(level, pos)) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void die(Level level, BlockPos pos, BlockState state) {
        level.removeBlock(pos, false);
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
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (state.getValue(HAS_CRYSTAL)) {
            AuraHelper.polluteAura(level, pos, 1.0f, true);
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(HAS_CRYSTAL) ? 12 : 0;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 3;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 3;
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return true;
    }

    /**
     * True when no adjacent solid non-taint block remains. Air and non-solid
     * neighbours do not keep fibre alive, matching 1.12.
     */
    public static boolean isOnlyAdjacentToTaint(Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos adjacent = pos.relative(dir);
            BlockState adjacentState = level.getBlockState(adjacent);
            if (!level.isEmptyBlock(adjacent)
                    && !(adjacentState.getBlock() instanceof ITaintBlock)
                    && adjacentState.isFaceSturdy(level, adjacent, dir.getOpposite())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 1.12 hemmed check: taint neighbours add, air and non-solid neighbours subtract.
     */
    public static boolean isHemmedByTaint(Level level, BlockPos pos) {
        int count = 0;
        for (Direction dir : Direction.values()) {
            BlockPos adjacent = pos.relative(dir);
            BlockState adjacentState = level.getBlockState(adjacent);
            if (adjacentState.getBlock() instanceof ITaintBlock) {
                count++;
            } else if (level.isEmptyBlock(adjacent)) {
                count--;
            } else if (adjacentState.getFluidState().isEmpty()
                    && !adjacentState.isFaceSturdy(level, adjacent, dir.getOpposite())) {
                count--;
            }
        }
        return count > 0;
    }
}
