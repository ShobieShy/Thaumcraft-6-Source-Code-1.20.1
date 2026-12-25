package thaumcraft.datagen;

import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.Thaumcraft;

@Mod.EventBusSubscriber(modid = Thaumcraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput packOutput = generator.getPackOutput();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
        
        // Block Tags
        // generator.addProvider(event.includeServer(), new ModBlockTagsProvider(packOutput, event.getLookupProvider(), existingFileHelper));
        
        // Item Tags
        // generator.addProvider(event.includeServer(), new ModItemTagsProvider(packOutput, event.getLookupProvider(), existingFileHelper));
        
        // Recipes
        // generator.addProvider(event.includeServer(), new ModRecipeProvider(packOutput));
        
        // Loot Tables
        generator.addProvider(event.includeServer(), new ModLootTableProvider(packOutput));
        
        // Block States & Models
        // generator.addProvider(event.includeClient(), new ModBlockStateProvider(packOutput, existingFileHelper));
        
        // Item Models
        // generator.addProvider(event.includeClient(), new ModItemModelProvider(packOutput, existingFileHelper));
        
        // Sounds
        // generator.addProvider(event.includeClient(), new ModSoundProvider(packOutput, existingFileHelper));
        
        Thaumcraft.LOGGER.info("Thaumcraft data generation setup complete");
    }
}
