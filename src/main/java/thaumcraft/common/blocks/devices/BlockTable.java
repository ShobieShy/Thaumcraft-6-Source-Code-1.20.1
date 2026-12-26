package thaumcraft.common.blocks.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import thaumcraft.api.items.IScribeTools;
import thaumcraft.common.blocks.BlockTC;
import thaumcraft.common.blocks.crafting.BlockResearchTable;
import thaumcraft.common.tiles.crafting.TileResearchTable;
import thaumcraft.init.ModBlocks;

/**
 * Table blocks for crafting stations and decoration.
 */
public class BlockTable extends BlockTC {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0.0, 12.0, 0.0, 16.0, 16.0, 16.0),  // Table top
            Block.box(1.0, 0.0, 1.0, 4.0, 12.0, 4.0),     // Leg 1
            Block.box(12.0, 0.0, 1.0, 15.0, 12.0, 4.0),   // Leg 2
            Block.box(1.0, 0.0, 12.0, 4.0, 12.0, 15.0),   // Leg 3
            Block.box(12.0, 0.0, 12.0, 15.0, 12.0, 15.0)  // Leg 4
    );

    public BlockTable(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /**
     * Right-clicking a wooden table with Scribing Tools converts it into a Research Table.
     * Matches original TC6 {@code BlockTable.onBlockActivated}.
     */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (this != ModBlocks.TABLE_WOOD.get() || !(held.getItem() instanceof IScribeTools)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BlockState researchState = ModBlocks.RESEARCH_TABLE.get().defaultBlockState()
                .setValue(BlockResearchTable.FACING, player.getDirection());
        level.setBlock(pos, researchState, 3);

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof TileResearchTable tile) {
            tile.setItem(TileResearchTable.SLOT_SCRIBING_TOOLS, held.copy());
            tile.setChanged();
        }

        player.setItemInHand(hand, ItemStack.EMPTY);
        player.getInventory().setChanged();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(
                player, new ItemStack(ModBlocks.RESEARCH_TABLE.get()), null));
        return InteractionResult.CONSUME;
    }

    /**
     * Creates a wooden table.
     */
    public static BlockTable createWooden() {
        return new BlockTable(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.0f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    /**
     * Creates a stone table.
     */
    public static BlockTable createStone() {
        return new BlockTable(BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(2.5f)
                .sound(SoundType.STONE)
                .noOcclusion()
                .requiresCorrectToolForDrops());
    }
}
