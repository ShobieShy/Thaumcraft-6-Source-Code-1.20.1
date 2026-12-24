package thaumcraft.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.world.biomes.MagicalForestBiomeSource;
import thaumcraft.common.world.biomes.OuterLandsBiomeSource;
import thaumcraft.common.world.biomes.OuterLandsChunkGenerator;
import thaumcraft.common.world.structures.BarrowPiece;

/**
 * Registers biome sources, chunk generators, and structure pieces that datapacks reference.
 */
@Mod.EventBusSubscriber(modid = Thaumcraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModWorldgen {

    private ModWorldgen() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BIOME_SOURCE, helper -> {
            helper.register(new ResourceLocation(Thaumcraft.MODID, "magical_forest"), MagicalForestBiomeSource.CODEC);
            helper.register(new ResourceLocation(Thaumcraft.MODID, "outer_lands"), OuterLandsBiomeSource.CODEC);
        });
        event.register(Registries.CHUNK_GENERATOR, helper ->
                helper.register(new ResourceLocation(Thaumcraft.MODID, "outer_lands"), OuterLandsChunkGenerator.CODEC));
        event.register(Registries.STRUCTURE_PIECE, helper -> {
            helper.register(new ResourceLocation(Thaumcraft.MODID, "barrow"), BarrowPiece.TYPE);
        });
    }
}
