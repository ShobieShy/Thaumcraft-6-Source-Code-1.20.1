package thaumcraft.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.world.biomes.MagicalForestBiomeSource;
import thaumcraft.common.world.biomes.OuterLandsBiomeSource;
import thaumcraft.common.world.biomes.OuterLandsChunkGenerator;
import thaumcraft.common.world.structures.BarrowPiece;

/**
 * Registers biome sources, chunk generators, and structure pieces that datapacks reference.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModWorldgen {

    private ModWorldgen() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BIOME_SOURCE, helper -> {
            helper.register(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "magical_forest"), MagicalForestBiomeSource.CODEC);
            helper.register(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "outer_lands"), OuterLandsBiomeSource.CODEC);
        });
        event.register(Registries.CHUNK_GENERATOR, helper ->
                helper.register(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "outer_lands"), OuterLandsChunkGenerator.CODEC));
        event.register(Registries.STRUCTURE_PIECE, helper -> {
            helper.register(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "barrow"), BarrowPiece.TYPE);
        });
    }
}
