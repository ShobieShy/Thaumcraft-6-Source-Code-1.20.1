package thaumcraft.common.world.aura;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import thaumcraft.common.lib.utils.PosXY;

import java.lang.ref.WeakReference;

/**
 * Per-chunk vis/flux storage.
 *
 * Values are clamped like 1.12. Mutations mark the owning {@link LevelChunk}
 * unsaved so aura persists even if the shared dirty-chunk pass only reloads the chunk.
 */
public class AuraChunk {

    private static final float MAX_VALUE = 32766.0f;

    private ChunkPos loc;
    private short base;
    private float vis;
    private float flux;
    private WeakReference<LevelChunk> chunkRef;

    public AuraChunk(ChunkPos loc) {
        this.loc = loc;
    }

    public AuraChunk(LevelChunk chunk, short base, float vis, float flux) {
        if (chunk != null) {
            this.loc = chunk.getPos();
            this.chunkRef = new WeakReference<>(chunk);
        }
        this.base = base;
        this.vis = vis;
        this.flux = flux;
    }

    /**
     * 1.12 returned {@code chunk.needsSaving(false)}. Kept so dirty-list insertion
     * can skip chunks that are already queued for save.
     */
    public synchronized boolean isModified() {
        LevelChunk chunk = getChunk();
        return chunk != null && chunk.isUnsaved();
    }

    public synchronized short getBase() {
        return base;
    }

    public synchronized void setBase(short base) {
        this.base = base;
        markMinecraftChunkDirty();
    }

    public synchronized float getVis() {
        return vis;
    }

    public synchronized void setVis(float vis) {
        this.vis = Math.min(MAX_VALUE, Math.max(0.0f, vis));
        markMinecraftChunkDirty();
    }

    public synchronized float getFlux() {
        return flux;
    }

    public synchronized void setFlux(float flux) {
        this.flux = Math.min(MAX_VALUE, Math.max(0.0f, flux));
        markMinecraftChunkDirty();
    }

    public ChunkPos getLoc() {
        return loc;
    }

    public void setLoc(ChunkPos loc) {
        this.loc = loc;
    }

    public LevelChunk getChunk() {
        return chunkRef != null ? chunkRef.get() : null;
    }

    public void attachChunk(LevelChunk chunk) {
        if (chunk != null) {
            this.loc = chunk.getPos();
            this.chunkRef = new WeakReference<>(chunk);
        }
    }

    public boolean isChunkLoaded() {
        return getChunk() != null;
    }

    public void markMinecraftChunkDirty() {
        LevelChunk chunk = getChunk();
        if (chunk != null && chunk.getLevel() != null && !chunk.getLevel().isClientSide()) {
            chunk.setUnsaved(true);
        }
    }

    public PosXY getLocXY() {
        return loc != null ? new PosXY(loc.x, loc.z) : null;
    }
}
