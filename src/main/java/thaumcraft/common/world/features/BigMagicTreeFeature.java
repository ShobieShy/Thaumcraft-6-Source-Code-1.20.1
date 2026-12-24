package thaumcraft.common.world.features;

import com.google.common.collect.Lists;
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

import java.util.List;

/**
 * Fancy magical tree used by Magical Forest. Matches 1.12 {@code WorldGenBigMagicTree}
 * shape, using greatwood or silverwood blocks. All mutable state is local.
 */
public class BigMagicTreeFeature extends Feature<NoneFeatureConfiguration> {

    public enum TreeType {
        GREATWOOD,
        SILVERWOOD
    }

    private final TreeType treeType;

    public BigMagicTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        this(codec, TreeType.GREATWOOD);
    }

    public BigMagicTreeFeature(Codec<NoneFeatureConfiguration> codec, TreeType type) {
        super(codec);
        this.treeType = type;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateTrees) {
            return false;
        }
        return new Generation(context.level(), context.random(), treeType).generate(context.origin());
    }

    private static final class Generation {
        private static final double HEIGHT_ATTENUATION = 0.6618;
        private static final double BRANCH_SLOPE = 0.381;
        private static final double SCALE_WIDTH = 1.25;
        private static final double LEAF_DENSITY = 0.9;
        private static final int TRUNK_SIZE = 1;
        private static final int HEIGHT_LIMIT_LIMIT = 11;
        private static final int LEAF_DISTANCE_LIMIT = 4;

        private final WorldGenLevel level;
        private final RandomSource random;
        private final TreeType treeType;

        private BlockPos basePos;
        private int heightLimit;
        private int height;
        private List<FoliageCoordinates> foliageCoords;

        private Generation(WorldGenLevel level, RandomSource random, TreeType treeType) {
            this.level = level;
            this.random = random;
            this.treeType = treeType;
        }

        private boolean generate(BlockPos position) {
            this.basePos = position;
            this.heightLimit = HEIGHT_LIMIT_LIMIT + random.nextInt(HEIGHT_LIMIT_LIMIT);
            if (!validTreeLocation()) {
                return false;
            }
            generateLeafNodeList();
            generateLeaves();
            generateTrunk();
            generateLeafNodeBases();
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

            int branchStartY = basePos.getY() + height;
            int layerIndex = heightLimit - LEAF_DISTANCE_LIMIT;
            foliageCoords = Lists.newArrayList();
            foliageCoords.add(new FoliageCoordinates(basePos.above(layerIndex), branchStartY));

            while (layerIndex >= 0) {
                float size = layerSize(layerIndex);
                if (size >= 0.0f) {
                    for (int i = 0; i < leafGroups; i++) {
                        double radius = SCALE_WIDTH * size * (random.nextFloat() + 0.328);
                        double angle = random.nextFloat() * 2.0 * Math.PI;
                        double offsetX = radius * Math.sin(angle) + 0.5;
                        double offsetZ = radius * Math.cos(angle) + 0.5;
                        BlockPos nodePos = basePos.offset((int) offsetX, layerIndex - 1, (int) offsetZ);
                        if (checkBlockLine(nodePos, nodePos.above(LEAF_DISTANCE_LIMIT)) == -1) {
                            int distX = basePos.getX() - nodePos.getX();
                            int distZ = basePos.getZ() - nodePos.getZ();
                            double slopeHeight = nodePos.getY() - Math.sqrt(distX * distX + distZ * distZ) * BRANCH_SLOPE;
                            int branchBaseY = slopeHeight > branchStartY ? branchStartY : (int) slopeHeight;
                            BlockPos branchBase = new BlockPos(basePos.getX(), branchBaseY, basePos.getZ());
                            if (checkBlockLine(branchBase, nodePos) == -1) {
                                foliageCoords.add(new FoliageCoordinates(nodePos, branchBaseY));
                            }
                        }
                    }
                }
                layerIndex--;
            }
        }

        private void generateLeaves() {
            for (FoliageCoordinates coord : foliageCoords) {
                for (int i = 0; i < LEAF_DISTANCE_LIMIT; i++) {
                    crossSection(coord.pos.above(i), leafSize(i));
                }
            }
        }

        private void crossSection(BlockPos center, float radius) {
            int intRadius = (int) (radius + 0.618);
            for (int dx = -intRadius; dx <= intRadius; dx++) {
                for (int dz = -intRadius; dz <= intRadius; dz++) {
                    if (Math.pow(Math.abs(dx) + 0.5, 2.0) + Math.pow(Math.abs(dz) + 0.5, 2.0) > radius * radius) {
                        continue;
                    }
                    BlockPos leafPos = center.offset(dx, 0, dz);
                    if (!level.ensureCanWrite(leafPos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(leafPos);
                    if (state.isAir() || state.is(BlockTags.LEAVES)) {
                        level.setBlock(leafPos, leafState(), 2);
                    }
                }
            }
        }

        private float layerSize(int layer) {
            if (layer < heightLimit * 0.3f) {
                return -1.0f;
            }
            float half = heightLimit / 2.0f;
            float dist = half - layer;
            float size = Mth.sqrt(half * half - dist * dist);
            if (dist == 0.0f) {
                size = half;
            } else if (Math.abs(dist) >= half) {
                return 0.0f;
            }
            return size * 0.5f;
        }

        private float leafSize(int layer) {
            if (layer >= 0 && layer < LEAF_DISTANCE_LIMIT) {
                return (layer != 0 && layer != LEAF_DISTANCE_LIMIT - 1) ? 3.0f : 2.0f;
            }
            return -1.0f;
        }

        private void generateTrunk() {
            BlockPos trunkTop = basePos.above(height);
            limb(basePos, trunkTop);
            if (TRUNK_SIZE == 2) {
                limb(basePos.east(), trunkTop.east());
                limb(basePos.east().south(), trunkTop.east().south());
                limb(basePos.south(), trunkTop.south());
            }
        }

        private void generateLeafNodeBases() {
            for (FoliageCoordinates coord : foliageCoords) {
                if (coord.branchBase - basePos.getY() >= heightLimit * 0.2) {
                    limb(new BlockPos(basePos.getX(), coord.branchBase, basePos.getZ()), coord.pos);
                }
            }
        }

        private void limb(BlockPos from, BlockPos to) {
            BlockPos delta = to.subtract(from);
            int maxDist = greatestDistance(delta);
            if (maxDist == 0) {
                placeLog(from, Direction.Axis.Y);
                return;
            }
            float stepX = delta.getX() / (float) maxDist;
            float stepY = delta.getY() / (float) maxDist;
            float stepZ = delta.getZ() / (float) maxDist;
            for (int i = 0; i <= maxDist; i++) {
                BlockPos logPos = from.offset(
                        Mth.floor(0.5f + i * stepX),
                        Mth.floor(0.5f + i * stepY),
                        Mth.floor(0.5f + i * stepZ));
                placeLog(logPos, logAxis(from, logPos));
            }
        }

        private void placeLog(BlockPos pos, Direction.Axis axis) {
            if (!level.ensureCanWrite(pos) || !isReplaceable(pos)) {
                return;
            }
            BlockState log = treeType == TreeType.SILVERWOOD
                    ? ModBlocks.SILVERWOOD_LOG.get().defaultBlockState()
                    : ModBlocks.GREATWOOD_LOG.get().defaultBlockState();
            if (log.hasProperty(RotatedPillarBlock.AXIS)) {
                log = log.setValue(RotatedPillarBlock.AXIS, axis);
            }
            level.setBlock(pos, log, 2);
        }

        private int checkBlockLine(BlockPos from, BlockPos to) {
            BlockPos delta = to.subtract(from);
            int maxDist = greatestDistance(delta);
            if (maxDist == 0) {
                return -1;
            }
            float stepX = delta.getX() / (float) maxDist;
            float stepY = delta.getY() / (float) maxDist;
            float stepZ = delta.getZ() / (float) maxDist;
            for (int i = 0; i <= maxDist; i++) {
                BlockPos checkPos = from.offset(
                        Mth.floor(0.5f + i * stepX),
                        Mth.floor(0.5f + i * stepY),
                        Mth.floor(0.5f + i * stepZ));
                if (!isReplaceable(checkPos)) {
                    return i;
                }
            }
            return -1;
        }

        private boolean validTreeLocation() {
            BlockPos groundPos = basePos.below();
            if (!level.ensureCanWrite(groundPos) || !level.ensureCanWrite(basePos)) {
                return false;
            }
            BlockState ground = level.getBlockState(groundPos);
            if (!ground.is(BlockTags.DIRT) && !ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.PODZOL)
                    && !ground.is(Blocks.MYCELIUM)) {
                return false;
            }
            int blocked = checkBlockLine(basePos, basePos.above(heightLimit - 1));
            if (blocked == -1) {
                return true;
            }
            if (blocked < 6) {
                return false;
            }
            heightLimit = blocked;
            return true;
        }

        private boolean isReplaceable(BlockPos pos) {
            if (!level.ensureCanWrite(pos)) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            return state.isAir() || state.is(BlockTags.LEAVES) || state.canBeReplaced()
                    || state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS);
        }

        private BlockState leafState() {
            return treeType == TreeType.SILVERWOOD
                    ? ModBlocks.SILVERWOOD_LEAVES.get().defaultBlockState()
                    : ModBlocks.GREATWOOD_LEAVES.get().defaultBlockState();
        }

        private static int greatestDistance(BlockPos pos) {
            return Math.max(Mth.abs(pos.getZ()), Math.max(Mth.abs(pos.getX()), Mth.abs(pos.getY())));
        }

        private static Direction.Axis logAxis(BlockPos from, BlockPos to) {
            int dx = Math.abs(to.getX() - from.getX());
            int dz = Math.abs(to.getZ() - from.getZ());
            int maxHoriz = Math.max(dx, dz);
            if (maxHoriz > 0) {
                return dx == maxHoriz ? Direction.Axis.X : Direction.Axis.Z;
            }
            return Direction.Axis.Y;
        }
    }

    private record FoliageCoordinates(BlockPos pos, int branchBase) {}
}
