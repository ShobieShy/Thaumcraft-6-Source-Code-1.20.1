package thaumcraft.common.world.biomes;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

/**
 * Deterministic Magical Forest placement helper for overworld injection.
 *
 * 1.12 added Magical Forest to {@code BiomeManager} warm and cool lists with
 * weight {@code biomeMagicalForestWeight} (default 5). This helper approximates
 * that rarity without Terrablender: climate-suitable biomes can be replaced
 * when a hashed region roll succeeds.
 */
public final class MagicalForestRegion {

    /** Default 1.12 weight. Higher values make forests more common. */
    public static final int DEFAULT_WEIGHT = 5;

    private MagicalForestRegion() {}

    public static boolean canReplace(Holder<Biome> biome) {
        if (biome.is(BiomeHandler.MAGICAL_FOREST) || biome.is(BiomeHandler.EERIE) || biome.is(BiomeHandler.ELDRITCH)) {
            return false;
        }
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH)
                || biome.is(BiomeTags.IS_NETHER) || biome.is(BiomeTags.IS_END) || biome.is(BiomeTags.IS_BADLANDS)
                || biome.is(Tags.Biomes.IS_SNOWY) || biome.is(Tags.Biomes.IS_MUSHROOM)) {
            return false;
        }
        return biome.is(BiomeTags.IS_FOREST)
                || biome.is(BiomeTags.IS_TAIGA)
                || biome.is(Tags.Biomes.IS_PLAINS)
                || biome.is(BiomeTags.IS_HILL)
                || biome.is(Tags.Biomes.IS_DENSE_VEGETATION);
    }

    /**
     * Region size is 4 biome cells (about 16 chunks). One cell in a qualifying
     * region becomes Magical Forest when the weight roll succeeds.
     */
    public static boolean shouldInject(long seed, int quartX, int quartZ, Holder<Biome> original, int weight) {
        if (weight <= 0 || !canReplace(original)) {
            return false;
        }
        int regionX = Math.floorDiv(quartX, 4);
        int regionZ = Math.floorDiv(quartZ, 4);
        long hash = seed;
        hash = hash * 6364136223846793005L + regionX;
        hash = hash * 6364136223846793005L + regionZ;
        hash ^= hash >>> 33;
        int roll = (int) Math.floorMod(hash, 100);
        if (roll >= weight) {
            return false;
        }
        int local = (int) Math.floorMod(hash >>> 8, 16);
        int cell = Math.floorMod(quartX, 4) + Math.floorMod(quartZ, 4) * 4;
        return cell == local;
    }
}
