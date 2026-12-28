package thaumcraft.common.blocks.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.blocks.ILabelable;
import thaumcraft.common.tiles.essentia.TileEssentiaReservoir;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

import javax.annotation.Nullable;

/**
 * Essentia Reservoir - A large tank for storing essentia.
 * 
 * Stores 500 units of essentia (double a normal jar).
 * Can connect to tubes from any side.
 * Adjacent reservoirs will balance their contents.
 */
public class BlockEssentiaReservoir extends Block implements EntityBlock, ILabelable {

    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public BlockEssentiaReservoir() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.0f)
                .sound(SoundType.METAL)
                .noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof TileEssentiaReservoir reservoir) {
            ItemStack held = player.getItemInHand(hand);
            Direction side = hit.getDirection();

            if (player.isShiftKeyDown() && reservoir.getAspectFilter() != null
                    && side.ordinal() == reservoir.getFacing()) {
                if (!level.isClientSide) {
                    reservoir.setAspectFilter(null);
                    Containers.dropItemStack(level,
                            pos.getX() + 0.5 + side.getStepX() / 3.0,
                            pos.getY() + 0.5,
                            pos.getZ() + 0.5 + side.getStepZ() / 3.0,
                            new ItemStack(ModItems.LABEL_BLANK.get()));
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }

            if (player.isShiftKeyDown() && held.isEmpty()) {
                if (!level.isClientSide) {
                    if (reservoir.getAmount() > 0) {
                        AuraHelper.polluteAura(level, pos, reservoir.getAmount(), true);
                        reservoir.takeFromContainer(reservoir.getAspect(), reservoir.getAmount());
                    }
                    level.playSound(null, pos, ModSounds.JAR.get(), SoundSource.BLOCKS, 0.4f, 1.0f);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    public boolean applyLabel(Player player, BlockPos pos, Direction side, ItemStack labelStack) {
        if (!(player.level().getBlockEntity(pos) instanceof TileEssentiaReservoir reservoir)
                || reservoir.getAspectFilter() != null) {
            return false;
        }
        Aspect labelAspect = BlockJar.readLabelAspect(labelStack);
        if (reservoir.getAmount() == 0 && labelAspect == null) {
            return false;
        }
        if (reservoir.getAmount() == 0 && labelAspect != null) {
            reservoir.setAspects(new AspectList().add(labelAspect, 0));
        }
        Aspect filter = reservoir.getAspect() != null ? reservoir.getAspect() : labelAspect;
        if (filter == null) {
            return false;
        }
        reservoir.setAspectFilter(filter);
        reservoir.setFacing(side.ordinal());
        player.level().playSound(null, pos, ModSounds.JAR.get(), SoundSource.BLOCKS, 0.4f, 1.0f);
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (!level.isClientSide && blockEntity instanceof TileEssentiaReservoir reservoir
                    && reservoir.getAmount() > 0) {
                AuraHelper.polluteAura(level, pos, reservoir.getAmount(), true);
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
        if (blockEntity instanceof TileEssentiaReservoir reservoir) {
            float ratio = reservoir.getAmount() / (float) TileEssentiaReservoir.CAPACITY;
            return Mth.floor(ratio * 14.0f) + (reservoir.getAmount() > 0 ? 1 : 0);
        }
        return 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileEssentiaReservoir(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.ESSENTIA_RESERVOIR.get() ?
                (lvl, pos, st, te) -> TileEssentiaReservoir.serverTick(lvl, pos, st, (TileEssentiaReservoir) te) : null;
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
