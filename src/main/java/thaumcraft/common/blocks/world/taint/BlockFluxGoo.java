package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.lib.utils.DistHelper;
import thaumcraft.common.entities.monster.EntityThaumicSlime;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEffects;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/**
 * Finite flux goo. Behaves like the 1.12 {@code BlockFluidFinite} goo: it flows
 * downward, spreads sideways, slows entities, feeds thaumic slimes, evaporates
 * into flux or taint fibre, and can displace taint fibre.
 *
 * A registered FluidType is not available in this stream, so the goo stays a
 * block with a {@code level} property and reports an empty {@link FluidState}.
 */
public class BlockFluxGoo extends Block implements ITaintBlock {

    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 7);
    private static final int TICK_DELAY = 30;
    private static final int MAX_QUANTA = 8;

    protected static final VoxelShape[] SHAPES = new VoxelShape[] {
            Block.box(0, 0, 0, 16, 2, 16),
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(0, 0, 0, 16, 6, 16),
            Block.box(0, 0, 0, 16, 8, 16),
            Block.box(0, 0, 0, 16, 10, 16),
            Block.box(0, 0, 0, 16, 12, 16),
            Block.box(0, 0, 0, 16, 14, 16),
            Block.box(0, 0, 0, 16, 16, 16)
    };

    public BlockFluxGoo() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(100.0f)
                .noOcclusion()
                .noLootTable()
                .pushReaction(PushReaction.DESTROY)
                .randomTicks()
                .noCollission()
                .sound(ModSounds.GORE_TYPE)
                .isViewBlocking((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false));
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 7));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        // Flux goo is fluid-like, but no FluxGoo fluid is registered in this port yet.
        return Fluids.EMPTY.defaultFluidState();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LEVEL)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        int gooLevel = state.getValue(LEVEL);

        if (entity instanceof EntityThaumicSlime slime) {
            if (!level.isClientSide && slime.getSize() < gooLevel && level.random.nextBoolean()) {
                slime.setSize(slime.getSize() + 1, true);
                if (gooLevel > 1) {
                    level.setBlock(pos, state.setValue(LEVEL, gooLevel - 1), 2);
                } else {
                    level.removeBlock(pos, false);
                }
            }
            return;
        }

        float quanta = (gooLevel + 1) / (float) MAX_QUANTA;
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * (1.0f - quanta), motion.y, motion.z * (1.0f - quanta));

        if (!level.isClientSide && entity instanceof LivingEntity living) {
            MobEffectInstance effect = new MobEffectInstance(
                    ModEffects.VIS_EXHAUST.get(),
                    600,
                    gooLevel / 3,
                    true,
                    true);
            living.addEffect(effect);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int gooLevel = state.getValue(LEVEL);
        if (random.nextInt(44) <= gooLevel) {
            float bx = pos.getX() + random.nextFloat();
            float by = pos.getY() + 0.125f * gooLevel;
            float bz = pos.getZ() + random.nextFloat();
            float scale = random.nextFloat() * 0.3f + 0.2f;
            DistHelper.runWhenClient(() ->
                    thaumcraft.client.fx.ClientFxHooks.slimyBubble(bx, by, bz, scale, 1.0f, 0.0f, 0.5f));
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int gooLevel = state.getValue(LEVEL);

        if (gooLevel >= 2 && gooLevel < 6 && level.isEmptyBlock(pos.above()) && random.nextInt(50) == 0) {
            spawnSlime(level, pos, 1);
            return;
        }
        if (gooLevel >= 6 && level.isEmptyBlock(pos.above()) && random.nextInt(50) == 0) {
            spawnSlime(level, pos, 2);
            return;
        }

        if (random.nextInt(4) == 0) {
            if (gooLevel == 0) {
                if (random.nextBoolean()) {
                    AuraHelper.polluteAura(level, pos, 1.0f, true);
                    level.removeBlock(pos, false);
                } else {
                    Block fibre = ModBlocks.TAINT_FIBRE.get();
                    BlockState fibreState = fibre instanceof BlockTaintFibre taintFibre
                            ? taintFibre.stateForPlacement(level, pos)
                            : fibre.defaultBlockState();
                    level.setBlock(pos, fibreState, 3);
                }
            } else {
                level.setBlock(pos, state.setValue(LEVEL, gooLevel - 1), 2);
                AuraHelper.polluteAura(level, pos, 1.0f, true);
            }
            return;
        }

        tickFlow(level, pos, state);
    }

    private void spawnSlime(ServerLevel level, BlockPos pos, int size) {
        level.removeBlock(pos, false);
        EntityThaumicSlime slime = new EntityThaumicSlime(ModEntities.THAUMIC_SLIME.get(), level);
        slime.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0f, 0.0f);
        slime.setSize(size, true);
        level.addFreshEntity(slime);
        level.playSound(null, pos, ModSounds.GORE.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, TICK_DELAY);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        level.scheduleTick(pos, this, TICK_DELAY);
        return state;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tickFlow(level, pos, state);
    }

    private void tickFlow(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.is(this)) {
            return;
        }
        int quanta = state.getValue(LEVEL) + 1;
        BlockPos below = pos.below();
        if (tryFlowInto(level, pos, below, quanta, true)) {
            return;
        }

        if (quanta <= 1) {
            return;
        }

        int flowCount = 0;
        int[] flows = new int[4];
        Direction[] horizontals = new Direction[] { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };
        for (int i = 0; i < 4; i++) {
            flows[i] = getFlow(level, pos.relative(horizontals[i]), quanta);
            if (flows[i] >= 0) {
                flowCount++;
            }
        }
        if (flowCount == 0) {
            return;
        }

        int total = quanta;
        for (int flow : flows) {
            if (flow >= 0) {
                total += flow;
            }
        }
        int perSide = total / (flowCount + 1);
        int remainder = total % (flowCount + 1);
        if (perSide <= 0) {
            return;
        }

        int selfQuanta = perSide + remainder;
        setQuanta(level, pos, selfQuanta);
        for (int i = 0; i < 4; i++) {
            if (flows[i] >= 0) {
                setQuanta(level, pos.relative(horizontals[i]), perSide);
            }
        }
    }

    private int getFlow(ServerLevel level, BlockPos pos, int sourceQuanta) {
        if (!canDisplace(level, pos) && !level.getBlockState(pos).is(this)) {
            return -1;
        }
        int neighbor = level.getBlockState(pos).is(this) ? level.getBlockState(pos).getValue(LEVEL) + 1 : 0;
        return neighbor < sourceQuanta - 1 ? neighbor : -1;
    }

    private boolean tryFlowInto(ServerLevel level, BlockPos from, BlockPos to, int quanta, boolean downward) {
        BlockState dest = level.getBlockState(to);
        if (dest.is(this)) {
            int destQuanta = dest.getValue(LEVEL) + 1;
            if (destQuanta >= MAX_QUANTA) {
                return false;
            }
            int moved = Math.min(quanta, MAX_QUANTA - destQuanta);
            setQuanta(level, to, destQuanta + moved);
            setQuanta(level, from, quanta - moved);
            return moved > 0;
        }
        if (canDisplace(level, to) || (downward && dest.getBlock() instanceof BlockTaintFibre)) {
            setQuanta(level, to, quanta);
            level.removeBlock(from, false);
            return true;
        }
        return false;
    }

    private boolean canDisplace(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof BlockTaintFibre) {
            return true;
        }
        return state.canBeReplaced() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof ITaintBlock);
    }

    private void setQuanta(ServerLevel level, BlockPos pos, int quanta) {
        if (quanta <= 0) {
            if (level.getBlockState(pos).is(this)) {
                level.removeBlock(pos, false);
            }
            return;
        }
        int levelValue = Math.min(MAX_QUANTA, quanta) - 1;
        BlockState next = defaultBlockState().setValue(LEVEL, levelValue);
        level.setBlock(pos, next, 3);
        level.scheduleTick(pos, this, TICK_DELAY);
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return state.getValue(LEVEL) < 4;
    }

    public static BlockState withLevel(Block block, int level) {
        return block.defaultBlockState().setValue(LEVEL, Math.min(7, Math.max(0, level)));
    }
}
