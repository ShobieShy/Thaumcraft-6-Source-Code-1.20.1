package thaumcraft.common.world.structures;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import thaumcraft.init.ModStructures;

import java.util.Optional;

/**
 * Self-contained barrow structure. Places a coded {@link BarrowPiece} and does
 * not depend on template pools.
 *
 * Structure JSON / structure_set / piece-type registration are requested from
 * the integrator. Until those land, {@link BarrowFeature} remains the live
 * overworld generator.
 */
public class BarrowStructure extends Structure {

    public static final MapCodec<BarrowStructure> CODEC = simpleCodec(BarrowStructure::new);

    public BarrowStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        int x = chunkPos.getMiddleBlockX();
        int z = chunkPos.getMiddleBlockZ();
        int surfaceY = context.chunkGenerator().getBaseHeight(
                x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        if (surfaceY < context.heightAccessor().getMinBuildHeight() + 16) {
            return Optional.empty();
        }

        BlockPos origin = new BlockPos(x - 9, surfaceY - 9, z - 9);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new BarrowPiece(origin))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.BARROW.get();
    }
}
