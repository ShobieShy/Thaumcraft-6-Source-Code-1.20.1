package thaumcraft.common.blocks.devices;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Flux Condenser lattice. This is a structural block only; the condenser tile
 * owns ticking and lattice bookkeeping.
 */
public class BlockCondenserLattice extends Block {

    public BlockCondenserLattice() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(0.5f, 5.0f)
                .sound(SoundType.METAL)
                .lightLevel(state -> 5)
                .noOcclusion()
                .requiresCorrectToolForDrops());
    }
}
