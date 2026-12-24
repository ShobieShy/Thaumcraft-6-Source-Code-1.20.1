package thaumcraft.init;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import thaumcraft.Thaumcraft;

/**
 * Custom particle types used by casting, scanning, and essentia FX.
 */
public class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Thaumcraft.MODID);

    public static final RegistryObject<SimpleParticleType> GENERIC =
            PARTICLE_TYPES.register("generic", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> FIRE_MOTE =
            PARTICLE_TYPES.register("fire_mote", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> VIS_SPARKLE =
            PARTICLE_TYPES.register("vis_sparkle", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> WISP =
            PARTICLE_TYPES.register("wisp", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> TAINT =
            PARTICLE_TYPES.register("taint", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> SPARKLE =
            PARTICLE_TYPES.register("sparkle", () -> new SimpleParticleType(true));
}
