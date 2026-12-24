package thaumcraft.common.world.structures;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import thaumcraft.common.config.ModConfig;

/**
 * Live barrow generator used by the existing biome modifier.
 * Origin Y is resolved to the 1.12 generate position: precipitation/surface height minus 9.
 */
public class BarrowFeature extends Feature<NoneFeatureConfiguration> {

    public BarrowFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateStructures) {
            return false;
        }
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ());
        BlockPos moundOrigin = new BlockPos(origin.getX(), surfaceY - 9, origin.getZ());
        return BarrowGenerator.generate(level, context.random(), moundOrigin);
    }
}
