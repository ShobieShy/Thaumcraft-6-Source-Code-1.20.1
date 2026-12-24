package thaumcraft.common.world.structures;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import thaumcraft.common.config.ModConfig;
import thaumcraft.init.ModBlocks;

/**
 * Abandoned wizard tower. Respects existing solid blocks except for the
 * foundation footing, and fills loot containers from dungeon loot.
 */
public class RuinedTowerFeature extends Feature<NoneFeatureConfiguration> {

    public RuinedTowerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateStructures) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos groundPos = findGround(level, context.origin());
        if (groundPos == null || level.getBlockState(groundPos).liquid()
                || level.getBlockState(groundPos.above()).liquid()) {
            return false;
        }

        int radius = 3 + random.nextInt(2);
        int height = 8 + random.nextInt(7);
        int collapseDirection = random.nextInt(4);
        float collapseAmount = 0.3f + random.nextFloat() * 0.3f;
        if (!checkSpace(level, groundPos, radius + 2, height + 5)) {
            return false;
        }

        buildFoundation(level, groundPos, radius, random);
        buildWalls(level, groundPos, radius, height, collapseDirection, collapseAmount, random);
        buildFloors(level, groundPos, radius, height, collapseDirection, collapseAmount, random);
        addDecorations(level, groundPos, radius, height, random);
        addVegetation(level, groundPos, radius, height, random);
        return true;
    }

    private BlockPos findGround(WorldGenLevel level, BlockPos pos) {
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        BlockPos ground = surface.below();
        if (ground.getY() <= level.getMinBuildHeight() + 10) {
            return null;
        }
        return level.getBlockState(ground).isSolid() ? ground : null;
    }

    private boolean checkSpace(WorldGenLevel level, BlockPos center, int radius, int height) {
        int solidCount = 0;
        int totalChecks = 0;
        for (int y = 1; y <= height; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + z * z <= radius * radius) {
                        totalChecks++;
                        BlockState state = level.getBlockState(center.offset(x, y, z));
                        if (!state.isAir() && !state.canBeReplaced()) {
                            solidCount++;
                        }
                    }
                }
            }
        }
        return solidCount < totalChecks * 0.3;
    }

    private void buildFoundation(WorldGenLevel level, BlockPos center, int radius, RandomSource random) {
        BlockState arcaneStone = ModBlocks.ARCANE_STONE.get().defaultBlockState();
        BlockState stoneBrick = ModBlocks.ARCANE_STONE_BRICK.get().defaultBlockState();
        int foundRadius = radius + 1;
        for (int x = -foundRadius; x <= foundRadius; x++) {
            for (int z = -foundRadius; z <= foundRadius; z++) {
                if (x * x + z * z <= foundRadius * foundRadius) {
                    BlockPos pos = center.offset(x, 0, z);
                    for (int y = 0; y >= -2; y--) {
                        BlockPos fillPos = pos.above(y);
                        if (level.ensureCanWrite(fillPos) && !level.getBlockState(fillPos).isSolid()) {
                            level.setBlock(fillPos, random.nextBoolean() ? arcaneStone : stoneBrick, 2);
                        }
                    }
                    if (level.ensureCanWrite(pos)) {
                        level.setBlock(pos, stoneBrick, 2);
                    }
                }
            }
        }
    }

    private void buildWalls(WorldGenLevel level, BlockPos center, int radius, int height,
            int collapseDir, float collapseAmount, RandomSource random) {
        BlockState arcaneStone = ModBlocks.ARCANE_STONE.get().defaultBlockState();
        BlockState stoneBrick = ModBlocks.ARCANE_STONE_BRICK.get().defaultBlockState();
        BlockState cobblestone = Blocks.COBBLESTONE.defaultBlockState();
        Direction collapse = Direction.from2DDataValue(collapseDir);

        for (int y = 1; y <= height; y++) {
            float currentCollapse = collapseAmount * ((float) y / height);
            for (int angle = 0; angle < 360; angle += 15) {
                double rad = Math.toRadians(angle);
                int x = (int) Math.round(Math.cos(rad) * radius);
                int z = (int) Math.round(Math.sin(rad) * radius);
                BlockPos wallPos = center.offset(x, y, z);
                if (isInCollapseZone(x, z, collapse, radius, currentCollapse)) {
                    if (random.nextFloat() > currentCollapse * 1.5f) {
                        setIfReplaceable(level, wallPos, random.nextInt(3) == 0 ? cobblestone : stoneBrick);
                    }
                } else {
                    BlockState wallBlock = (y == 1 || y == height || y % 4 == 0)
                            ? arcaneStone
                            : (random.nextInt(10) == 0 ? cobblestone : stoneBrick);
                    setIfReplaceable(level, wallPos, wallBlock);
                }
            }
        }
    }

    private boolean isInCollapseZone(int x, int z, Direction collapse, int radius, float amount) {
        int cx = collapse.getStepX();
        int cz = collapse.getStepZ();
        if (cx != 0) {
            return (x * cx > 0) && Math.abs(x) > radius * (1 - amount);
        }
        return (z * cz > 0) && Math.abs(z) > radius * (1 - amount);
    }

    private void buildFloors(WorldGenLevel level, BlockPos center, int radius, int height,
            int collapseDir, float collapseAmount, RandomSource random) {
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        Direction collapse = Direction.from2DDataValue(collapseDir);
        int floorRadius = radius - 1;
        for (int floorY = 4; floorY < height - 2; floorY += 4) {
            float currentCollapse = collapseAmount * ((float) floorY / height);
            for (int x = -floorRadius; x <= floorRadius; x++) {
                for (int z = -floorRadius; z <= floorRadius; z++) {
                    if (x * x + z * z <= floorRadius * floorRadius) {
                        BlockPos floorPos = center.offset(x, floorY, z);
                        if (isInCollapseZone(x, z, collapse, floorRadius, currentCollapse * 1.2f)) {
                            if (random.nextFloat() > 0.7f) {
                                setIfReplaceable(level, floorPos, planks);
                            }
                        } else {
                            setIfReplaceable(level, floorPos, planks);
                        }
                    }
                }
            }
        }
    }

    private void addDecorations(WorldGenLevel level, BlockPos center, int radius, int height, RandomSource random) {
        addGroundFloorDecorations(level, center, radius, random);
        for (int floorY = 4; floorY < height - 2; floorY += 4) {
            addFloorDecorations(level, center.above(floorY + 1), radius - 1, random);
        }
    }

    private void addGroundFloorDecorations(WorldGenLevel level, BlockPos center, int radius, RandomSource random) {
        int bookshelves = 2 + random.nextInt(3);
        for (int i = 0; i < bookshelves; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int x = (int) Math.round(Math.cos(angle) * (radius - 1));
            int z = (int) Math.round(Math.sin(angle) * (radius - 1));
            BlockPos pos = center.offset(x, 1, z);
            if (setIfReplaceable(level, pos, Blocks.BOOKSHELF.defaultBlockState())
                    && random.nextBoolean()) {
                setIfReplaceable(level, pos.above(), Blocks.BOOKSHELF.defaultBlockState());
            }
        }

        BlockPos cratePos = center.offset(random.nextInt(radius) - radius / 2, 1, random.nextInt(radius) - radius / 2);
        if (random.nextInt(3) == 0) {
            setIfReplaceable(level, cratePos, ModBlocks.LOOT_CRATE_COMMON.get().defaultBlockState());
        } else if (setIfReplaceable(level, cratePos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH))
                && level.getBlockEntity(cratePos) instanceof RandomizableContainerBlockEntity chest) {
            chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, random.nextLong());
        }
    }

    private void addFloorDecorations(WorldGenLevel level, BlockPos floorCenter, int radius, RandomSource random) {
        if (random.nextInt(2) != 0) {
            return;
        }
        BlockPos pos = floorCenter.offset(random.nextInt(radius) - radius / 2, 0, random.nextInt(radius) - radius / 2);
        if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolid()) {
            if (random.nextBoolean()) {
                setIfReplaceable(level, pos, ModBlocks.LOOT_URN_COMMON.get().defaultBlockState());
            } else {
                setIfReplaceable(level, pos, Blocks.BOOKSHELF.defaultBlockState());
            }
        }
    }

    private void addVegetation(WorldGenLevel level, BlockPos center, int radius, int height, RandomSource random) {
        int vineCount = 3 + random.nextInt(5);
        for (int i = 0; i < vineCount; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int x = (int) Math.round(Math.cos(angle) * (radius + 1));
            int z = (int) Math.round(Math.sin(angle) * (radius + 1));
            int startY = 3 + random.nextInt(Math.max(1, height - 3));
            BlockPos vineStart = center.offset(x, startY, z);
            for (int y = 0; y < 2 + random.nextInt(4); y++) {
                BlockPos vinePos = vineStart.below(y);
                if (!level.getBlockState(vinePos).isAir()) {
                    break;
                }
                Direction facing = Direction.fromDelta(-Integer.signum(x), 0, -Integer.signum(z));
                if (facing != null && facing.getAxis().isHorizontal()) {
                    setIfReplaceable(level, vinePos, Blocks.VINE.defaultBlockState()
                            .setValue(VineBlock.getPropertyForFace(facing), true));
                }
            }
        }

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (random.nextInt(8) == 0 && x * x + z * z <= radius * radius) {
                    BlockPos pos = center.offset(x, 1, z);
                    if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolid()) {
                        setIfReplaceable(level, pos, Blocks.FERN.defaultBlockState());
                    }
                }
            }
        }
    }

    private static boolean setIfReplaceable(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.ensureCanWrite(pos)) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        if (existing.isAir() || existing.canBeReplaced()) {
            level.setBlock(pos, state, 2);
            return true;
        }
        return false;
    }
}
