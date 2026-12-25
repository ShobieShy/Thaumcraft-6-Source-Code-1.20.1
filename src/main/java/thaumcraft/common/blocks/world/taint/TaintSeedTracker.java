package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dimension-scoped taint seed positions, bucketed by chunk so spread checks
 * only inspect seeds that can possibly cover the queried block.
 */
final class TaintSeedTracker {

    private static final ConcurrentHashMap<ResourceKey<Level>, DimensionSeeds> SEEDS = new ConcurrentHashMap<>();

    private TaintSeedTracker() {
    }

    static void add(Level level, BlockPos pos) {
        SEEDS.computeIfAbsent(level.dimension(), key -> new DimensionSeeds()).add(pos.immutable());
    }

    static void remove(Level level, BlockPos pos) {
        DimensionSeeds dim = SEEDS.get(level.dimension());
        if (dim != null) {
            dim.remove(pos);
        }
    }

    static List<BlockPos> nearby(Level level, BlockPos pos, int radius) {
        DimensionSeeds dim = SEEDS.get(level.dimension());
        if (dim == null) {
            return List.of();
        }
        return dim.nearby(pos, radius);
    }

    static void clear(ResourceKey<Level> dimension) {
        SEEDS.remove(dimension);
    }

    static void clearAll() {
        SEEDS.clear();
    }

    private static final class DimensionSeeds {
        private final ConcurrentHashMap<Long, Set<BlockPos>> byChunk = new ConcurrentHashMap<>();

        void add(BlockPos pos) {
            byChunk.computeIfAbsent(chunkKey(pos), key -> ConcurrentHashMap.newKeySet()).add(pos);
        }

        void remove(BlockPos pos) {
            long key = chunkKey(pos);
            Set<BlockPos> set = byChunk.get(key);
            if (set != null) {
                set.remove(pos);
                if (set.isEmpty()) {
                    byChunk.remove(key, set);
                }
            }
        }

        List<BlockPos> nearby(BlockPos pos, int radius) {
            int minCX = (pos.getX() - radius) >> 4;
            int maxCX = (pos.getX() + radius) >> 4;
            int minCZ = (pos.getZ() - radius) >> 4;
            int maxCZ = (pos.getZ() + radius) >> 4;
            List<BlockPos> out = new ArrayList<>();
            for (int cx = minCX; cx <= maxCX; cx++) {
                for (int cz = minCZ; cz <= maxCZ; cz++) {
                    Set<BlockPos> set = byChunk.get(ChunkPos.asLong(cx, cz));
                    if (set != null && !set.isEmpty()) {
                        out.addAll(set);
                    }
                }
            }
            return out;
        }

        private static long chunkKey(BlockPos pos) {
            return ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        }
    }
}
