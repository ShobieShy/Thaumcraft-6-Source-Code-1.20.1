package thaumcraft.common.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import thaumcraft.Thaumcraft;

/**
 * ModConfig - Configuration values for Thaumcraft.
 *
 * Spawn toggles match the 1.12 CONFIG_WORLD keys and default to enabled.
 */
@Mod.EventBusSubscriber(modid = Thaumcraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModConfig {

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue ALLOW_SPAWN_ANGRY_ZOMBIE;
    private static final ForgeConfigSpec.BooleanValue ALLOW_SPAWN_FIRE_BAT;
    private static final ForgeConfigSpec.BooleanValue ALLOW_SPAWN_WISP;
    private static final ForgeConfigSpec.BooleanValue ALLOW_SPAWN_TAINTACLE;
    private static final ForgeConfigSpec.BooleanValue ALLOW_SPAWN_PECH;
    private static final ForgeConfigSpec.BooleanValue ALLOW_SPAWN_ELDER;
    private static final ForgeConfigSpec.BooleanValue ALLOW_CHAMPION_MOBS;
    private static final ForgeConfigSpec.BooleanValue WUSS_MODE;
    private static final ForgeConfigSpec.BooleanValue GENERATE_MAGIC_FOREST;
    private static final ForgeConfigSpec.BooleanValue GENERATE_TREES;
    private static final ForgeConfigSpec.BooleanValue GENERATE_CRYSTALS;
    private static final ForgeConfigSpec.BooleanValue GENERATE_STRUCTURES;
    private static final ForgeConfigSpec.IntValue BIOME_MAGICAL_FOREST_WEIGHT;
    private static final ForgeConfigSpec.IntValue TAINT_SPREAD_AREA;
    private static final ForgeConfigSpec.DoubleValue TAINT_SPREAD_RATE;

    // ==================== World Generation ====================

    /** Area of influence for taint seeds (in blocks) */
    public static int taintSpreadArea = 32;

    /** Taint spread rate (percentage, 0-100) */
    public static float taintSpreadRate = 5.0f;

    /** Enable/disable world generation features */
    public static boolean generateOre = true;
    public static boolean generateCrystals = true;
    public static boolean generateTrees = true;
    public static boolean generateStructures = true;
    public static boolean generateAura = true;

    // ==================== Gameplay ====================

    /** Wuss mode - disables dangerous features like taint spread */
    public static boolean wussMode = false;

    /** Vis regeneration rate multiplier */
    public static float visRegenRate = 1.0f;

    /** Flux dissipation rate multiplier */
    public static float fluxDissipationRate = 1.0f;

    /** Maximum warp before permanent side effects */
    public static int maxPermWarp = 100;

    /** Warp event frequency multiplier */
    public static float warpEventFrequency = 1.0f;

    // ==================== Spawns ====================

    public static boolean allowSpawnAngryZombie = true;
    public static boolean allowSpawnFireBat = true;
    public static boolean allowSpawnWisp = true;
    public static boolean allowSpawnTaintacle = true;
    public static boolean allowSpawnPech = true;
    public static boolean allowSpawnElder = true;
    public static boolean allowChampionMobs = true;
    public static boolean generateMagicForest = true;
    public static int biomeMagicalForestWeight = 5;

    // ==================== Research ====================

    /** Research difficulty multiplier */
    public static float researchDifficulty = 1.0f;

    /** Enable hard-mode research (requires more scanning) */
    public static boolean hardResearch = false;

    // ==================== Golems ====================

    /** Maximum golems per player */
    public static int maxGolemsPerPlayer = 64;

    /** Golem task range multiplier */
    public static float golemRangeMultiplier = 1.0f;

    // ==================== Aura ====================

    /** Base vis per chunk */
    public static int baseVisPerChunk = 500;

    /** Flux rift spawn threshold */
    public static float fluxRiftThreshold = 0.75f;

    // ==================== Performance ====================

    /** Ticks between aura calculations */
    public static int auraTickRate = 20;

    /** Maximum entities affected by area effects */
    public static int maxAreaEffectEntities = 32;

    // ==================== Dimension Settings ====================

    /** Dimensions where Thaumcraft features are disabled */
    public static String[] dimensionBlacklist = {};

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("World and spawn settings").push("world");
        ALLOW_SPAWN_ANGRY_ZOMBIE = builder
                .comment("Allow angry zombies to spawn")
                .define("allowSpawnAngryZombie", true);
        ALLOW_SPAWN_FIRE_BAT = builder
                .comment("Allow fire bats to spawn")
                .define("allowSpawnFireBat", true);
        ALLOW_SPAWN_WISP = builder
                .comment("Allow wisps to spawn")
                .define("allowSpawnWisp", true);
        ALLOW_SPAWN_TAINTACLE = builder
                .comment("Allow taintacles to spawn from taint")
                .define("allowSpawnTaintacle", true);
        ALLOW_SPAWN_PECH = builder
                .comment("Allow pechs to spawn")
                .define("allowSpawnPech", true);
        ALLOW_SPAWN_ELDER = builder
                .comment("Allow elders to spawn")
                .define("allowSpawnElder", true);
        ALLOW_CHAMPION_MOBS = builder
                .comment("Allow champion mobs to spawn")
                .define("allowChampionMobs", true);
        WUSS_MODE = builder
                .comment("Disable dangerous features such as taint spread")
                .define("wussMode", false);
        GENERATE_MAGIC_FOREST = builder
                .comment("Generate Magical Forest in the overworld when TerraBlender is installed")
                .define("generateMagicForest", true);
        BIOME_MAGICAL_FOREST_WEIGHT = builder
                .comment("TerraBlender region weight for Magical Forest")
                .defineInRange("biomeMagicalForestWeight", 5, 0, 100);
        GENERATE_TREES = builder
                .comment("Generate greatwood, silverwood, and related trees")
                .define("generateTrees", true);
        GENERATE_CRYSTALS = builder
                .comment("Generate vis crystal clusters")
                .define("generateCrystals", true);
        GENERATE_STRUCTURES = builder
                .comment("Generate barrows, towers, and other structures")
                .define("generateStructures", true);
        TAINT_SPREAD_AREA = builder
                .comment("Area of influence for taint seeds, in blocks")
                .defineInRange("taintSpreadArea", 32, 0, 128);
        TAINT_SPREAD_RATE = builder
                .comment("Taint spread rate percentage")
                .defineInRange("taintSpreadRate", 5.0, 0.0, 100.0);
        builder.pop();
        SPEC = builder.build();
    }

    /**
     * Check if a dimension allows Thaumcraft features.
     */
    public static boolean isDimensionAllowed(String dimensionName) {
        for (String blacklisted : dimensionBlacklist) {
            if (blacklisted.equals(dimensionName)) {
                return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onConfigLoad(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            bake();
        }
    }

    public static void bake() {
        allowSpawnAngryZombie = ALLOW_SPAWN_ANGRY_ZOMBIE.get();
        allowSpawnFireBat = ALLOW_SPAWN_FIRE_BAT.get();
        allowSpawnWisp = ALLOW_SPAWN_WISP.get();
        allowSpawnTaintacle = ALLOW_SPAWN_TAINTACLE.get();
        allowSpawnPech = ALLOW_SPAWN_PECH.get();
        allowSpawnElder = ALLOW_SPAWN_ELDER.get();
        allowChampionMobs = ALLOW_CHAMPION_MOBS.get();
        wussMode = WUSS_MODE.get();
        generateMagicForest = GENERATE_MAGIC_FOREST.get();
        biomeMagicalForestWeight = BIOME_MAGICAL_FOREST_WEIGHT.get();
        generateTrees = GENERATE_TREES.get();
        generateCrystals = GENERATE_CRYSTALS.get();
        generateStructures = GENERATE_STRUCTURES.get();
        taintSpreadArea = TAINT_SPREAD_AREA.get();
        taintSpreadRate = TAINT_SPREAD_RATE.get().floatValue();
    }

    /**
     * Load configuration from file.
     */
    public static void load() {
        if (SPEC.isLoaded()) {
            bake();
        }
    }

    /**
     * Save configuration to file.
     */
    public static void save() {
        // Forge writes the config file when values change.
    }
}
