package thaumcraft.common.blocks.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.blocks.crafting.BlockGolemBuilder;
import thaumcraft.common.blocks.devices.BlockInfernalFurnace;
import thaumcraft.init.ModBlocks;

import java.util.List;

/**
 * Invisible stand-in blocks used by formed multiblocks.
 * Original 1.12 Thaumcraft replaced furnace and golem-press components with
 * these placeholders so the structure rendered as one device and broke as one.
 */
public class BlockPlaceholder extends Block {

    public enum Kind {
        NETHERBRICK,
        OBSIDIAN,
        BARS,
        ANVIL,
        CAULDRON,
        TABLE
    }

    private final Kind kind;

    public BlockPlaceholder(Kind kind) {
        super(propertiesFor(kind));
        this.kind = kind;
    }

    private static BlockBehaviour.Properties propertiesFor(Kind kind) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(kind == Kind.OBSIDIAN ? MapColor.COLOR_BLACK : MapColor.NETHER)
                .strength(2.5f, 10.0f)
                .sound(kind == Kind.OBSIDIAN ? SoundType.STONE : SoundType.NETHER_BRICKS)
                .noOcclusion()
                .noLootTable();
        if (kind == Kind.CAULDRON) {
            props = props.lightLevel(state -> 13);
        }
        return props;
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            case BARS -> Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);
            case CAULDRON -> Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
            case TABLE -> Shapes.or(
                    Block.box(0.0, 12.0, 0.0, 16.0, 16.0, 16.0),
                    Block.box(1.0, 0.0, 1.0, 4.0, 12.0, 4.0),
                    Block.box(12.0, 0.0, 1.0, 15.0, 12.0, 4.0),
                    Block.box(1.0, 0.0, 12.0, 4.0, 12.0, 15.0),
                    Block.box(12.0, 0.0, 12.0, 15.0, 12.0, 15.0));
            default -> Shapes.block();
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack drop = switch (kind) {
            case NETHERBRICK -> new ItemStack(Blocks.NETHER_BRICKS);
            case OBSIDIAN -> new ItemStack(Blocks.OBSIDIAN);
            case BARS -> new ItemStack(Blocks.IRON_BARS);
            case ANVIL -> new ItemStack(Blocks.ANVIL);
            case CAULDRON -> new ItemStack(Blocks.CAULDRON);
            case TABLE -> new ItemStack(ModBlocks.TABLE_STONE.get());
        };
        return List.of(drop);
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (kind != Kind.NETHERBRICK && kind != Kind.OBSIDIAN) {
            BlockPos builder = findNearby(level, pos, ModBlocks.GOLEM_BUILDER.get());
            if (builder != null) {
                return level.getBlockState(builder).use(level, player, hand,
                        hit.withPosition(builder));
            }
        } else {
            BlockPos furnace = findNearby(level, pos, ModBlocks.INFERNAL_FURNACE.get());
            if (furnace != null) {
                return level.getBlockState(furnace).use(level, player, hand,
                        hit.withPosition(furnace));
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (kind == Kind.NETHERBRICK || kind == Kind.OBSIDIAN) {
                BlockPos furnace = findNearby(level, pos, ModBlocks.INFERNAL_FURNACE.get());
                if (furnace != null) {
                    BlockInfernalFurnace.destroyFurnace(level, furnace, level.getBlockState(furnace), pos);
                }
            } else if (!BlockGolemBuilder.ignore) {
                BlockPos builder = findNearby(level, pos, ModBlocks.GOLEM_BUILDER.get());
                if (builder != null) {
                    BlockGolemBuilder.destroy(level, builder, level.getBlockState(builder), pos);
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    private static BlockPos findNearby(Level level, BlockPos pos, Block target) {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos check = pos.offset(x, y, z);
                    if (level.getBlockState(check).is(target)) {
                        return check;
                    }
                }
            }
        }
        return null;
    }

    public static BlockPlaceholder netherbrick() {
        return new BlockPlaceholder(Kind.NETHERBRICK);
    }

    public static BlockPlaceholder obsidian() {
        return new BlockPlaceholder(Kind.OBSIDIAN);
    }

    public static BlockPlaceholder bars() {
        return new BlockPlaceholder(Kind.BARS);
    }

    public static BlockPlaceholder anvil() {
        return new BlockPlaceholder(Kind.ANVIL);
    }

    public static BlockPlaceholder cauldron() {
        return new BlockPlaceholder(Kind.CAULDRON);
    }

    public static BlockPlaceholder table() {
        return new BlockPlaceholder(Kind.TABLE);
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
