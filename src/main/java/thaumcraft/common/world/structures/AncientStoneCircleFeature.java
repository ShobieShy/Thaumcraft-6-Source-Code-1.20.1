package thaumcraft.common.world.structures;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import thaumcraft.common.config.ModConfig;
import thaumcraft.init.ModBlocks;

/**
 * Ancient standing-stone circles. Places only into air or replaceable plants
 * and sits pillars on solid ground.
 */
public class AncientStoneCircleFeature extends Feature<NoneFeatureConfiguration> {

    public AncientStoneCircleFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateStructures) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        BlockPos groundPos = findGroundPosition(level, origin);
        if (groundPos == null) {
            return false;
        }

        int variant = random.nextInt(10);
        if (variant < 4) {
            return generateSmallCircle(level, groundPos, random);
        }
        if (variant < 7) {
            return generateObelisk(level, groundPos, random);
        }
        return generateLargeCircle(level, groundPos, random);
    }

    private BlockPos findGroundPosition(WorldGenLevel level, BlockPos origin) {
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin);
        if (isAirOrReplaceable(level.getBlockState(surface)) && isValidGround(level.getBlockState(surface.below()))) {
            return surface;
        }
        if (isValidGround(level.getBlockState(surface)) && isAirOrReplaceable(level.getBlockState(surface.above()))) {
            return surface.above();
        }
        return null;
    }

    private boolean generateSmallCircle(WorldGenLevel level, BlockPos center, RandomSource random) {
        int pillars = 4 + random.nextInt(3);
        double radius = 3.0 + random.nextDouble() * 2.0;
        boolean placed = false;
        for (int i = 0; i < pillars; i++) {
            double angle = (2 * Math.PI * i) / pillars + random.nextDouble() * 0.3;
            int px = center.getX() + (int) Math.round(Math.cos(angle) * radius);
            int pz = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
            BlockPos base = findPillarBase(level, new BlockPos(px, center.getY(), pz));
            if (base != null) {
                generatePillar(level, base, 2 + random.nextInt(3), random);
                placed = true;
            }
        }
        return placed;
    }

    private boolean generateObelisk(WorldGenLevel level, BlockPos base, RandomSource random) {
        int height = 5 + random.nextInt(4);
        for (int dx = -1; dx <= 0; dx++) {
            for (int dz = -1; dz <= 0; dz++) {
                setIfReplaceable(level, base.offset(dx, -1, dz), getBaseBlock(random), false);
            }
        }
        for (int y = 0; y < height; y++) {
            BlockState pillarState;
            if (y == 0) {
                pillarState = ModBlocks.ANCIENT_STONE.get().defaultBlockState();
            } else if (y == height - 1) {
                pillarState = ModBlocks.ANCIENT_STONE_GLYPHED.get().defaultBlockState();
            } else {
                pillarState = getPillarBlock(random);
            }
            setIfReplaceable(level, base.above(y), pillarState, true);
        }
        if (random.nextBoolean()) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            setIfReplaceable(level, base.relative(dir), getBaseBlock(random), true);
        }
        return true;
    }

    private boolean generateLargeCircle(WorldGenLevel level, BlockPos center, RandomSource random) {
        int pillars = 8 + random.nextInt(5);
        double radius = 5.0 + random.nextDouble() * 3.0;
        for (int i = 0; i < pillars; i++) {
            double angle = (2 * Math.PI * i) / pillars + random.nextDouble() * 0.2;
            int px = center.getX() + (int) Math.round(Math.cos(angle) * radius);
            int pz = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
            BlockPos base = findPillarBase(level, new BlockPos(px, center.getY(), pz));
            if (base != null) {
                generatePillar(level, base, 3 + random.nextInt(3), random);
            }
        }
        generateCentralAltar(level, center, random);
        return true;
    }

    private void generatePillar(WorldGenLevel level, BlockPos base, int height, RandomSource random) {
        for (int y = 0; y < height; y++) {
            BlockState state;
            if (y == 0) {
                state = getBaseBlock(random);
            } else if (y == height - 1 && random.nextFloat() < 0.3f) {
                state = ModBlocks.ANCIENT_STONE_GLYPHED.get().defaultBlockState();
            } else {
                state = getPillarBlock(random);
            }
            setIfReplaceable(level, base.above(y), state, true);
        }
    }

    private void generateCentralAltar(WorldGenLevel level, BlockPos center, RandomSource random) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setIfReplaceable(level, center.offset(dx, -1, dz),
                        ModBlocks.ANCIENT_STONE_TILE.get().defaultBlockState(), false);
            }
        }
        setIfReplaceable(level, center, ModBlocks.ANCIENT_STONE.get().defaultBlockState(), true);
        setIfReplaceable(level, center.above(), ModBlocks.ANCIENT_STONE_GLYPHED.get().defaultBlockState(), true);
        BlockPos[] corners = {
                center.offset(-1, 0, -1),
                center.offset(1, 0, -1),
                center.offset(-1, 0, 1),
                center.offset(1, 0, 1)
        };
        for (BlockPos corner : corners) {
            if (random.nextFloat() < 0.7f) {
                setIfReplaceable(level, corner, ModBlocks.ANCIENT_PILLAR.get().defaultBlockState(), true);
            }
        }
    }

    private BlockPos findPillarBase(WorldGenLevel level, BlockPos approx) {
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, approx);
        if (isAirOrReplaceable(level.getBlockState(surface)) && isValidGround(level.getBlockState(surface.below()))) {
            return surface;
        }
        return null;
    }

    private BlockState getBaseBlock(RandomSource random) {
        if (random.nextFloat() < 0.2f) {
            return ModBlocks.ELDRITCH_STONE_TILE.get().defaultBlockState();
        }
        if (random.nextFloat() < 0.5f) {
            return ModBlocks.ANCIENT_STONE_TILE.get().defaultBlockState();
        }
        return ModBlocks.ANCIENT_STONE.get().defaultBlockState();
    }

    private BlockState getPillarBlock(RandomSource random) {
        BlockState state;
        if (random.nextFloat() < 0.15f) {
            state = ModBlocks.ELDRITCH_PILLAR.get().defaultBlockState();
        } else if (random.nextFloat() < 0.5f) {
            state = ModBlocks.ANCIENT_PILLAR.get().defaultBlockState();
        } else {
            state = ModBlocks.ARCANE_PILLAR.get().defaultBlockState();
        }
        if (state.hasProperty(BlockStateProperties.AXIS)) {
            state = state.setValue(BlockStateProperties.AXIS, Direction.Axis.Y);
        }
        return state;
    }

    private static boolean isAirOrReplaceable(BlockState state) {
        return state.isAir() || state.canBeReplaced();
    }

    private static boolean isValidGround(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.STONE) || state.is(Blocks.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    private static void setIfReplaceable(WorldGenLevel level, BlockPos pos, BlockState state, boolean onlyReplaceable) {
        if (!level.ensureCanWrite(pos)) {
            return;
        }
        BlockState existing = level.getBlockState(pos);
        if (!onlyReplaceable || isAirOrReplaceable(existing) || existing.is(BlockTags.DIRT)
                || existing.is(Blocks.GRASS_BLOCK)) {
            if (onlyReplaceable && !isAirOrReplaceable(existing)) {
                return;
            }
            level.setBlock(pos, state, 2);
        }
    }
}
