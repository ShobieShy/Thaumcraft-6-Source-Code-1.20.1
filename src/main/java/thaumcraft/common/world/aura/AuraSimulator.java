package thaumcraft.common.world.aura;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 1.12 aura tick: vis regen by moon phase, vis equalization, flux spread, rift triggers.
 *
 * Must run on the server thread. Only loaded chunks are simulated.
 */
public final class AuraSimulator {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuraSimulator.class);

    /** Full moon regenerates vis fastest; new moon regenerates none. */
    private static final float[] PHASE_VIS_TABLE = { 0.25f, 0.15f, 0.1f, 0.05f, 0.0f, 0.05f, 0.1f, 0.15f };
    private static final float[] PHASE_MAX_TABLE = { 0.15f, 0.05f, 0.0f, -0.05f, -0.15f, -0.05f, 0.0f, 0.05f };

    private AuraSimulator() {
    }

    public static void processWorld(ServerLevel level, Random rand, long lastWorldTime, PhaseState phase) {
        if (level == null || rand == null || phase == null) {
            return;
        }

        ResourceKey<Level> dimension = level.dimension();
        AuraWorld auraWorld = AuraHandler.getAuraWorld(dimension);
        if (auraWorld == null) {
            return;
        }

        long worldTime = level.getDayTime();
        if (lastWorldTime == worldTime) {
            return;
        }

        phase.lastWorldTime = worldTime;
        updateMoonPhase(level, phase);

        for (AuraChunk auraChunk : auraWorld.snapshotChunks()) {
            try {
                processAuraChunk(level, auraWorld, auraChunk, rand, phase);
            } catch (Exception e) {
                ChunkPos loc = auraChunk != null ? auraChunk.getLoc() : null;
                LOGGER.error("Failed to simulate aura chunk {} in {}", loc, dimension.location(), e);
            }
        }
    }

    private static void updateMoonPhase(ServerLevel level, PhaseState phase) {
        int moonPhase = level.getMoonPhase();
        if (moonPhase < 0 || moonPhase >= PHASE_VIS_TABLE.length) {
            moonPhase = 0;
        }
        phase.phaseVis = PHASE_VIS_TABLE[moonPhase];
        phase.phaseMax = 1.0f + PHASE_MAX_TABLE[moonPhase];
        phase.phaseFlux = 0.25f - phase.phaseVis;
    }

    private static void processAuraChunk(ServerLevel level, AuraWorld auraWorld, AuraChunk auraChunk, Random rand, PhaseState phase) {
        if (auraChunk == null || auraChunk.getLoc() == null) {
            return;
        }

        ChunkPos loc = auraChunk.getLoc();
        if (!AuraHandler.isChunkLoaded(level, loc)) {
            return;
        }

        List<Integer> directions = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(directions, rand);

        int x = loc.x;
        int z = loc.z;

        float base = auraChunk.getBase() * phase.phaseMax;
        boolean dirty = false;

        float currentVis = auraChunk.getVis();
        float currentFlux = auraChunk.getFlux();

        AuraChunk neighbourVisChunk = null;
        AuraChunk neighbourFluxChunk = null;
        float lowestVis = Float.MAX_VALUE;
        float lowestFlux = Float.MAX_VALUE;

        for (Integer dirIndex : directions) {
            Direction dir = Direction.from2DDataValue(dirIndex);
            ChunkPos neighborPos = new ChunkPos(x + dir.getStepX(), z + dir.getStepZ());
            if (!AuraHandler.isChunkLoaded(level, neighborPos)) {
                continue;
            }

            AuraChunk neighbor = auraWorld.getAuraChunkAt(neighborPos.x, neighborPos.z);
            if (neighbor == null) {
                continue;
            }

            if ((neighbourVisChunk == null || lowestVis > neighbor.getVis())
                    && neighbor.getVis() + neighbor.getFlux() < neighbor.getBase() * phase.phaseMax) {
                neighbourVisChunk = neighbor;
                lowestVis = neighbor.getVis();
            }

            // 1.12 skipped remaining flux comparison with continue, after vis was already considered.
            if (neighbourFluxChunk != null && lowestFlux <= neighbor.getFlux()) {
                continue;
            }
            neighbourFluxChunk = neighbor;
            lowestFlux = neighbor.getFlux();
        }

        if (neighbourVisChunk != null && currentVis > 0.0f && lowestVis < currentVis && lowestVis / currentVis < 0.75f) {
            float transfer = Math.min(currentVis - lowestVis, 1.0f);
            currentVis -= transfer;
            neighbourVisChunk.setVis(lowestVis + transfer);
            dirty = true;
            AuraHandler.markDirty(auraWorld.getDimension(), neighbourVisChunk);
        }

        float fluxThreshold = Math.max(5.0f, auraChunk.getBase() / 10.0f);
        if (neighbourFluxChunk != null && currentFlux > fluxThreshold && lowestFlux < currentFlux / 1.75f) {
            float transfer = Math.min(currentFlux - lowestFlux, 1.0f);
            currentFlux -= transfer;
            neighbourFluxChunk.setFlux(lowestFlux + transfer);
            dirty = true;
            AuraHandler.markDirty(auraWorld.getDimension(), neighbourFluxChunk);
        }

        if (currentVis + currentFlux < base) {
            float regen = Math.min(base - (currentVis + currentFlux), phase.phaseVis);
            currentVis += regen;
            dirty = true;
        } else if (currentVis > base * 1.25f && rand.nextFloat() < 0.1f) {
            currentFlux += phase.phaseFlux;
            currentVis -= phase.phaseFlux;
            dirty = true;
        } else if (currentVis <= base * 0.1f && currentVis >= currentFlux && rand.nextFloat() < 0.1f) {
            currentFlux += phase.phaseFlux;
            dirty = true;
        }

        if (dirty) {
            auraChunk.setVis(currentVis);
            auraChunk.setFlux(currentFlux);
            AuraHandler.markDirty(auraWorld.getDimension(), auraChunk);
        }

        // 1.12 chance: flux / 500 / 10, trigger at chunk origin.
        if (currentFlux > base * 0.75f && rand.nextFloat() < currentFlux / 500.0f / 10.0f) {
            AuraHandler.riftTrigger.put(auraWorld.getDimension(), new BlockPos(x * 16, 0, z * 16));
        }
    }

    public static final class PhaseState {
        public float phaseVis;
        public float phaseFlux;
        public float phaseMax;
        public long lastWorldTime;
    }
}
