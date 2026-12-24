package thaumcraft.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.Thaumcraft;
import thaumcraft.common.config.ModConfig;
import thaumcraft.common.entities.monster.cult.EntityCultistPortalLesser;
import thaumcraft.init.ModEntities;

/**
 * Restores 1.12 overworld surface generation that is not a structure:
 * lesser cultist portals spawned as entities on new chunks.
 *
 * Cultist portals are entities in Thaumcraft 6, not structures.
 */
@Mod.EventBusSubscriber(modid = Thaumcraft.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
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
        if (!ModConfig.generateStructures) {
            return;
        }
        if (level.isFlat()) {
            return;
        }

        int chunkX = event.getChunk().getPos().x;
        int chunkZ = event.getChunk().getPos().z;
        var random = level.random;

        // 1.12 generated a barrow at 1/100, otherwise a lesser cultist portal at 1/500.
        // Barrows are already placed as a feature; only the portal entity spawn was missing.
        if (random.nextInt(100) == 0) {
            return;
        }
        if (random.nextInt(500) != 0) {
            return;
        }

        int x = chunkX * 16 + 8 + random.nextInt(9) - 4;
        int z = chunkZ * 16 + 8 + random.nextInt(9) - 4;
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        BlockPos ground = surface.below();
        BlockState groundState = level.getBlockState(ground);
        MapColor color = groundState.getMapColor(level, ground);

        boolean suitable = groundState.is(BlockTags.DIRT)
                || groundState.is(BlockTags.BASE_STONE_OVERWORLD)
                || groundState.is(BlockTags.SAND)
                || color == MapColor.SNOW
                || color == MapColor.DIRT
                || color == MapColor.STONE
                || color == MapColor.SAND
                || color == MapColor.GRASS;
        if (!suitable) {
            return;
        }

        EntityCultistPortalLesser portal = new EntityCultistPortalLesser(ModEntities.CULTIST_PORTAL_LESSER.get(), level);
        portal.moveTo(ground.getX() + 0.5, surface.getY(), ground.getZ() + 0.5, random.nextInt(360), 0.0f);
        portal.finalizeSpawn(level, level.getCurrentDifficultyAt(portal.blockPosition()),
                net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION, null, null);
        level.addFreshEntity(portal);
    }
}
