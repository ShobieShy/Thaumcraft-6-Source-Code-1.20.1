package thaumcraft.common.blocks.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.casters.IInteractWithCaster;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;
import thaumcraft.init.ModBlockEntities;

import javax.annotation.Nullable;

/**
 * The infusion altar's central matrix block.
 * This is the heart of the infusion crafting system.
 * Renders invisibly - actual visuals are handled by the tile entity renderer.
 */
public class BlockInfusionMatrix extends Block implements EntityBlock, IInteractWithCaster {

    private static final VoxelShape SHAPE = Block.box(4.0, 4.0, 4.0, 12.0, 12.0, 12.0);

    public BlockInfusionMatrix() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(5.0f, 100.0f)
                .sound(SoundType.STONE)
                .noOcclusion()
                .noCollission()
                .lightLevel(state -> 5));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // Matrix is rendered by tile entity special renderer
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean onCasterRightClick(Level level, ItemStack casterStack, Player player,
                                      BlockPos pos, Direction side, InteractionHand hand) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof TileInfusionMatrix matrix) {
            return matrix.onCasterRightClick(player);
        }
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileInfusionMatrix(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.INFUSION_MATRIX.get()) {
            return null;
        }
        if (level.isClientSide) {
            return (lvl, pos, st, te) -> TileInfusionMatrix.clientTick(lvl, pos, st, (TileInfusionMatrix) te);
        }
        return (lvl, pos, st, te) -> TileInfusionMatrix.serverTick(lvl, pos, st, (TileInfusionMatrix) te);
    }
}
