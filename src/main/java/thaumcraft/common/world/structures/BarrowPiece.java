package thaumcraft.common.world.structures;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * Single coded piece that stamps the 1.12 barrow mound.
 *
 * {@link #TYPE} must be registered as {@code thaumcraft:barrow} before structure
 * JSON can load. Until that shared registration lands, {@link BarrowFeature}
 * remains the live generator.
 */
public class BarrowPiece extends StructurePiece {

    /**
     * Assigned by the integrator when structure piece types are registered.
     * Kept here so the piece can be constructed without editing init classes
     * from this stream.
     */
    public static StructurePieceType TYPE = BarrowPiece::new;

    public BarrowPiece(BlockPos origin) {
        super(TYPE, 0, new BoundingBox(
                origin.getX(), origin.getY() - 1, origin.getZ(),
                origin.getX() + BarrowSchematic.SIZE_X - 1,
                origin.getY() + BarrowSchematic.SIZE_Y,
                origin.getZ() + BarrowSchematic.SIZE_Z - 1));
    }

    public BarrowPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(TYPE, tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        BlockPos origin = new BlockPos(this.boundingBox.minX(), this.boundingBox.minY() + 1, this.boundingBox.minZ());
        BarrowGenerator.generate(level, random, origin);
    }
}
