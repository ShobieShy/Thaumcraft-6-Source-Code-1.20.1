package thaumcraft.common.blocks.essentia;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Auxiliary smelter block. It is part of the furnace multiblock and does not
 * create a {@code TileSmelter} or open the smelter menu.
 */
public class BlockSmelterAux extends Block {
    public BlockSmelterAux() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops());
    }
}
