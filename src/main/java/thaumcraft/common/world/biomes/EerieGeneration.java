package thaumcraft.common.world.biomes;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/**
 * Eerie generation policy matching 1.12.
 *
 * 1.12 registered {@code thaumcraft:eerie} and gave it MAGICAL/SPOOKY dictionary
 * types, but {@code Registrar.registerBiomes} never added it to
 * {@code BiomeManager}. Eerie therefore did not generate as an overworld biome.
 * It remains available for taint conversion, commands, and data packs.
 */
public final class EerieGeneration {

    private EerieGeneration() {}

    /** 1.12 did not inject Eerie into natural overworld generation. */
    public static boolean generatesNaturally() {
        return false;
    }

    public static boolean isEerie(Holder<Biome> biome) {
        return biome.is(BiomeHandler.EERIE);
    }
}
