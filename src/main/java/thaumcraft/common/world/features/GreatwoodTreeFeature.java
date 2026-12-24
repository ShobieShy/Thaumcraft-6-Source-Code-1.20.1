package thaumcraft.common.world.features;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import thaumcraft.common.config.ModConfig;
import thaumcraft.init.ModBlocks;

/**
 * Greatwood tree generation matching 1.12 {@code WorldGenGreatwoodTrees}.
 * Features are singletons in 1.20, so all mutable generation state is local.
 */
public class GreatwoodTreeFeature extends Feature<NoneFeatureConfiguration> {

    private static final byte[] OTHER_COORD_PAIRS = {2, 0, 0, 1, 2, 1};

    public GreatwoodTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateTrees) {
            return false;
        }
        WorldGenLevel level = context.level();
        BlockPos pos = context.origin();
        RandomSource random = context.random();
        boolean spiders = random.nextInt(8) == 0;
        return new Generation(level, random, spiders).generate(pos);
    }

    /**
     * Per-call generation state. Never stored on the feature instance.
     */
    private static final class Generation {
        private static final double HEIGHT_ATTENUATION = 0.618;
        private static final double BRANCH_SLOPE = 0.38;
        private static final double LEAF_DENSITY = 0.9;
        private static final int TRUNK_SIZE = 2;
        private static final int HEIGHT_LIMIT_LIMIT = 11;
        private static final int LEAF_DISTANCE_LIMIT = 4;

        private final WorldGenLevel level;
        private final RandomSource random;
        private final boolean spiders;
        private final int[] basePos = new int[3];

        private int heightLimit;
        private int height;
        private double scaleWidth = 1.2;
        private int[][] leafNodes;

        private Generation(WorldGenLevel level, RandomSource random, boolean spiders) {
            this.level = level;
            this.random = random;
            this.spiders = spiders;
        }

        private boolean generate(BlockPos pos) {
            basePos[0] = pos.getX();
            basePos[1] = pos.getY();
            basePos[2] = pos.getZ();
            heightLimit = HEIGHT_LIMIT_LIMIT + random.nextInt(HEIGHT_LIMIT_LIMIT);

            for (int x = 0; x < TRUNK_SIZE; x++) {
                for (int z = 0; z < TRUNK_SIZE; z++) {
                    if (!validTreeLocation(x, z)) {
                        return false;
                    }
                }
            }

            setBlock(pos, Blocks.AIR.defaultBlockState());
            generateLeafNodeList();
            generateLeaves();
            generateLeafNodeBases();
            generateTrunk();

            scaleWidth = 1.66;
            basePos[0] = pos.getX();
            basePos[1] = pos.getY() + height;
            basePos[2] = pos.getZ();
            generateLeafNodeList();
            generateLeaves();
            generateLeafNodeBases();
            generateTrunk();

            if (spiders) {
                generateSpiderNest(pos);
            }
            return true;
        }

        private void generateLeafNodeList() {
            height = (int) (heightLimit * HEIGHT_ATTENUATION);
            if (height >= heightLimit) {
                height = heightLimit - 1;
            }

            int leafGroups = (int) (1.382 + Math.pow(LEAF_DENSITY * heightLimit / 13.0, 2.0));
            if (leafGroups < 1) {
                leafGroups = 1;
            }

            int[][] tempLeafNodes = new int[leafGroups * heightLimit][4];
            int leafY = basePos[1] + heightLimit - LEAF_DISTANCE_LIMIT;
            int nodeCount = 1;
            int branchStartY = basePos[1] + height;
            int layerIndex = leafY - basePos[1];

            tempLeafNodes[0][0] = basePos[0];
            tempLeafNodes[0][1] = leafY;
            tempLeafNodes[0][2] = basePos[2];
            tempLeafNodes[0][3] = branchStartY;
            leafY--;

            while (layerIndex >= 0) {
                float size = layerSize(layerIndex);
                if (size < 0.0f) {
                    leafY--;
                    layerIndex--;
                    continue;
                }

                for (int i = 0; i < leafGroups; i++) {
                    double radius = scaleWidth * size * (random.nextFloat() + 0.328);
                    double angle = random.nextFloat() * 2.0 * Math.PI;
                    int nodeX = Mth.floor(radius * Math.sin(angle) + basePos[0] + 0.5);
                    int nodeZ = Mth.floor(radius * Math.cos(angle) + basePos[2] + 0.5);
                    int[] checkFrom = {nodeX, leafY, nodeZ};
                    int[] checkTo = {nodeX, leafY + LEAF_DISTANCE_LIMIT, nodeZ};

                    if (checkBlockLine(checkFrom, checkTo) == -1) {
                        int[] branchBase = {basePos[0], basePos[1], basePos[2]};
                        double dist = Math.sqrt(Math.pow(Math.abs(basePos[0] - checkFrom[0]), 2.0)
                                + Math.pow(Math.abs(basePos[2] - checkFrom[2]), 2.0));
                        double slopeHeight = dist * BRANCH_SLOPE;
                        if (checkFrom[1] - slopeHeight > branchStartY) {
                            branchBase[1] = branchStartY;
                        } else {
                            branchBase[1] = (int) (checkFrom[1] - slopeHeight);
                        }

                        if (checkBlockLine(branchBase, checkFrom) == -1) {
                            tempLeafNodes[nodeCount][0] = nodeX;
                            tempLeafNodes[nodeCount][1] = leafY;
                            tempLeafNodes[nodeCount][2] = nodeZ;
                            tempLeafNodes[nodeCount][3] = branchBase[1];
                            nodeCount++;
                        }
                    }
                }

                leafY--;
                layerIndex--;
            }

            leafNodes = new int[nodeCount][4];
            System.arraycopy(tempLeafNodes, 0, leafNodes, 0, nodeCount);
        }

        private float layerSize(int layer) {
            if (layer < (float) heightLimit * 0.3) {
                return -1.618f;
            }
            float halfHeight = heightLimit / 2.0f;
            float distFromMiddle = halfHeight - layer;
            float size;
            if (distFromMiddle == 0.0f) {
                size = halfHeight;
            } else if (Math.abs(distFromMiddle) >= halfHeight) {
                size = 0.0f;
            } else {
                size = (float) Math.sqrt(Math.pow(Math.abs(halfHeight), 2.0) - Math.pow(Math.abs(distFromMiddle), 2.0));
            }
            return size * 0.5f;
        }

        private float leafSize(int layer) {
            if (layer >= 0 && layer < LEAF_DISTANCE_LIMIT) {
                return (layer != 0 && layer != LEAF_DISTANCE_LIMIT - 1) ? 3.0f : 2.0f;
            }
            return -1.0f;
        }

        private void generateLeaves() {
            for (int[] node : leafNodes) {
                generateLeafNode(node[0], node[1], node[2]);
            }
        }

        private void generateLeafNode(int x, int y, int z) {
            for (int ly = y; ly < y + LEAF_DISTANCE_LIMIT; ly++) {
                generateLeafLayer(x, ly, z, leafSize(ly - y));
            }
        }

        private void generateLeafLayer(int x, int y, int z, float radius) {
            int intRadius = (int) (radius + 0.618);
            byte axis = 1;
            byte coord1 = OTHER_COORD_PAIRS[axis];
            byte coord2 = OTHER_COORD_PAIRS[axis + 3];
            int[] center = {x, y, z};
            int[] pos = new int[3];
            pos[axis] = center[axis];

            for (int i = -intRadius; i <= intRadius; i++) {
                pos[coord1] = center[coord1] + i;
                for (int j = -intRadius; j <= intRadius; j++) {
                    double dist = Math.pow(Math.abs(i) + 0.5, 2.0) + Math.pow(Math.abs(j) + 0.5, 2.0);
                    if (dist > radius * radius) {
                        continue;
                    }
                    pos[coord2] = center[coord2] + j;
                    BlockPos blockPos = new BlockPos(pos[0], pos[1], pos[2]);
                    if (!level.ensureCanWrite(blockPos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(blockPos);
                    if (state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES)
                            || state.is(ModBlocks.GREATWOOD_LEAVES.get())) {
                        setBlock(blockPos, ModBlocks.GREATWOOD_LEAVES.get().defaultBlockState());
                    }
                }
            }
        }

        private void generateTrunk() {
            int[] start = {basePos[0], basePos[1], basePos[2]};
            int[] end = {basePos[0], basePos[1] + height, basePos[2]};
            placeBlockLine(start, end);
            if (TRUNK_SIZE == 2) {
                start[0]++;
                end[0]++;
                placeBlockLine(start, end);
                start[2]++;
                end[2]++;
                placeBlockLine(start, end);
                start[0]--;
                end[0]--;
                placeBlockLine(start, end);
            }
        }

        private void generateLeafNodeBases() {
            int[] branchBase = {basePos[0], basePos[1], basePos[2]};
            for (int[] node : leafNodes) {
                int[] leafPos = {node[0], node[1], node[2]};
                branchBase[1] = node[3];
                if (node[3] - basePos[1] >= heightLimit * 0.2) {
                    placeBlockLine(branchBase, leafPos);
                }
            }
        }

        private void placeBlockLine(int[] from, int[] to) {
            int[] delta = new int[3];
            byte mainAxis = 0;
            for (byte i = 0; i < 3; i++) {
                delta[i] = to[i] - from[i];
                if (Math.abs(delta[i]) > Math.abs(delta[mainAxis])) {
                    mainAxis = i;
                }
            }
            if (delta[mainAxis] == 0) {
                return;
            }

            byte coord1 = OTHER_COORD_PAIRS[mainAxis];
            byte coord2 = OTHER_COORD_PAIRS[mainAxis + 3];
            byte direction = (byte) (delta[mainAxis] > 0 ? 1 : -1);
            double slope1 = delta[coord1] / (double) delta[mainAxis];
            double slope2 = delta[coord2] / (double) delta[mainAxis];
            int[] pos = new int[3];

            for (int i = 0; i != delta[mainAxis] + direction; i += direction) {
                pos[mainAxis] = Mth.floor(from[mainAxis] + i + 0.5);
                pos[coord1] = Mth.floor(from[coord1] + i * slope1 + 0.5);
                pos[coord2] = Mth.floor(from[coord2] + i * slope2 + 0.5);

                Direction.Axis axis = Direction.Axis.Y;
                int dx = Math.abs(pos[0] - from[0]);
                int dz = Math.abs(pos[2] - from[2]);
                int maxHoriz = Math.max(dx, dz);
                if (maxHoriz > 0) {
                    axis = dx == maxHoriz ? Direction.Axis.X : Direction.Axis.Z;
                }

                BlockPos blockPos = new BlockPos(pos[0], pos[1], pos[2]);
                if (isReplaceable(level, blockPos)) {
                    BlockState log = ModBlocks.GREATWOOD_LOG.get().defaultBlockState();
                    if (log.hasProperty(RotatedPillarBlock.AXIS)) {
                        log = log.setValue(RotatedPillarBlock.AXIS, axis);
                    }
                    setBlock(blockPos, log);
                }
            }
        }

        private int checkBlockLine(int[] from, int[] to) {
            int[] delta = {0, 0, 0};
            byte mainAxis = 0;
            for (byte i = 0; i < 3; i++) {
                delta[i] = to[i] - from[i];
                if (Math.abs(delta[i]) > Math.abs(delta[mainAxis])) {
                    mainAxis = i;
                }
            }
            if (delta[mainAxis] == 0) {
                return -1;
            }

            byte coord1 = OTHER_COORD_PAIRS[mainAxis];
            byte coord2 = OTHER_COORD_PAIRS[mainAxis + 3];
            byte direction = (byte) (delta[mainAxis] > 0 ? 1 : -1);
            double slope1 = delta[coord1] / (double) delta[mainAxis];
            double slope2 = delta[coord2] / (double) delta[mainAxis];
            int[] pos = {0, 0, 0};
            int i;
            int end = delta[mainAxis] + direction;
            for (i = 0; i != end; i += direction) {
                pos[mainAxis] = from[mainAxis] + i;
                pos[coord1] = Mth.floor(from[coord1] + i * slope1);
                pos[coord2] = Mth.floor(from[coord2] + i * slope2);
                BlockPos blockPos = new BlockPos(pos[0], pos[1], pos[2]);
                if (!level.ensureCanWrite(blockPos)) {
                    break;
                }
                BlockState state = level.getBlockState(blockPos);
                if (!state.isAir() && !state.is(ModBlocks.GREATWOOD_LEAVES.get()) && !state.is(BlockTags.LEAVES)
                        && !state.canBeReplaced()) {
                    break;
                }
            }
            return i == end ? -1 : Math.abs(i);
        }

        private boolean validTreeLocation(int offsetX, int offsetZ) {
            BlockPos groundPos = new BlockPos(basePos[0] + offsetX, basePos[1] - 1, basePos[2] + offsetZ);
            if (!level.ensureCanWrite(groundPos)) {
                return false;
            }
            BlockState ground = level.getBlockState(groundPos);
            if (!ground.is(BlockTags.DIRT) && !ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.PODZOL)
                    && !ground.is(Blocks.MYCELIUM)) {
                return false;
            }

            int[] from = {basePos[0] + offsetX, basePos[1], basePos[2] + offsetZ};
            int[] to = {basePos[0] + offsetX, basePos[1] + heightLimit - 1, basePos[2] + offsetZ};
            int blocked = checkBlockLine(from, to);
            if (blocked == -1) {
                return true;
            }
            if (blocked < 6) {
                return false;
            }
            heightLimit = blocked;
            return true;
        }

        private void generateSpiderNest(BlockPos treeBase) {
            BlockPos spawnerPos = treeBase.below();
            if (!setBlock(spawnerPos, Blocks.SPAWNER.defaultBlockState())) {
                return;
            }
            if (level.getBlockEntity(spawnerPos) instanceof SpawnerBlockEntity spawner) {
                spawner.setEntityId(EntityType.CAVE_SPIDER, random);
            }

            for (int i = 0; i < 50; i++) {
                BlockPos webPos = new BlockPos(
                        treeBase.getX() - 7 + random.nextInt(14),
                        treeBase.getY() + random.nextInt(10),
                        treeBase.getZ() - 7 + random.nextInt(14));
                if (level.ensureCanWrite(webPos) && level.getBlockState(webPos).isAir() && isTouchingTreeBlock(webPos)) {
                    setBlock(webPos, Blocks.COBWEB.defaultBlockState());
                }
            }

            BlockPos chestPos = treeBase.below(2);
            if (setBlock(chestPos, Blocks.CHEST.defaultBlockState())
                    && level.getBlockEntity(chestPos) instanceof RandomizableContainerBlockEntity chest) {
                chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, random.nextLong());
            }
        }

        private boolean isTouchingTreeBlock(BlockPos pos) {
            for (Direction dir : Direction.values()) {
                BlockState state = level.getBlockState(pos.relative(dir));
                if (state.is(ModBlocks.GREATWOOD_LOG.get()) || state.is(ModBlocks.GREATWOOD_LEAVES.get())) {
                    return true;
                }
            }
            return false;
        }

        private boolean setBlock(BlockPos pos, BlockState state) {
            if (!level.ensureCanWrite(pos)) {
                return false;
            }
            level.setBlock(pos, state, 2);
            return true;
        }
    }

    private static boolean isReplaceable(LevelAccessor level, BlockPos pos) {
        if (level instanceof WorldGenLevel worldGen && !worldGen.ensureCanWrite(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(BlockTags.LEAVES) || state.canBeReplaced();
    }
}
