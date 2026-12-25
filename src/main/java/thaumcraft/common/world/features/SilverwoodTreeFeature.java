package thaumcraft.common.world.features;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import thaumcraft.common.config.ModConfig;
import thaumcraft.init.ModBlocks;

/**
 * Silverwood tree generation matching 1.12 {@code WorldGenSilverwoodTrees}.
 */
public class SilverwoodTreeFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MIN_HEIGHT = 7;
    private static final int RANDOM_HEIGHT = 4;

    public SilverwoodTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateTrees) {
            return false;
        }
        return generateTree(context.level(), context.random(), context.origin(), true);
    }

    public boolean generateTree(WorldGenLevel level, RandomSource random, BlockPos pos, boolean worldGen) {
        int height = random.nextInt(RANDOM_HEIGHT) + MIN_HEIGHT;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        if (y < level.getMinBuildHeight() + 1 || y + height + 1 >= level.getMaxBuildHeight()) {
            return false;
        }
        if (!hasSpaceForTree(level, x, y, z, height)) {
            return false;
        }

        BlockState groundState = level.getBlockState(new BlockPos(x, y - 1, z));
        if (!canSustainTree(groundState) || y >= level.getMaxBuildHeight() - height - 1) {
            return false;
        }

        generateLeafCanopy(level, random, x, y, z, height);
        generateTrunk(level, random, x, y, z, height);

        if (worldGen) {
            ThaumcraftPlantFeature.generatePlantCluster(level, random, pos, ThaumcraftPlantFeature.PlantType.SHIMMERLEAF);
        }
        return true;
    }

    private boolean hasSpaceForTree(WorldGenLevel level, int x, int y, int z, int height) {
        for (int cy = y; cy <= y + 1 + height; cy++) {
            int spread = 1;
            if (cy == y) {
                spread = 0;
            }
            if (cy >= y + 1 + height - 2) {
                spread = 3;
            }
            for (int cx = x - spread; cx <= x + spread; cx++) {
                for (int cz = z - spread; cz <= z + spread; cz++) {
                    if (cy < level.getMinBuildHeight() || cy >= level.getMaxBuildHeight()) {
                        return false;
                    }
                    BlockPos checkPos = new BlockPos(cx, cy, cz);
                    if (!level.ensureCanWrite(checkPos)) {
                        return false;
                    }
                    BlockState state = level.getBlockState(checkPos);
                    if (!state.isAir() && !state.is(BlockTags.LEAVES) && !state.canBeReplaced() && cy > y) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private boolean canSustainTree(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM);
    }

    private void generateLeafCanopy(WorldGenLevel level, RandomSource random, int x, int y, int z, int height) {
        int leafStart = y + height - 5;
        int leafEnd = y + height + 3 + random.nextInt(3);
        for (int ly = leafStart; ly <= leafEnd; ly++) {
            int centerY = Mth.clamp(ly, y + height - 3, y + height);
            for (int lx = x - 5; lx <= x + 5; lx++) {
                for (int lz = z - 5; lz <= z + 5; lz++) {
                    double dx = lx - x;
                    double dy = ly - centerY;
                    double dz = lz - z;
                    double dist = dx * dx + dy * dy + dz * dz;
                    BlockPos leafPos = new BlockPos(lx, ly, lz);
                    if (!level.ensureCanWrite(leafPos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(leafPos);
                    if (dist < 10 + random.nextInt(8) && canReplace(state)) {
                        setLogOrLeaf(level, leafPos, ModBlocks.SILVERWOOD_LEAVES.get().defaultBlockState());
                    }
                }
            }
        }
    }

    private void generateTrunk(WorldGenLevel level, RandomSource random, int x, int y, int z, int height) {
        BlockState vertical = log(Direction.Axis.Y);
        BlockState axisX = log(Direction.Axis.X);
        BlockState axisZ = log(Direction.Axis.Z);

        for (int ty = 0; ty < height; ty++) {
            BlockPos trunk = new BlockPos(x, y + ty, z);
            if (canReplace(level.getBlockState(trunk))) {
                setLogOrLeaf(level, trunk, vertical);
                setLogOrLeaf(level, new BlockPos(x - 1, y + ty, z), vertical);
                setLogOrLeaf(level, new BlockPos(x + 1, y + ty, z), vertical);
                setLogOrLeaf(level, new BlockPos(x, y + ty, z - 1), vertical);
                setLogOrLeaf(level, new BlockPos(x, y + ty, z + 1), vertical);
            }
        }

        setLogOrLeaf(level, new BlockPos(x, y + height, z), vertical);
        setLogOrLeaf(level, new BlockPos(x - 1, y, z - 1), vertical);
        setLogOrLeaf(level, new BlockPos(x + 1, y, z + 1), vertical);
        setLogOrLeaf(level, new BlockPos(x - 1, y, z + 1), vertical);
        setLogOrLeaf(level, new BlockPos(x + 1, y, z - 1), vertical);

        if (random.nextInt(3) != 0) {
            setLogOrLeaf(level, new BlockPos(x - 1, y + 1, z - 1), vertical);
        }
        if (random.nextInt(3) != 0) {
            setLogOrLeaf(level, new BlockPos(x + 1, y + 1, z + 1), vertical);
        }
        if (random.nextInt(3) != 0) {
            setLogOrLeaf(level, new BlockPos(x - 1, y + 1, z + 1), vertical);
        }
        if (random.nextInt(3) != 0) {
            setLogOrLeaf(level, new BlockPos(x + 1, y + 1, z - 1), vertical);
        }

        setLogOrLeaf(level, new BlockPos(x - 2, y, z), axisX);
        setLogOrLeaf(level, new BlockPos(x + 2, y, z), axisX);
        setLogOrLeaf(level, new BlockPos(x, y, z - 2), axisZ);
        setLogOrLeaf(level, new BlockPos(x, y, z + 2), axisZ);
        setLogOrLeaf(level, new BlockPos(x - 2, y - 1, z), vertical);
        setLogOrLeaf(level, new BlockPos(x + 2, y - 1, z), vertical);
        setLogOrLeaf(level, new BlockPos(x, y - 1, z - 2), vertical);
        setLogOrLeaf(level, new BlockPos(x, y - 1, z + 2), vertical);

        int flareY = y + (height - 4);
        setLogOrLeaf(level, new BlockPos(x - 1, flareY, z - 1), vertical);
        setLogOrLeaf(level, new BlockPos(x + 1, flareY, z + 1), vertical);
        setLogOrLeaf(level, new BlockPos(x - 1, flareY, z + 1), vertical);
        setLogOrLeaf(level, new BlockPos(x + 1, flareY, z - 1), vertical);

        int lowerFlareY = y + (height - 5);
        if (random.nextInt(3) == 0) {
            setLogOrLeaf(level, new BlockPos(x - 1, lowerFlareY, z - 1), vertical);
        }
        if (random.nextInt(3) == 0) {
            setLogOrLeaf(level, new BlockPos(x + 1, lowerFlareY, z + 1), vertical);
        }
        if (random.nextInt(3) == 0) {
            setLogOrLeaf(level, new BlockPos(x - 1, lowerFlareY, z + 1), vertical);
        }
        if (random.nextInt(3) == 0) {
            setLogOrLeaf(level, new BlockPos(x + 1, lowerFlareY, z - 1), vertical);
        }

        setLogOrLeaf(level, new BlockPos(x - 2, flareY, z), axisX);
        setLogOrLeaf(level, new BlockPos(x + 2, flareY, z), axisX);
        setLogOrLeaf(level, new BlockPos(x, flareY, z - 2), axisZ);
        setLogOrLeaf(level, new BlockPos(x, flareY, z + 2), axisZ);
    }

    private static BlockState log(Direction.Axis axis) {
        BlockState state = ModBlocks.SILVERWOOD_LOG.get().defaultBlockState();
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            state = state.setValue(RotatedPillarBlock.AXIS, axis);
        }
        return state;
    }

    private static boolean canReplace(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES) || state.canBeReplaced();
    }

    private static void setLogOrLeaf(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.ensureCanWrite(pos)) {
            return;
        }
        if (canReplace(level.getBlockState(pos))) {
            level.setBlock(pos, state, 2);
        }
    }
}
