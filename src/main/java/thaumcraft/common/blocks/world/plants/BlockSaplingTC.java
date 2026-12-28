package thaumcraft.common.blocks.world.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import thaumcraft.Thaumcraft;

/**
 * Sapling blocks for greatwood and silverwood trees.
 */
public class BlockSaplingTC extends SaplingBlock {

    private final ResourceKey<ConfiguredFeature<?, ?>> treeFeature;

    public BlockSaplingTC(ResourceKey<ConfiguredFeature<?, ?>> treeFeature, Properties properties) {
        super(TreeGrower.OAK, properties);
        this.treeFeature = treeFeature;
    }

    public static BlockSaplingTC createGreatwood() {
        return new BlockSaplingTC(
                ResourceKey.create(Registries.CONFIGURED_FEATURE,
                        ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "greatwood_tree")),
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.PLANT)
                        .noCollission()
                        .randomTicks()
                        .instabreak()
                        .sound(SoundType.GRASS));
    }

    public static BlockSaplingTC createSilverwood() {
        return new BlockSaplingTC(
                ResourceKey.create(Registries.CONFIGURED_FEATURE,
                        ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "silverwood_tree")),
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.QUARTZ)
                        .noCollission()
                        .randomTicks()
                        .instabreak()
                        .sound(SoundType.GRASS)
                        .lightLevel(state -> 5));
    }

    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getHolder(treeFeature)
                .ifPresent(holder -> {
                    level.removeBlock(pos, false);
                    if (!holder.value().place(level, level.getChunkSource().getGenerator(), random, pos)) {
                        level.setBlock(pos, state, 3);
                    }
                });
    }
}
