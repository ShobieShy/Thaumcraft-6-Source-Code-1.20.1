package thaumcraft.common.world.features;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import thaumcraft.init.ModBlocks;

/**
 * Extra Magical Forest decoration from 1.12 {@code BiomeGenMagicalForest.decorate}:
 * ambient grass, mossy cobble blobs, big mushrooms, and vishrooms beside wood.
 *
 * Registration and biome placement JSON are requested from the integrator.
 */
public class MagicalForestDecorFeature extends Feature<NoneFeatureConfiguration> {

    private static final HugeMushroomFeatureConfiguration BROWN_MUSHROOM =
            new HugeMushroomFeatureConfiguration(
                    BlockStateProvider.simple(Blocks.BROWN_MUSHROOM_BLOCK),
                    BlockStateProvider.simple(Blocks.MUSHROOM_STEM),
                    2);

    public MagicalForestDecorFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        boolean placed = false;
        placed |= placeAmbientGrass(level, random, origin);
        placed |= placeMossyBlobs(level, random, origin);
        placed |= placeBigMushrooms(level, context, random, origin);
        placed |= placeVishrooms(level, random, origin);
        return placed;
    }

    private static boolean placeAmbientGrass(WorldGenLevel level, RandomSource random, BlockPos origin) {
        for (int attempt = 0; attempt < 3; attempt++) {
            BlockPos pos = origin.offset(random.nextInt(16), 0, random.nextInt(16));
            pos = surfaceGrass(level, pos, 30);
            if (pos != null && canWriteInChunk(level, origin, pos)) {
                level.setBlock(pos, ModBlocks.GRASS_AMBIENT.get().defaultBlockState(), 2);
                return true;
            }
        }
        return false;
    }

    private static boolean placeMossyBlobs(WorldGenLevel level, RandomSource random, BlockPos origin) {
        boolean placed = false;
        int blobs = random.nextInt(3);
        for (int i = 0; i < blobs; i++) {
            BlockPos pos = origin.offset(random.nextInt(16), 0, random.nextInt(16));
            pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
            placed |= generateBlob(level, random, origin, pos);
        }
        return placed;
    }

    private static boolean generateBlob(WorldGenLevel level, RandomSource random, BlockPos chunkOrigin, BlockPos origin) {
        BlockPos pos = origin;
        while (pos.getY() > level.getMinBuildHeight() + 3) {
            BlockState below = level.getBlockState(pos.below());
            if (below.is(Blocks.GRASS_BLOCK) || below.is(BlockTags.DIRT) || below.is(BlockTags.BASE_STONE_OVERWORLD)) {
                break;
            }
            pos = pos.below();
        }

        boolean placed = false;
        for (int i = 0; i < 3; i++) {
            int ox = random.nextInt(2);
            int oy = random.nextInt(2);
            int oz = random.nextInt(2);
            float size = (ox + oy + oz) * 0.333f + 0.5f;
            for (BlockPos target : BlockPos.betweenClosed(pos.offset(-ox, -oy, -oz), pos.offset(ox, oy, oz))) {
                if (target.distSqr(pos) <= size * size && canWriteInChunk(level, chunkOrigin, target)
                        && (level.getBlockState(target).isAir() || level.getBlockState(target).canBeReplaced())) {
                    level.setBlock(target.immutable(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
                    placed = true;
                }
            }
            pos = pos.offset(-1 + random.nextInt(2), -random.nextInt(2), -1 + random.nextInt(2));
        }
        return placed;
    }

    private static boolean placeBigMushrooms(WorldGenLevel level, FeaturePlaceContext<NoneFeatureConfiguration> context,
            RandomSource random, BlockPos origin) {
        boolean placed = false;
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                if (random.nextInt(40) != 0) {
                    continue;
                }
                BlockPos pos = origin.offset(Math.min(15, x * 4 + 1 + random.nextInt(3)), 0,
                        Math.min(15, z * 4 + 1 + random.nextInt(3)));
                pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
                if (canWriteInChunk(level, origin, pos) && canWriteInChunk(level, origin, pos.offset(2, 0, 2))
                        && canWriteInChunk(level, origin, pos.offset(-2, 0, -2))) {
                    placed |= Feature.HUGE_BROWN_MUSHROOM.place(BROWN_MUSHROOM, level, context.chunkGenerator(), random, pos);
                }
            }
        }
        return placed;
    }

    private static boolean placeVishrooms(WorldGenLevel level, RandomSource random, BlockPos origin) {
        boolean placed = false;
        for (int i = 0; i < 8; i++) {
            BlockPos pos = origin.offset(random.nextInt(16), 0, random.nextInt(16));
            pos = surfaceGrass(level, pos, 50);
            if (pos == null) {
                continue;
            }
            BlockPos plantPos = pos.above();
            if (canWriteInChunk(level, origin, plantPos) && level.getBlockState(plantPos).canBeReplaced()
                    && isAdjacentToWood(level, plantPos)) {
                level.setBlock(plantPos, ModBlocks.VISHROOM.get().defaultBlockState(), 2);
                placed = true;
            }
        }
        return placed;
    }

    private static BlockPos surfaceGrass(WorldGenLevel level, BlockPos start, int minY) {
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, start);
        while (pos.getY() > minY && !level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
            pos = pos.below();
        }
        return level.getBlockState(pos).is(Blocks.GRASS_BLOCK) ? pos : null;
    }

    private static boolean canWriteInChunk(WorldGenLevel level, BlockPos origin, BlockPos pos) {
        return (pos.getX() >> 4) == (origin.getX() >> 4)
                && (pos.getZ() >> 4) == (origin.getZ() >> 4)
                && level.ensureCanWrite(pos);
    }

    private static boolean isAdjacentToWood(WorldGenLevel level, BlockPos pos) {
        for (int xx = -1; xx <= 1; xx++) {
            for (int yy = -1; yy <= 1; yy++) {
                for (int zz = -1; zz <= 1; zz++) {
                    if (xx == 0 && yy == 0 && zz == 0) {
                        continue;
                    }
                    if (level.getBlockState(pos.offset(xx, yy, zz)).is(BlockTags.LOGS)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
