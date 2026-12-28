package thaumcraft.common.world.aura;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import thaumcraft.Thaumcraft;
import thaumcraft.common.config.ModConfig;

/**
 * Loads, generates, and saves per-chunk aura.
 *
 * Current worlds use {@code thaumcraft/aura/{base,vis,flux}}.
 * 1.12 worlds stored the same fields on {@code Thaumcraft/{base,vis,flux}}.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.GAME)
public class AuraChunkHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuraChunkHandler.class);

    static final String TAG_THAUMCRAFT = "thaumcraft";
    static final String TAG_THAUMCRAFT_LEGACY = "Thaumcraft";
    static final String TAG_AURA = "aura";
    static final String TAG_BASE = "base";
    static final String TAG_VIS = "vis";
    static final String TAG_FLUX = "flux";

    @SubscribeEvent
    public static void onChunkDataLoad(ChunkDataEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }

        try {
            CompoundTag auraData = findAuraTag(event.getData());
            if (auraData != null) {
                short base = auraData.getShort(TAG_BASE);
                float vis = auraData.getFloat(TAG_VIS);
                float flux = auraData.getFloat(TAG_FLUX);
                AuraHandler.addAuraChunk(level.dimension(), chunk, base, vis, flux);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load aura for chunk {} in {}", chunk.getPos(), level.dimension().location(), e);
        }
    }

    @SubscribeEvent
    public static void onChunkDataSave(ChunkDataEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        ChunkPos chunkPos = event.getChunk().getPos();
        AuraChunk auraChunk = AuraHandler.getAuraChunk(level.dimension(), chunkPos.x, chunkPos.z);
        if (auraChunk == null) {
            return;
        }

        try {
            CompoundTag data = event.getData();
            CompoundTag tcData = data.contains(TAG_THAUMCRAFT, Tag.TAG_COMPOUND)
                    ? data.getCompound(TAG_THAUMCRAFT)
                    : new CompoundTag();

            CompoundTag auraData = new CompoundTag();
            auraData.putShort(TAG_BASE, auraChunk.getBase());
            auraData.putFloat(TAG_VIS, auraChunk.getVis());
            auraData.putFloat(TAG_FLUX, auraChunk.getFlux());

            tcData.put(TAG_AURA, auraData);
            data.put(TAG_THAUMCRAFT, tcData);
        } catch (Exception e) {
            LOGGER.error("Failed to save aura for chunk {} in {}", chunkPos, level.dimension().location(), e);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        ResourceKey<Level> dimension = level.dimension();
        ChunkPos chunkPos = chunk.getPos();
        AuraChunk existingAura = AuraHandler.getAuraChunk(dimension, chunkPos.x, chunkPos.z);
        if (existingAura != null) {
            existingAura.attachChunk(chunk);
            return;
        }

        if (!ModConfig.generateAura) {
            return;
        }

        try {
            AuraHandler.generateAura(chunk, level.random);
        } catch (Exception e) {
            LOGGER.error("Failed to generate aura for chunk {} in {}", chunkPos, dimension.location(), e);
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        ChunkPos chunkPos = event.getChunk().getPos();
        AuraHandler.removeAuraChunk(level.dimension(), chunkPos.x, chunkPos.z);
    }

    /**
     * Reads current nested aura data, then 1.12 {@code Thaumcraft} base/vis/flux keys.
     */
    static CompoundTag findAuraTag(CompoundTag data) {
        if (data == null) {
            return null;
        }

        CompoundTag nested = readNestedAura(data, TAG_THAUMCRAFT);
        if (nested != null) {
            return nested;
        }

        nested = readNestedAura(data, TAG_THAUMCRAFT_LEGACY);
        if (nested != null) {
            return nested;
        }

        if (data.contains(TAG_THAUMCRAFT_LEGACY, Tag.TAG_COMPOUND)) {
            CompoundTag legacy = data.getCompound(TAG_THAUMCRAFT_LEGACY);
            if (legacy.contains(TAG_BASE)) {
                return legacy;
            }
        }

        if (data.contains(TAG_THAUMCRAFT, Tag.TAG_COMPOUND)) {
            CompoundTag current = data.getCompound(TAG_THAUMCRAFT);
            if (current.contains(TAG_BASE)) {
                return current;
            }
        }

        return null;
    }

    private static CompoundTag readNestedAura(CompoundTag data, String rootKey) {
        if (!data.contains(rootKey, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag root = data.getCompound(rootKey);
        if (root.contains(TAG_AURA, Tag.TAG_COMPOUND)) {
            return root.getCompound(TAG_AURA);
        }
        return null;
    }
}
