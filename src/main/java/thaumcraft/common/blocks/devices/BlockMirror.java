package thaumcraft.common.blocks.devices;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.tiles.devices.TileMirror;
import thaumcraft.common.tiles.devices.TileMirrorEssentia;
import thaumcraft.init.ModBlockEntities;

import javax.annotation.Nullable;

/**
 * Magic mirror block for item and essentia transport.
 * Item mirrors teleport dropped items; essentia mirrors proxy remote essentia sources.
 */
public class BlockMirror extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");

    private static final VoxelShape SHAPE_NORTH = Block.box(2.0, 2.0, 0.0, 14.0, 14.0, 4.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(2.0, 2.0, 12.0, 14.0, 14.0, 16.0);
    private static final VoxelShape SHAPE_EAST = Block.box(12.0, 2.0, 2.0, 16.0, 14.0, 14.0);
    private static final VoxelShape SHAPE_WEST = Block.box(0.0, 2.0, 2.0, 4.0, 14.0, 14.0);

    public enum MirrorType {
        ITEM,
        ESSENTIA,
        HAND
    }

    private final MirrorType mirrorType;

    public BlockMirror(MirrorType type) {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.0f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .lightLevel(state -> state.getValue(LINKED) ? 7 : 0));
        this.mirrorType = type;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LINKED, false));
    }

    public MirrorType getMirrorType() {
        return mirrorType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LINKED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LINKED, false);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() != this.asItem()) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (mirrorType == MirrorType.ITEM && blockEntity instanceof TileMirror mirror) {
            if (mirror.isLinkValid()) {
                player.displayClientMessage(Component.literal("That mirror is already linked to a valid destination."), true);
                return InteractionResult.CONSUME;
            }
            giveLinkedMirror(player, hand, held, pos, level);
            return InteractionResult.CONSUME;
        }
        if (mirrorType == MirrorType.ESSENTIA && blockEntity instanceof TileMirrorEssentia mirror) {
            if (mirror.isLinkValid()) {
                player.displayClientMessage(Component.literal("That mirror is already linked to a valid destination."), true);
                return InteractionResult.CONSUME;
            }
            giveLinkedMirror(player, hand, held, pos, level);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private void giveLinkedMirror(Player player, InteractionHand hand, ItemStack held, BlockPos pos, Level level) {
        ItemStack linked = held.copy();
        linked.setCount(1);
        CompoundTag tag = ItemStackData.getOrCreateTag(linked);
        tag.putInt("linkX", pos.getX());
        tag.putInt("linkY", pos.getY());
        tag.putInt("linkZ", pos.getZ());
        tag.putString("linkDim", level.dimension().location().toString());

        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        if (!player.getInventory().add(linked)) {
            player.drop(linked, false);
        }
        player.inventoryMenu.broadcastChanges();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !ItemStackData.hasTag(stack)) {
            return;
        }
        CompoundTag tag = ItemStackData.getTag(stack);
        if (tag == null || !tag.contains("linkX")) {
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        ResourceKey<Level> dimension = readLinkDimension(tag, level);
        if (blockEntity instanceof TileMirror mirror) {
            mirror.linkX = tag.getInt("linkX");
            mirror.linkY = tag.getInt("linkY");
            mirror.linkZ = tag.getInt("linkZ");
            mirror.linkDimension = dimension;
            mirror.restoreLink();
            if (mirror.linked) {
                level.setBlock(pos, state.setValue(LINKED, true), 3);
            }
        } else if (blockEntity instanceof TileMirrorEssentia mirror) {
            mirror.linkX = tag.getInt("linkX");
            mirror.linkY = tag.getInt("linkY");
            mirror.linkZ = tag.getInt("linkZ");
            mirror.linkDimension = dimension;
            mirror.restoreLink();
            if (mirror.linked) {
                level.setBlock(pos, state.setValue(LINKED, true), 3);
            }
        }
    }

    private static ResourceKey<Level> readLinkDimension(CompoundTag tag, Level level) {
        if (tag.contains("linkDim") && tag.getTagType("linkDim") == CompoundTag.TAG_STRING) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("linkDim"));
            if (id != null) {
                return ResourceKey.create(Registries.DIMENSION, id);
            }
        }
        return level.dimension();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || mirrorType != MirrorType.ITEM) {
            return;
        }
        if (entity instanceof ItemEntity itemEntity && itemEntity.isAlive()) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof TileMirror mirror) {
                mirror.transport(itemEntity);
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof TileMirror mirror) {
                mirror.invalidateLink();
            } else if (blockEntity instanceof TileMirrorEssentia mirror) {
                mirror.invalidateLink();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (mirrorType) {
            case ITEM -> new TileMirror(pos, state);
            case ESSENTIA, HAND -> new TileMirrorEssentia(pos, state);
        };
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        if (mirrorType == MirrorType.ITEM && type == ModBlockEntities.MIRROR_ITEM.get()) {
            return (lvl, pos, st, be) -> TileMirror.serverTick(lvl, pos, st, (TileMirror) be);
        }
        if (mirrorType != MirrorType.ITEM && type == ModBlockEntities.MIRROR_ESSENTIA.get()) {
            return (lvl, pos, st, be) -> TileMirrorEssentia.serverTick(lvl, pos, st, (TileMirrorEssentia) be);
        }
        return null;
    }

    public static BlockMirror createItem() {
        return new BlockMirror(MirrorType.ITEM);
    }

    /**
     * Essentia mirror factory. The registered block still calls {@code createPlayer}
     * from shared init, so that alias remains.
     */
    public static BlockMirror createEssentia() {
        return new BlockMirror(MirrorType.ESSENTIA);
    }

    public static BlockMirror createPlayer() {
        return createEssentia();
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
