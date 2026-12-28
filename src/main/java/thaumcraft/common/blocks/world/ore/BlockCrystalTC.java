package thaumcraft.common.blocks.world.ore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModItems;

import java.util.ArrayList;
import java.util.List;

/**
 * Crystal cluster blocks that grow on stone surfaces.
 * They interact with the aura - growing when vis is high, shrinking when low.
 */
public class BlockCrystalTC extends Block {

    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 3);
    public static final IntegerProperty GENERATION = IntegerProperty.create("generation", 1, 4);
    /** Direction the cluster grows toward, away from the supporting block. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final VoxelShape SHAPE_CEILING = Block.box(2.0, 8.0, 2.0, 14.0, 16.0, 14.0);
    private static final VoxelShape SHAPE_FLOOR = Block.box(2.0, 0.0, 2.0, 14.0, 8.0, 14.0);
    private static final VoxelShape SHAPE_NORTH_WALL = Block.box(2.0, 2.0, 8.0, 14.0, 14.0, 16.0);
    private static final VoxelShape SHAPE_SOUTH_WALL = Block.box(2.0, 2.0, 0.0, 14.0, 14.0, 8.0);
    private static final VoxelShape SHAPE_WEST_WALL = Block.box(8.0, 2.0, 2.0, 16.0, 14.0, 14.0);
    private static final VoxelShape SHAPE_EAST_WALL = Block.box(0.0, 2.0, 2.0, 8.0, 14.0, 14.0);

    private final Aspect aspect;

    public BlockCrystalTC(Aspect aspect) {
        super(BlockBehaviour.Properties.of()
                .mapColor(getColorForAspect(aspect))
                .strength(0.25f)
                .sound(SoundType.GLASS)
                .lightLevel(state -> 1)
                .noOcclusion()
                .noCollission()
                .randomTicks());
        this.aspect = aspect;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SIZE, 0)
                .setValue(GENERATION, 1)
                .setValue(FACING, Direction.UP));
    }

    private static MapColor getColorForAspect(Aspect aspect) {
        if (aspect == Aspect.AIR) return MapColor.COLOR_YELLOW;
        if (aspect == Aspect.FIRE) return MapColor.COLOR_RED;
        if (aspect == Aspect.WATER) return MapColor.COLOR_BLUE;
        if (aspect == Aspect.EARTH) return MapColor.COLOR_GREEN;
        if (aspect == Aspect.ORDER) return MapColor.QUARTZ;
        if (aspect == Aspect.ENTROPY) return MapColor.COLOR_GRAY;
        if (aspect == Aspect.FLUX) return MapColor.COLOR_PURPLE;
        return MapColor.QUARTZ;
    }

    public Aspect getAspect() {
        return aspect;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIZE, GENERATION, FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> SHAPE_CEILING;
            case UP -> SHAPE_FLOOR;
            case NORTH -> SHAPE_SOUTH_WALL;
            case SOUTH -> SHAPE_NORTH_WALL;
            case WEST -> SHAPE_EAST_WALL;
            case EAST -> SHAPE_WEST_WALL;
        };
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        BlockState placed = this.defaultBlockState().setValue(FACING, clicked);
        if (canSurvive(placed, context.getLevel(), context.getClickedPos())) {
            return placed;
        }
        for (Direction direction : context.getNearestLookingDirections()) {
            BlockState candidate = this.defaultBlockState().setValue(FACING, direction.getOpposite());
            if (canSurvive(candidate, context.getLevel(), context.getClickedPos())) {
                return candidate;
            }
        }
        Direction fallback = findFacing(context.getLevel(), context.getClickedPos(), context.getLevel().getRandom());
        return fallback == null ? null : this.defaultBlockState().setValue(FACING, fallback);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return hasSupport(level, pos, state.getValue(FACING));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                   LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (canSurvive(state, level, pos)) {
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        }
        Direction replacement = findFacing(level, pos, level.getRandom());
        if (replacement != null) {
            return state.setValue(FACING, replacement);
        }
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /**
     * Choose a facing whose opposite neighbour is a sturdy stone support.
     * Returns {@code null} when the crystal would float unattached.
     */
    public static Direction findFacing(LevelReader level, BlockPos pos, RandomSource random) {
        List<Direction> options = new ArrayList<>();
        for (Direction supportDir : Direction.values()) {
            Direction facing = supportDir.getOpposite();
            if (hasSupport(level, pos, facing)) {
                options.add(facing);
            }
        }
        if (options.isEmpty()) {
            return null;
        }
        return options.get(random.nextInt(options.size()));
    }

    public static boolean hasSupport(LevelReader level, BlockPos pos, Direction facing) {
        BlockPos supportPos = pos.relative(facing.getOpposite());
        BlockState support = level.getBlockState(supportPos);
        return isValidSupport(support, level, supportPos, facing);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int generation = state.getValue(GENERATION);
        if (random.nextInt(3 + generation) != 0) {
            return;
        }

        int threshold = 10;
        int growth = state.getValue(SIZE);

        if (aspect != Aspect.FLUX) {
            // Normal crystal - interacts with vis
            float vis = AuraHelper.getVis(level, pos);
            int auraBase = AuraHelper.getAuraBase(level, pos);

            if (vis <= threshold) {
                // Low vis - crystal shrinks
                if (growth > 0) {
                    level.setBlock(pos, state.setValue(SIZE, growth - 1), 3);
                    AuraHelper.addVis(level, pos, threshold);
                } else if (isTouchingOtherCrystal(level, pos)) {
                    level.removeBlock(pos, false);
                    AuraHelper.addVis(level, pos, threshold);
                }
            } else if (vis > auraBase + threshold) {
                // High vis - crystal grows or spreads
                long maxGrowth = 5 - generation + (pos.asLong() % 3);
                if (growth < 3 && growth < maxGrowth) {
                    if (AuraHelper.drainVis(level, pos, threshold, false) > 0) {
                        level.setBlock(pos, state.setValue(SIZE, growth + 1), 3);
                    }
                } else if (generation < 4) {
                    BlockPos spreadPos = findSpreadPosition(level, pos, random);
                    if (spreadPos != null && AuraHelper.drainVis(level, pos, threshold, false) > 0) {
                        int newGen = random.nextInt(6) == 0 ? generation : generation + 1;
                        Direction facing = findFacing(level, spreadPos, random);
                        if (facing != null) {
                            level.setBlock(spreadPos, this.defaultBlockState()
                                    .setValue(GENERATION, Math.min(4, newGen))
                                    .setValue(FACING, facing), 3);
                        }
                    }
                }
            }
        } else {
            // Flux crystal - interacts with flux
            float flux = AuraHelper.getFlux(level, pos);
            int auraBase = AuraHelper.getAuraBase(level, pos);

            if (flux <= threshold) {
                if (growth > 0) {
                    level.setBlock(pos, state.setValue(SIZE, growth - 1), 3);
                    AuraHelper.polluteAura(level, pos, threshold, false);
                } else if (isTouchingOtherCrystal(level, pos)) {
                    level.removeBlock(pos, false);
                    AuraHelper.polluteAura(level, pos, threshold, false);
                }
            } else if (flux > auraBase + threshold) {
                long maxGrowth = 5 - generation + (pos.asLong() % 3);
                if (growth < 3 && growth < maxGrowth) {
                    if (AuraHelper.drainFlux(level, pos, threshold, false) > 0) {
                        level.setBlock(pos, state.setValue(SIZE, growth + 1), 3);
                    }
                } else if (generation < 4) {
                    BlockPos spreadPos = findSpreadPosition(level, pos, random);
                    if (spreadPos != null && AuraHelper.drainFlux(level, pos, threshold, false) > 0) {
                        int newGen = random.nextInt(6) == 0 ? generation : generation + 1;
                        Direction facing = findFacing(level, spreadPos, random);
                        if (facing != null) {
                            level.setBlock(spreadPos, this.defaultBlockState()
                                    .setValue(GENERATION, Math.min(4, newGen))
                                    .setValue(FACING, facing), 3);
                        }
                    }
                }
            }
        }
    }

    private boolean isTouchingStone(LevelReader level, BlockPos pos) {
        return findFacing(level, pos, RandomSource.create()) != null;
    }

    public static boolean isValidSupport(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return state.isFaceSturdy(level, pos, face) && isStoneSupport(state);
    }

    public static boolean isStoneSupport(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.ANDESITE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.MOSSY_COBBLESTONE);
    }

    private boolean isTouchingOtherCrystal(LevelReader level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockState neighborState = level.getBlockState(pos.relative(dir));
            if (neighborState.getBlock() == this) {
                return true;
            }
        }
        return false;
    }

    private BlockPos findSpreadPosition(Level level, BlockPos pos, RandomSource random) {
        int x = pos.getX() + random.nextInt(3) - 1;
        int y = pos.getY() + random.nextInt(3) - 1;
        int z = pos.getZ() + random.nextInt(3) - 1;
        BlockPos targetPos = new BlockPos(x, y, z);

        if (targetPos.equals(pos)) {
            return null;
        }

        BlockState targetState = level.getBlockState(targetPos);
        if ((level.isEmptyBlock(targetPos) || targetState.canBeReplaced()) &&
            random.nextInt(16) == 0 &&
            isTouchingStone(level, targetPos)) {
            return targetPos;
        }

        return null;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = new ArrayList<>();
        
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        boolean silkTouch = tool != null && thaumcraft.common.lib.utils.EnchantmentLookup.itemLevel(tool, Enchantments.SILK_TOUCH) > 0;
        
        if (silkTouch) {
            // Silk touch - drop the block itself
            drops.add(new ItemStack(this));
        } else {
            // Normal drop - vis crystals based on block's aspect
            int fortune = tool != null ? thaumcraft.common.lib.utils.EnchantmentLookup.itemLevel(tool, Enchantments.FORTUNE) : 0;
            int baseCount = 1 + state.getValue(SIZE);
            int count = baseCount + (fortune > 0 ? builder.getLevel().random.nextInt(fortune + 1) : 0);
            
            // Get the correct vis crystal item for this aspect
            Item crystalItem = getCrystalItemForAspect(aspect);
            if (crystalItem != null) {
                drops.add(new ItemStack(crystalItem, count));
            }
        }
        
        return drops;
    }
    
    /**
     * Get the vis crystal item that corresponds to this block's aspect.
     */
    private static Item getCrystalItemForAspect(Aspect aspect) {
        if (aspect == Aspect.AIR) return ModItems.VIS_CRYSTAL_AIR.get();
        if (aspect == Aspect.FIRE) return ModItems.VIS_CRYSTAL_FIRE.get();
        if (aspect == Aspect.WATER) return ModItems.VIS_CRYSTAL_WATER.get();
        if (aspect == Aspect.EARTH) return ModItems.VIS_CRYSTAL_EARTH.get();
        if (aspect == Aspect.ORDER) return ModItems.VIS_CRYSTAL_ORDER.get();
        if (aspect == Aspect.ENTROPY) return ModItems.VIS_CRYSTAL_ENTROPY.get();
        // Flux crystals don't drop vis crystals - they might drop flux_crystal item
        if (aspect == Aspect.FLUX) return ModItems.FLUX_CRYSTAL.get();
        return null;
    }
}
