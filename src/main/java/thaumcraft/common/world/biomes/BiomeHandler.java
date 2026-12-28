package thaumcraft.common.world.biomes;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.common.Tags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aura modifiers, biome aspects, and greatwood chances.
 * Lookups use biome holders and tags, matching 1.12 BiomeDictionary averaging.
 */
public class BiomeHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(BiomeHandler.class);

    public static final ResourceKey<Biome> EERIE = ResourceKey.create(
            Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "eerie"));
    public static final ResourceKey<Biome> MAGICAL_FOREST = ResourceKey.create(
            Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "magical_forest"));
    public static final ResourceKey<Biome> ELDRITCH = ResourceKey.create(
            Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "eldritch"));

    public static final TagKey<Biome> IS_THAUMCRAFT = TagKey.create(
            Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "is_thaumcraft"));
    public static final TagKey<Biome> IS_MAGICAL = TagKey.create(
            Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "is_magical"));
    public static final TagKey<Biome> IS_TAINTED = TagKey.create(
            Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "is_tainted"));

    public record BiomeInfo(float auraModifier, Aspect aspect, boolean supportsGreatwood, float greatwoodChance) {}

    private static final Map<TagKey<Biome>, BiomeInfo> BIOME_TAG_INFO = new HashMap<>();
    private static final Map<ResourceKey<Biome>, BiomeInfo> BIOME_SPECIFIC_INFO = new HashMap<>();
    private static final Map<ResourceKey<Biome>, Integer> BIOME_BLACKLIST = new HashMap<>();
    private static final Map<ResourceLocation, Integer> DIMENSION_BLACKLIST = new HashMap<>();

    public static void registerBiomeInfo() {
        if (!BIOME_TAG_INFO.isEmpty() || !BIOME_SPECIFIC_INFO.isEmpty()) {
            return;
        }
        LOGGER.info("Registering Thaumcraft biome info");

        registerTagInfo(BiomeTags.IS_OCEAN, 0.33f, Aspect.WATER, false, 0.0f);
        registerTagInfo(BiomeTags.IS_RIVER, 0.4f, Aspect.WATER, false, 0.0f);
        registerTagInfo(BiomeTags.IS_BEACH, 0.3f, Aspect.EARTH, false, 0.0f);
        registerTagInfo(BiomeTags.IS_NETHER, 0.125f, Aspect.FIRE, false, 0.0f);
        registerTagInfo(BiomeTags.IS_BADLANDS, 0.33f, Aspect.FIRE, false, 0.0f);
        registerTagInfo(BiomeTags.IS_TAIGA, 0.33f, Aspect.EARTH, true, 0.2f);
        registerTagInfo(BiomeTags.IS_FOREST, 0.5f, Aspect.EARTH, true, 1.0f);
        registerTagInfo(BiomeTags.IS_JUNGLE, 0.6f, Aspect.EARTH, false, 0.0f);
        registerTagInfo(BiomeTags.IS_MOUNTAIN, 0.3f, Aspect.AIR, false, 0.0f);
        registerTagInfo(BiomeTags.IS_HILL, 0.33f, Aspect.AIR, false, 0.0f);
        registerTagInfo(BiomeTags.IS_SAVANNA, 0.25f, Aspect.AIR, true, 0.2f);
        registerTagInfo(BiomeTags.IS_END, 0.125f, Aspect.AIR, false, 0.0f);

        registerTagInfo(Tags.Biomes.IS_PLAINS, 0.3f, Aspect.AIR, true, 0.2f);
        registerTagInfo(Tags.Biomes.IS_SWAMP, 0.5f, Aspect.ENTROPY, true, 0.2f);
        registerTagInfo(Tags.Biomes.IS_SNOWY, 0.25f, Aspect.ORDER, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_COLD, 0.25f, Aspect.ORDER, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_HOT, 0.33f, Aspect.FIRE, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_DRY, 0.25f, Aspect.FIRE, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_WET, 0.4f, Aspect.WATER, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_SANDY, 0.25f, Aspect.EARTH, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_DENSE_VEGETATION, 0.4f, Aspect.ORDER, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_SPARSE_VEGETATION, 0.2f, Aspect.ENTROPY, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_CONIFEROUS_TREE, 0.33f, Aspect.EARTH, true, 0.2f);
        registerTagInfo(Tags.Biomes.IS_SPOOKY, 0.5f, Aspect.FIRE, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_DEAD, 0.1f, Aspect.ENTROPY, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_WASTELAND, 0.125f, Aspect.ENTROPY, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_LUSH, 0.5f, Aspect.WATER, true, 0.5f);
        registerTagInfo(Tags.Biomes.IS_MUSHROOM, 0.75f, Aspect.ORDER, false, 0.0f);
        registerTagInfo(Tags.Biomes.IS_MAGICAL, 0.75f, Aspect.ORDER, true, 1.0f);
        registerTagInfo(IS_MAGICAL, 0.75f, Aspect.ORDER, true, 1.0f);

        registerBiomeInfo(MAGICAL_FOREST, 1.5f, Aspect.ORDER, true, 1.0f);
        registerBiomeInfo(EERIE, 0.75f, Aspect.ENTROPY, false, 0.0f);
        registerBiomeInfo(ELDRITCH, 0.25f, Aspect.ENTROPY, false, 0.0f);

        registerBiomeInfo(Biomes.PLAINS, 0.3f, Aspect.AIR, true, 0.2f);
        registerBiomeInfo(Biomes.SUNFLOWER_PLAINS, 0.35f, Aspect.AIR, true, 0.2f);
        registerBiomeInfo(Biomes.MEADOW, 0.4f, Aspect.AIR, true, 0.3f);
        registerBiomeInfo(Biomes.SWAMP, 0.5f, Aspect.ENTROPY, true, 0.2f);
        registerBiomeInfo(Biomes.MANGROVE_SWAMP, 0.5f, Aspect.ENTROPY, false, 0.0f);
        registerBiomeInfo(Biomes.MUSHROOM_FIELDS, 0.75f, Aspect.ORDER, false, 0.0f);
        registerBiomeInfo(Biomes.LUSH_CAVES, 0.5f, Aspect.WATER, false, 0.0f);
    }

    private static void ensureRegistered() {
        if (BIOME_TAG_INFO.isEmpty() && BIOME_SPECIFIC_INFO.isEmpty()) {
            registerBiomeInfo();
        }
    }

    public static void registerTagInfo(TagKey<Biome> tag, float auraModifier, Aspect aspect,
            boolean supportsGreatwood, float greatwoodChance) {
        BIOME_TAG_INFO.put(tag, new BiomeInfo(auraModifier, aspect, supportsGreatwood, greatwoodChance));
    }

    public static void registerBiomeInfo(ResourceKey<Biome> biome, float auraModifier, Aspect aspect,
            boolean supportsGreatwood, float greatwoodChance) {
        BIOME_SPECIFIC_INFO.put(biome, new BiomeInfo(auraModifier, aspect, supportsGreatwood, greatwoodChance));
    }

    public static void addDimBlacklist(ResourceLocation dimension, int level) {
        DIMENSION_BLACKLIST.put(dimension, level);
    }

    public static int getDimBlacklist(ResourceLocation dimension) {
        return DIMENSION_BLACKLIST.getOrDefault(dimension, -1);
    }

    public static void addBiomeBlacklist(ResourceKey<Biome> biome, int level) {
        BIOME_BLACKLIST.put(biome, level);
    }

    public static int getBiomeBlacklist(Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> BIOME_BLACKLIST.getOrDefault(key, -1)).orElse(-1);
    }

    public static float getAuraModifier(Holder<Biome> biome) {
        ensureRegistered();
        BiomeInfo specific = specificInfo(biome);
        if (specific != null) {
            return specific.auraModifier();
        }

        float total = 0.0f;
        int count = 0;
        for (BiomeInfo info : matchingTagInfos(biome)) {
            total += info.auraModifier();
            count++;
        }
        return count > 0 ? total / count : 0.5f;
    }

    public static Aspect getBiomeAspect(Holder<Biome> biome) {
        return getRandomBiomeAspect(biome, null);
    }

    /**
     * 1.12 {@code getRandomBiomeTag}: pick a matching type at random.
     * A null random returns the first match for callers that only need one aspect.
     */
    public static Aspect getRandomBiomeAspect(Holder<Biome> biome, RandomSource random) {
        ensureRegistered();
        BiomeInfo specific = specificInfo(biome);
        if (specific != null) {
            return specific.aspect();
        }
        List<BiomeInfo> matches = matchingTagInfos(biome);
        if (matches.isEmpty()) {
            return null;
        }
        if (random == null || matches.size() == 1) {
            return matches.get(0).aspect();
        }
        return matches.get(random.nextInt(matches.size())).aspect();
    }

    public static float getGreatwoodChance(Holder<Biome> biome) {
        ensureRegistered();
        BiomeInfo specific = specificInfo(biome);
        if (specific != null) {
            return specific.supportsGreatwood() ? specific.greatwoodChance() : 0.0f;
        }
        for (BiomeInfo info : matchingTagInfos(biome)) {
            if (info.supportsGreatwood()) {
                return info.greatwoodChance();
            }
        }
        return 0.0f;
    }

    public static boolean isMagicalBiome(Holder<Biome> biome) {
        return biome.is(IS_MAGICAL) || biome.is(IS_THAUMCRAFT) || biome.is(Tags.Biomes.IS_MAGICAL);
    }

    public static boolean isTaintedBiome(Holder<Biome> biome) {
        return biome.is(IS_TAINTED);
    }

    public static boolean isMagicalForest(Holder<Biome> biome) {
        return biome.is(MAGICAL_FOREST);
    }

    public static boolean isEerie(Holder<Biome> biome) {
        return biome.is(EERIE);
    }

    public static boolean isEldritch(Holder<Biome> biome) {
        return biome.is(ELDRITCH);
    }

    private static BiomeInfo specificInfo(Holder<Biome> biome) {
        return biome.unwrapKey().map(BIOME_SPECIFIC_INFO::get).orElse(null);
    }

    private static List<BiomeInfo> matchingTagInfos(Holder<Biome> biome) {
        List<BiomeInfo> matches = new ArrayList<>();
        for (Map.Entry<TagKey<Biome>, BiomeInfo> entry : BIOME_TAG_INFO.entrySet()) {
            if (biome.is(entry.getKey())) {
                matches.add(entry.getValue());
            }
        }
        return matches;
    }
}
