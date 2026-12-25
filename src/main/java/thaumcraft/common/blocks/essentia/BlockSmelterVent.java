package thaumcraft.common.blocks.essentia;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Smelter vent block. Flux venting is handled by the furnace tile; this block
 * does not create a {@code TileSmelter} or open the smelter menu.
 */
public class BlockSmelterVent extends Block {
    public BlockSmelterVent() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops());
    }
}
