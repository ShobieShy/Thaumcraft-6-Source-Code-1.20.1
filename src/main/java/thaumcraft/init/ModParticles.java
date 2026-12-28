package thaumcraft.init;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import thaumcraft.Thaumcraft;

/**
 * Custom particle types used by casting, scanning, and essentia FX.
 */
public class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, Thaumcraft.MODID);

    public static final DeferredHolder<SimpleParticleType, SimpleParticleType> GENERIC =
            PARTICLE_TYPES.register("generic", () -> new SimpleParticleType(true));
    public static final DeferredHolder<SimpleParticleType, SimpleParticleType> FIRE_MOTE =
            PARTICLE_TYPES.register("fire_mote", () -> new SimpleParticleType(true));
    public static final DeferredHolder<SimpleParticleType, SimpleParticleType> VIS_SPARKLE =
            PARTICLE_TYPES.register("vis_sparkle", () -> new SimpleParticleType(true));
    public static final DeferredHolder<SimpleParticleType, SimpleParticleType> WISP =
            PARTICLE_TYPES.register("wisp", () -> new SimpleParticleType(true));
    public static final DeferredHolder<SimpleParticleType, SimpleParticleType> TAINT =
            PARTICLE_TYPES.register("taint", () -> new SimpleParticleType(true));
    public static final DeferredHolder<SimpleParticleType, SimpleParticleType> SPARKLE =
            PARTICLE_TYPES.register("sparkle", () -> new SimpleParticleType(true));
}
