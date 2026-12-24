package thaumcraft.common.world.features;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.RegistryObject;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.blocks.world.ore.BlockCrystalTC;
import thaumcraft.common.config.ModConfig;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModBlocks;

/**
 * Vis crystal clusters on cave stone, matching 1.12 {@code ThaumcraftWorldGenerator.generateOres}.
 * Each registered feature keeps a default type; one third of placements use the biome aspect.
 */
public class CrystalClusterFeature extends Feature<NoneFeatureConfiguration> {

    public enum CrystalType {
        AIR(ModBlocks.CRYSTAL_AIR),
        FIRE(ModBlocks.CRYSTAL_FIRE),
        WATER(ModBlocks.CRYSTAL_WATER),
        EARTH(ModBlocks.CRYSTAL_EARTH),
        ORDER(ModBlocks.CRYSTAL_ORDER),
        ENTROPY(ModBlocks.CRYSTAL_ENTROPY);

        private final RegistryObject<Block> block;

        CrystalType(RegistryObject<Block> block) {
            this.block = block;
        }

        public Block getBlock() {
            return block.get();
        }

        public static CrystalType byAspect(Aspect aspect) {
            if (aspect == Aspect.FIRE) {
                return FIRE;
            }
            if (aspect == Aspect.WATER) {
                return WATER;
            }
            if (aspect == Aspect.EARTH) {
                return EARTH;
            }
            if (aspect == Aspect.ORDER) {
                return ORDER;
            }
            if (aspect == Aspect.ENTROPY) {
                return ENTROPY;
            }
            return AIR;
        }
    }

    private final CrystalType crystalType;

    public CrystalClusterFeature(Codec<NoneFeatureConfiguration> codec) {
        this(codec, CrystalType.AIR);
    }

    public CrystalClusterFeature(Codec<NoneFeatureConfiguration> codec, CrystalType type) {
        super(codec);
        this.crystalType = type;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateCrystals) {
            return false;
        }
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();

        CrystalType type = crystalType;
        if (random.nextInt(3) == 0) {
            Holder<Biome> biome = level.getBiome(origin);
            Aspect aspect = BiomeHandler.getRandomBiomeAspect(biome, random);
            if (aspect != null) {
                type = CrystalType.byAspect(aspect);
            }
        }

        Block crystalBlock = type.getBlock();
        if (!(crystalBlock instanceof BlockCrystalTC crystal)) {
            return false;
        }

        int placed = 0;
        for (int xx = -1; xx <= 1; xx++) {
            for (int yy = -1; yy <= 1; yy++) {
                for (int zz = -1; zz <= 1; zz++) {
                    if (random.nextInt(3) == 0) {
                        continue;
                    }
                    BlockPos pos = origin.offset(xx, yy, zz);
                    if (tryPlaceCrystal(level, pos, crystal, random)) {
                        placed++;
                    }
                }
            }
        }
        return placed > 0;
    }

    private boolean tryPlaceCrystal(WorldGenLevel level, BlockPos pos, BlockCrystalTC crystal, RandomSource random) {
        if (!level.ensureCanWrite(pos)) {
            return false;
        }
        BlockState current = level.getBlockState(pos);
        if (!current.isAir() && !current.is(Blocks.CAVE_AIR) && !current.canBeReplaced()) {
            return false;
        }
        if (current.liquid()) {
            return false;
        }
        if (!touchesStone(level, pos)) {
            return false;
        }

        int size = 1 + random.nextInt(3);
        BlockState crystalState = crystal.defaultBlockState()
                .setValue(BlockCrystalTC.SIZE, Math.min(3, size))
                .setValue(BlockCrystalTC.GENERATION, 1);
        if (!crystal.canSurvive(crystalState, level, pos)) {
            return false;
        }
        level.setBlock(pos, crystalState, 2);
        return true;
    }

    private static boolean touchesStone(WorldGenLevel level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockState adjacent = level.getBlockState(pos.relative(dir));
            if (isStone(adjacent)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isStone(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.STONE)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.ANDESITE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE)
                || state.is(Blocks.COBBLESTONE);
    }
}
