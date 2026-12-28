package thaumcraft.init;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import thaumcraft.Thaumcraft;
import thaumcraft.common.world.structures.BarrowStructure;

/**
 * ModStructures - Registration for all Thaumcraft world generation structures.
 * 
 * In 1.20.1, structures use a multi-part registration system:
 * 
 * 1. StructureType (registered here) - Defines the codec for serialization
 * 2. Structure (defined in datapack JSON) - Configures the specific structure instance
 * 3. StructureSet (defined in datapack JSON) - Controls placement (spacing, separation, biomes)
 * 4. Template Pool (optional, for jigsaw structures) - Defines the structure pieces
 * 
 * Structure JSON files go in:
 * - data/thaumcraft/worldgen/structure/
 * - data/thaumcraft/worldgen/structure_set/
 * - data/thaumcraft/worldgen/template_pool/
 */
public class ModStructures {
    
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = 
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Thaumcraft.MODID);
    
    // ==================== Structure Types ====================
    
    /**
     * Barrow structure type - Ancient burial mound with loot and spawners.
     * 
     * Barrows appear as grass-covered mounds in plains and forest biomes.
     * They contain:
     * - Stone/cobblestone interior
     * - Central chamber with chest (dungeon loot)
     * - Side chambers with skeleton/zombie spawners
     * - Thaumcraft loot crates and urns
     * - Iron bar entrance
     */
    public static final DeferredHolder<StructureType<?>, StructureType<?>> BARROW = 
            STRUCTURE_TYPES.register("barrow", () -> explicitCodec(BarrowStructure.CODEC));
    
    // ==================== Helper Methods ====================
    
    /**
     * Helper to create a StructureType from a codec.
     * This explicit method helps with generic type inference.
     */
    private static <S extends Structure> StructureType<S> explicitCodec(MapCodec<S> codec) {
        return () -> codec;
    }
    
    // ==================== Future Structures ====================
    // 
    // Remaining 1.12 world features:
    // - Eldritch Obelisk, Ancient Stone Circle, and Ruined Tower are registered as features
    // - Cultist portals are entities in Thaumcraft 6, spawned by WorldGenHandler
    // - Tainted Land Formation waits on tainted biome generation
}
