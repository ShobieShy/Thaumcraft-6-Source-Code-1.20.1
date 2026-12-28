package thaumcraft.common.world.structures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import thaumcraft.init.ModBlocks;

/**
 * Places the 1.12 barrow mound schematic plus loot, trapped-chest trap, and spawners.
 */
public final class BarrowGenerator {

    private BarrowGenerator() {}

    public static boolean canGenerate(WorldGenLevel level, BlockPos origin) {
        return locationIsValidSpawn(level, origin.offset(9, 9, 9))
                && locationIsValidSpawn(level, origin.offset(0, 9, 0))
                && locationIsValidSpawn(level, origin.offset(18, 9, 0))
                && locationIsValidSpawn(level, origin.offset(18, 9, 18))
                && locationIsValidSpawn(level, origin.offset(0, 9, 18));
    }

    public static boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin) {
        if (!canGenerate(level, origin)) {
            return false;
        }
        BarrowSchematic.place(level, origin);
        placeLoot(level, random, origin);
        placeSpawners(level, random, origin);
        return true;
    }

    /**
     * 1.12 {@code WorldGenMound.LocationIsValidSpawn}.
     */
    public static boolean locationIsValidSpawn(WorldGenLevel level, BlockPos pos) {
        int distanceToAir = 0;
        while (!level.isEmptyBlock(pos.above(distanceToAir)) && distanceToAir < 3) {
            distanceToAir++;
        }
        if (distanceToAir > 2) {
            return false;
        }
        BlockPos surface = pos.above(distanceToAir - 1);
        if (!level.isEmptyBlock(surface.above())) {
            return false;
        }
        BlockState state = level.getBlockState(surface);
        BlockState below = level.getBlockState(surface.below());
        if (isValidSpawnBlock(state)) {
            return true;
        }
        return (state.is(Blocks.SNOW) || state.is(Blocks.SHORT_GRASS)) && isValidSpawnBlock(below);
    }

    private static boolean isValidSpawnBlock(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT);
    }

    private static void placeLoot(WorldGenLevel level, RandomSource random, BlockPos origin) {
        placeLootContainer(level, random, origin.offset(9, 1, 7));
        placeLootContainer(level, random, origin.offset(9, 1, 11));

        boolean trapped = random.nextInt(3) == 0;
        BlockPos chestPos = origin.offset(10, 1, 9);
        if (!level.ensureCanWrite(chestPos)) {
            return;
        }
        BlockState chestState = (trapped ? Blocks.TRAPPED_CHEST : Blocks.CHEST).defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.WEST);
        level.setBlock(chestPos, chestState, 2);
        if (level.getBlockEntity(chestPos) instanceof RandomizableContainerBlockEntity chest) {
            chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, random.nextLong());
        }
        if (trapped) {
            BlockPos tntPos = origin.offset(10, -1, 9);
            if (level.ensureCanWrite(tntPos)) {
                level.setBlock(tntPos, Blocks.TNT.defaultBlockState(), 2);
            }
        }
    }

    private static void placeLootContainer(WorldGenLevel level, RandomSource random, BlockPos pos) {
        if (!level.ensureCanWrite(pos)) {
            return;
        }
        float rarity = random.nextFloat();
        int tier = rarity < 0.1f ? 2 : (rarity < 0.33f ? 1 : 0);
        boolean crate = random.nextFloat() < 0.3f;
        BlockState loot = switch (tier) {
            case 2 -> (crate ? ModBlocks.LOOT_CRATE_RARE : ModBlocks.LOOT_URN_RARE).get().defaultBlockState();
            case 1 -> (crate ? ModBlocks.LOOT_CRATE_UNCOMMON : ModBlocks.LOOT_URN_UNCOMMON).get().defaultBlockState();
            default -> (crate ? ModBlocks.LOOT_CRATE_COMMON : ModBlocks.LOOT_URN_COMMON).get().defaultBlockState();
        };
        level.setBlock(pos, loot, 2);
    }

    private static void placeSpawners(WorldGenLevel level, RandomSource random, BlockPos origin) {
        placeSpawner(level, random, origin.offset(4, 5, 4), EntityType.SKELETON);
        placeSpawner(level, random, origin.offset(4, 5, 14), EntityType.ZOMBIE);
    }

    private static void placeSpawner(WorldGenLevel level, RandomSource random, BlockPos pos, EntityType<?> type) {
        if (!level.ensureCanWrite(pos)) {
            return;
        }
        level.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), 2);
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(type, random);
        }
    }
}
