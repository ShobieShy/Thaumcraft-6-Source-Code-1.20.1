package thaumcraft.common.world.biomes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import thaumcraft.init.ModBlocks;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Outer Lands chunk generator. Builds a deterministic eldritch labyrinth of
 * stone tiles, matching the 1.12 dimension's enclosed maze rather than
 * overworld terrain. Biome source should be {@link OuterLandsBiomeSource}.
 */
public class OuterLandsChunkGenerator extends ChunkGenerator {

    public static final Codec<OuterLandsChunkGenerator> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource)
            ).apply(instance, OuterLandsChunkGenerator::new));

    private static final int MIN_Y = 0;
    private static final int GEN_DEPTH = 128;
    private static final int FLOOR_Y = 50;
    private static final int CEILING_Y = 61;
    private static final int CELL = 16;

    public OuterLandsChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
            StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState,
            ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    @Override
    public int getGenDepth() {
        return GEN_DEPTH;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState randomState,
            StructureManager structureManager, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            BlockState stone = ModBlocks.ELDRITCH_STONE_TILE.get().defaultBlockState();
            BlockState fill = Blocks.BEDROCK.defaultBlockState();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            int minX = chunk.getPos().getMinBlockX();
            int minZ = chunk.getPos().getMinBlockZ();

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int worldX = minX + x;
                    int worldZ = minZ + z;
                    boolean wall = isWall(worldX, worldZ);
                    for (int y = MIN_Y; y < MIN_Y + GEN_DEPTH; y++) {
                        cursor.set(worldX, y, worldZ);
                        if (y == MIN_Y || y == MIN_Y + GEN_DEPTH - 1) {
                            chunk.setBlockState(cursor, fill, false);
                        } else if (y < FLOOR_Y || y > CEILING_Y) {
                            chunk.setBlockState(cursor, stone, false);
                        } else if (y == FLOOR_Y || y == CEILING_Y || wall) {
                            chunk.setBlockState(cursor, stone, false);
                        }
                    }
                }
            }
            return chunk;
        }, executor);
    }

    @Override
    public int getSeaLevel() {
        return FLOOR_Y;
    }

    @Override
    public int getMinY() {
        return MIN_Y;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        return FLOOR_Y + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState randomState) {
        BlockState stone = ModBlocks.ELDRITCH_STONE_TILE.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState[] column = new BlockState[GEN_DEPTH];
        boolean wall = isWall(x, z);
        for (int y = 0; y < GEN_DEPTH; y++) {
            int worldY = MIN_Y + y;
            if (worldY == MIN_Y || worldY == MIN_Y + GEN_DEPTH - 1) {
                column[y] = Blocks.BEDROCK.defaultBlockState();
            } else if (worldY < FLOOR_Y || worldY > CEILING_Y || worldY == FLOOR_Y || worldY == CEILING_Y || wall) {
                column[y] = stone;
            } else {
                column[y] = air;
            }
        }
        return new NoiseColumn(MIN_Y, column);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Outer Lands labyrinth");
    }

    /**
     * 16x16 maze cells with openings carved by a deterministic hash so adjacent
     * chunks connect.
     */
    static boolean isWall(int x, int z) {
        int cellX = Math.floorDiv(x, CELL);
        int cellZ = Math.floorDiv(z, CELL);
        int localX = Math.floorMod(x, CELL);
        int localZ = Math.floorMod(z, CELL);
        boolean borderX = localX == 0;
        boolean borderZ = localZ == 0;
        if (!borderX && !borderZ) {
            return false;
        }
        if (borderX && borderZ) {
            return true;
        }
        int opening = Math.floorMod(hash(cellX, cellZ, borderX ? 1 : 2), CELL - 2) + 1;
        if (borderX) {
            return localZ != opening && localZ != opening + 1;
        }
        return localX != opening && localX != opening + 1;
    }

    private static int hash(int x, int z, int salt) {
        int h = x * 734287 + z * 912271 + salt * 438289;
        h ^= h >>> 13;
        h *= 1274126177;
        return h ^ (h >>> 16);
    }
}
