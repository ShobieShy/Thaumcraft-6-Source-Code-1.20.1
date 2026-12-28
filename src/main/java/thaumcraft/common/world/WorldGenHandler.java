package thaumcraft.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.common.config.ModConfig;
import thaumcraft.common.entities.monster.cult.EntityCultistPortalLesser;
import thaumcraft.init.ModEntities;

/**
 * Restores 1.12 overworld surface generation that is not a placed feature:
 * lesser cultist portals spawned as entities on new chunks.
 *
 * 1.12 rates: barrow 1/100 (now a feature), otherwise lesser portal 1/500.
 * Server-side only.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.GAME)
public class WorldGenHandler {

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (!ModConfig.generateStructures || level.isFlat()) {
            return;
        }

        ChunkAccess chunk = event.getChunk();
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;
        RandomSource random = RandomSource.create(level.getSeed() ^ (chunkX * 341873128712L + chunkZ * 132897987541L));

        // Keep 1.12 ordering: 1/100 barrow, otherwise 1/500 portal.
        if (random.nextInt(100) == 0) {
            return;
        }
        if (random.nextInt(500) != 0) {
            return;
        }

        int x = chunkX * 16 + 8 + random.nextInt(9) - 4;
        int z = chunkZ * 16 + 8 + random.nextInt(9) - 4;
        // ChunkEvent.Load runs before the chunk is full. Asking the level for a
        // heightmap here re-enters chunk loading and deadlocks the server thread.
        int surfaceY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        BlockPos surface = new BlockPos(x, surfaceY, z);
        BlockPos ground = surface.below();
        if (ground.getY() >= level.getMaxBuildHeight()) {
            return;
        }

        BlockState groundState = chunk.getBlockState(ground);
        if (!isSuitablePortalGround(level, ground, groundState)) {
            return;
        }

        EntityCultistPortalLesser portal = new EntityCultistPortalLesser(ModEntities.CULTIST_PORTAL_LESSER.get(), level);
        portal.moveTo(ground.getX() + 0.5, surface.getY(), ground.getZ() + 0.5, random.nextInt(360), 0.0f);
        // Local difficulty looks up neighboring chunks and deadlocks during ChunkEvent.Load.
        portal.finalizeSpawn(level, new DifficultyInstance(level.getDifficulty(), 0L, 0L, 0.0F),
                MobSpawnType.CHUNK_GENERATION, null, null);
        level.addFreshEntity(portal);
    }

    private static boolean isSuitablePortalGround(Level level, BlockPos ground, BlockState groundState) {
        MapColor color = groundState.getMapColor(level, ground);
        return groundState.is(BlockTags.DIRT)
                || groundState.is(BlockTags.BASE_STONE_OVERWORLD)
                || groundState.is(BlockTags.SAND)
                || color == MapColor.SNOW
                || color == MapColor.DIRT
                || color == MapColor.STONE
                || color == MapColor.SAND
                || color == MapColor.GRASS;
    }
}
