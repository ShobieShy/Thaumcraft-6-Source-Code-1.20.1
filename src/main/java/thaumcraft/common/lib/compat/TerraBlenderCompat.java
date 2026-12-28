package thaumcraft.common.lib.compat;

import net.neoforged.fml.ModList;
import thaumcraft.Thaumcraft;
import thaumcraft.common.config.ModConfig;

/**
 * Optional TerraBlender integration. Magical Forest stays absent from the overworld
 * when TerraBlender is not installed; the biome source codec remains available to datapacks.
 */
public final class TerraBlenderCompat {

    private TerraBlenderCompat() {
    }

    public static void registerRegions() {
        if (!ModConfig.generateMagicForest || !ModList.get().isLoaded("terrablender")) {
            return;
        }
        try {
            Registrar.register();
        } catch (NoClassDefFoundError | NoSuchMethodError e) {
            Thaumcraft.LOGGER.warn("TerraBlender is present but Magical Forest region registration failed", e);
        }
    }

    private static final class Registrar {
        private static void register() {
            terrablender.api.Regions.register(new MagicalForestTerraRegion());
            Thaumcraft.LOGGER.info("Registered Magical Forest TerraBlender region");
        }
    }

    private static final class MagicalForestTerraRegion extends terrablender.api.Region {
        private MagicalForestTerraRegion() {
            super(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "overworld"),
                    terrablender.api.RegionType.OVERWORLD,
                    Math.max(0, ModConfig.biomeMagicalForestWeight));
        }

        @Override
        public void addBiomes(net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> registry,
                              java.util.function.Consumer<com.mojang.datafixers.util.Pair<net.minecraft.world.level.biome.Climate.ParameterPoint,
                                      net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>>> mapper) {
            this.addModifiedVanillaOverworldBiomes(mapper, builder -> {
                builder.replaceBiome(net.minecraft.world.level.biome.Biomes.FOREST, thaumcraft.common.world.biomes.BiomeHandler.MAGICAL_FOREST);
                builder.replaceBiome(net.minecraft.world.level.biome.Biomes.FLOWER_FOREST, thaumcraft.common.world.biomes.BiomeHandler.MAGICAL_FOREST);
                builder.replaceBiome(net.minecraft.world.level.biome.Biomes.BIRCH_FOREST, thaumcraft.common.world.biomes.BiomeHandler.MAGICAL_FOREST);
                builder.replaceBiome(net.minecraft.world.level.biome.Biomes.DARK_FOREST, thaumcraft.common.world.biomes.BiomeHandler.MAGICAL_FOREST);
                builder.replaceBiome(net.minecraft.world.level.biome.Biomes.TAIGA, thaumcraft.common.world.biomes.BiomeHandler.MAGICAL_FOREST);
                builder.replaceBiome(net.minecraft.world.level.biome.Biomes.PLAINS, thaumcraft.common.world.biomes.BiomeHandler.MAGICAL_FOREST);
            });
        }
    }
}
