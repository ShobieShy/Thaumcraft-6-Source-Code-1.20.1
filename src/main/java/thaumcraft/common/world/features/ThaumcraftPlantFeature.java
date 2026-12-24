package thaumcraft.common.world.features;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import thaumcraft.init.ModBlocks;

import java.util.function.Supplier;

/**
 * Cluster placement for shimmerleaf, cinderpearl, and vishroom.
 * Matches 1.12 {@code WorldGenCustomFlowers} scatter, with plant-specific soil.
 */
public class ThaumcraftPlantFeature extends Feature<NoneFeatureConfiguration> {

    public enum PlantType {
        CINDERPEARL(() -> ModBlocks.CINDERPEARL.get()),
        SHIMMERLEAF(() -> ModBlocks.SHIMMERLEAF.get()),
        VISHROOM(() -> ModBlocks.VISHROOM.get());

        private final Supplier<Block> blockSupplier;

        PlantType(Supplier<Block> blockSupplier) {
            this.blockSupplier = blockSupplier;
        }

        public Block getBlock() {
            return blockSupplier.get();
        }
    }

    private final PlantType plantType;

    public ThaumcraftPlantFeature(Codec<NoneFeatureConfiguration> codec, PlantType plantType) {
        super(codec);
        this.plantType = plantType;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return generatePlantCluster(context.level(), context.random(), context.origin(), plantType);
    }

    public static boolean generatePlantCluster(WorldGenLevel level, RandomSource random,
            BlockPos origin, PlantType type) {
        int placed = 0;
        for (int i = 0; i < 18; i++) {
            int x = origin.getX() + random.nextInt(8) - random.nextInt(8);
            int y = origin.getY() + random.nextInt(4) - random.nextInt(4);
            int z = origin.getZ() + random.nextInt(8) - random.nextInt(8);
            if (tryPlace(level, new BlockPos(x, y, z), type)) {
                placed++;
            }
        }
        return placed > 0;
    }

    private static boolean tryPlace(WorldGenLevel level, BlockPos pos, PlantType type) {
        if (!level.ensureCanWrite(pos) || !level.getBlockState(pos).isAir()) {
            return false;
        }
        BlockState ground = level.getBlockState(pos.below());
        if (!canStay(type, ground, level, pos)) {
            return false;
        }
        level.setBlock(pos, type.getBlock().defaultBlockState(), 2);
        return true;
    }

    private static boolean canStay(PlantType type, BlockState ground, WorldGenLevel level, BlockPos pos) {
        return switch (type) {
            case CINDERPEARL -> ground.is(Blocks.SAND) || ground.is(Blocks.RED_SAND)
                    || ground.is(BlockTags.DIRT) || ground.is(Blocks.GRASS_BLOCK)
                    || ground.is(BlockTags.TERRACOTTA);
            case SHIMMERLEAF -> ground.is(Blocks.GRASS_BLOCK) || ground.is(BlockTags.DIRT);
            case VISHROOM -> (ground.is(Blocks.GRASS_BLOCK) || ground.is(BlockTags.DIRT)
                    || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.GRAVEL)
                    || ground.is(Blocks.MYCELIUM)) && hasCeiling(level, pos);
        };
    }

    private static boolean hasCeiling(WorldGenLevel level, BlockPos pos) {
        for (int y = pos.getY() + 1; y < pos.getY() + 32 && y < level.getMaxBuildHeight(); y++) {
            BlockState state = level.getBlockState(new BlockPos(pos.getX(), y, pos.getZ()));
            if (!state.isAir() && !state.canBeReplaced()) {
                return true;
            }
        }
        return false;
    }
}
