package thaumcraft.common.world.structures;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import thaumcraft.common.config.ModConfig;
import thaumcraft.init.ModBlocks;

/**
 * Rare overworld eldritch obelisk. Avoids water and only replaces air or plants
 * above a solid surface.
 */
public class EldritchObeliskFeature extends Feature<NoneFeatureConfiguration> {

    public EldritchObeliskFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!ModConfig.generateStructures) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos groundPos = findGround(level, context.origin());
        if (groundPos == null || level.getBlockState(groundPos).liquid()
                || level.getBlockState(groundPos.above()).liquid()) {
            return false;
        }

        for (int y = 1; y <= 15; y++) {
            BlockState state = level.getBlockState(groundPos.above(y));
            if (!state.isAir() && !state.canBeReplaced()) {
                return false;
            }
        }

        int height = 10 + random.nextInt(6);
        buildBase(level, groundPos);
        buildPillar(level, groundPos, height, random);
        buildTop(level, groundPos.above(height));
        scatterDebris(level, groundPos, random);
        return true;
    }

    private BlockPos findGround(WorldGenLevel level, BlockPos pos) {
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        BlockPos ground = surface.below();
        if (ground.getY() <= level.getMinBuildHeight() + 10) {
            return null;
        }
        BlockState state = level.getBlockState(ground);
        if (state.isSolid() && (surface.isAir() || level.getBlockState(surface).canBeReplaced()
                || level.getBlockState(surface).isAir())) {
            return ground;
        }
        return state.isSolid() ? ground : null;
    }

    private void buildBase(WorldGenLevel level, BlockPos center) {
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        BlockState eldritchStone = ModBlocks.ELDRITCH_STONE_TILE.get().defaultBlockState();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockPos pos = center.offset(x, 0, z);
                if (Math.abs(x) == 2 && Math.abs(z) == 2) {
                    setSolid(level, pos, eldritchStone);
                    setIfReplaceable(level, pos.above(), eldritchStone);
                } else if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                    setSolid(level, pos, obsidian);
                } else {
                    setSolid(level, pos, eldritchStone);
                }
            }
        }
    }

    private void buildPillar(WorldGenLevel level, BlockPos base, int height, RandomSource random) {
        BlockState eldritchStone = ModBlocks.ELDRITCH_STONE_TILE.get().defaultBlockState();
        BlockState pillar = ModBlocks.ELDRITCH_PILLAR.get().defaultBlockState();
        BlockState ancientStone = ModBlocks.ANCIENT_STONE.get().defaultBlockState();
        for (int y = 1; y <= height; y++) {
            BlockPos pos = base.above(y);
            if (y % 3 == 0) {
                setIfReplaceable(level, pos.north(), ancientStone);
                setIfReplaceable(level, pos.south(), ancientStone);
                setIfReplaceable(level, pos.east(), ancientStone);
                setIfReplaceable(level, pos.west(), ancientStone);
            }
            setIfReplaceable(level, pos, pillar);
        }
        for (int y = 1; y <= 3; y++) {
            float widen = (4 - y) * 0.3f;
            if (random.nextFloat() < widen) {
                setIfReplaceable(level, base.above(y).north(), eldritchStone);
            }
            if (random.nextFloat() < widen) {
                setIfReplaceable(level, base.above(y).south(), eldritchStone);
            }
            if (random.nextFloat() < widen) {
                setIfReplaceable(level, base.above(y).east(), eldritchStone);
            }
            if (random.nextFloat() < widen) {
                setIfReplaceable(level, base.above(y).west(), eldritchStone);
            }
        }
    }

    private void buildTop(WorldGenLevel level, BlockPos top) {
        BlockState pillar = ModBlocks.ELDRITCH_PILLAR.get().defaultBlockState();
        BlockState ancientStone = ModBlocks.ANCIENT_STONE.get().defaultBlockState();
        setIfReplaceable(level, top.north(), ancientStone);
        setIfReplaceable(level, top.south(), ancientStone);
        setIfReplaceable(level, top.east(), ancientStone);
        setIfReplaceable(level, top.west(), ancientStone);
        setIfReplaceable(level, top.above(), pillar);
        setIfReplaceable(level, top.above(2), pillar);
        setIfReplaceable(level, top.above(3), ancientStone);
    }

    private void scatterDebris(WorldGenLevel level, BlockPos center, RandomSource random) {
        BlockState arcaneStone = ModBlocks.ARCANE_STONE.get().defaultBlockState();
        BlockState eldritchStone = ModBlocks.ELDRITCH_STONE_TILE.get().defaultBlockState();
        int radius = 4 + random.nextInt(3);
        int debrisCount = 3 + random.nextInt(4);
        for (int i = 0; i < debrisCount; i++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                continue;
            }
            BlockPos debrisPos = center.offset(dx, 0, dz);
            for (int y = 3; y >= -3; y--) {
                BlockPos checkPos = debrisPos.above(y);
                if (level.getBlockState(checkPos.below()).isSolid() && level.getBlockState(checkPos).isAir()) {
                    if (random.nextBoolean()) {
                        setIfReplaceable(level, checkPos, arcaneStone);
                    } else {
                        setIfReplaceable(level, checkPos, eldritchStone);
                        if (random.nextInt(3) == 0) {
                            setIfReplaceable(level, checkPos.above(), eldritchStone);
                        }
                    }
                    break;
                }
            }
        }
    }

    private static void setSolid(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.ensureCanWrite(pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    private static void setIfReplaceable(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.ensureCanWrite(pos)) {
            return;
        }
        BlockState existing = level.getBlockState(pos);
        if (existing.isAir() || existing.canBeReplaced()) {
            level.setBlock(pos, state, 2);
        }
    }
}
