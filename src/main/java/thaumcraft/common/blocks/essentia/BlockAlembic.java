package thaumcraft.common.blocks.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.blocks.ILabelable;
import thaumcraft.common.items.consumables.ItemPhial;
import thaumcraft.common.tiles.essentia.TileAlembic;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

import javax.annotation.Nullable;

/**
 * Alembic for distilling essentia from items in a crucible.
 * Placed on top of or adjacent to a crucible to collect essentia.
 * Can be labeled to filter specific aspects.
 */
public class BlockAlembic extends Block implements EntityBlock, ILabelable {

    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public BlockAlembic() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(1.0f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof TileAlembic alembic)) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);
        Direction side = hit.getDirection();

        if (player.isShiftKeyDown() && alembic.aspectFilter != null && side.ordinal() == alembic.facing) {
            if (!level.isClientSide) {
                alembic.setAspectFilter(null);
                alembic.setFacing(Direction.DOWN.ordinal());
                Containers.dropItemStack(level,
                        pos.getX() + 0.5 + side.getStepX() / 3.0,
                        pos.getY() + 0.5,
                        pos.getZ() + 0.5 + side.getStepZ() / 3.0,
                        new ItemStack(ModItems.LABEL_BLANK.get()));
            } else {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0f, 1.0f, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (held.getItem() instanceof ItemPhial phial && !phial.isFilled()
                && alembic.amount >= ItemPhial.PHIAL_CAPACITY && alembic.aspect != null) {
            if (!level.isClientSide && alembic.takeFromContainer(alembic.aspect, ItemPhial.PHIAL_CAPACITY)) {
                held.shrink(1);
                ItemStack filled = ItemPhial.makeFilledPhial(alembic.aspect);
                if (!player.getInventory().add(filled)) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, filled));
                }
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.25f, 1.0f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (player.isShiftKeyDown() && held.isEmpty()
                && (alembic.aspectFilter == null || side.ordinal() != alembic.facing)) {
            if (!level.isClientSide) {
                if (alembic.amount > 0) {
                    AuraHelper.polluteAura(level, pos, alembic.amount, true);
                }
                alembic.aspect = null;
                alembic.amount = 0;
                alembic.markDirtyAndSync();
            } else {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        ModSounds.JAR.get(), SoundSource.BLOCKS, 0.4f, 1.0f, false);
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.5f,
                        1.0f + (level.random.nextFloat() - level.random.nextFloat()) * 0.3f, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override
    public boolean applyLabel(Player player, BlockPos pos, Direction side, ItemStack labelStack) {
        if (side.ordinal() <= 1) {
            return false;
        }
        if (!(player.level().getBlockEntity(pos) instanceof TileAlembic alembic) || alembic.aspectFilter != null) {
            return false;
        }
        Aspect labelAspect = BlockJar.readLabelAspect(labelStack);
        if (alembic.amount == 0 && labelAspect == null) {
            return false;
        }
        Aspect aspect = alembic.amount > 0 ? alembic.aspect : labelAspect;
        if (aspect == null) {
            return false;
        }
        if (alembic.amount == 0) {
            alembic.aspect = aspect;
        }
        alembic.aspectFilter = aspect;
        alembic.setFacing(side.ordinal());
        alembic.markDirtyAndSync();
        player.level().playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0f, 1.0f);
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (!level.isClientSide && blockEntity instanceof TileAlembic alembic && alembic.amount > 0) {
                AuraHelper.polluteAura(level, pos, alembic.amount, true);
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
        if (blockEntity instanceof TileAlembic alembic) {
            float ratio = alembic.amount / (float) TileAlembic.MAX_AMOUNT;
            return Mth.floor(ratio * 14.0f) + (alembic.amount > 0 ? 1 : 0);
        }
        return 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileAlembic(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return null;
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
