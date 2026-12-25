package thaumcraft.client.fx.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import thaumcraft.init.ModParticles;

/**
 * Client particle providers for Thaumcraft custom particles.
 *
 * Particle TYPE registration belongs in shared init. Until the integrator adds
 * ModParticles and calls {@link #register(RegisterParticleProvidersEvent)},
 * FXDispatcher continues to spawn these particles through
 * {@code Minecraft.getInstance().particleEngine.add(...)}.
 */
@OnlyIn(Dist.CLIENT)
public final class ThaumcraftParticleProviders {

    private ThaumcraftParticleProviders() {
    }

    /**
     * Wire providers once particle types exist. Integrator should call this from
     * RegisterParticleProvidersEvent after ModParticles is registered.
     */
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.GENERIC.get(), GenericProvider::new);
        event.registerSpriteSet(ModParticles.FIRE_MOTE.get(), FireMoteProvider::new);
        event.registerSpriteSet(ModParticles.VIS_SPARKLE.get(), VisSparkleProvider::new);
        event.registerSpriteSet(ModParticles.WISP.get(), WispProvider::new);
        event.registerSpriteSet(ModParticles.TAINT.get(), TaintProvider::new);
        event.registerSpriteSet(ModParticles.SPARKLE.get(), SparkleProvider::new);
    }

    public static class GenericProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public GenericProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            FXGeneric particle = new FXGeneric(level, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.setSprites(sprites);
            return particle;
        }
    }

    public static class FireMoteProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public FireMoteProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new FXFireMote(level, x, y, z, xSpeed, ySpeed, zSpeed, 1.0f, 0.6f, 0.2f, 0.4f);
        }
    }

    public static class VisSparkleProvider implements ParticleProvider<SimpleParticleType> {
        public VisSparkleProvider(SpriteSet sprites) {
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new FXVisSparkle(level, x, y, z, x + xSpeed, y + ySpeed, z + zSpeed);
        }
    }

    public static class WispProvider implements ParticleProvider<SimpleParticleType> {
        public WispProvider(SpriteSet sprites) {
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new FXWisp(level, x, y, z, null);
        }
    }

    public static class TaintProvider implements ParticleProvider<SimpleParticleType> {
        public TaintProvider(SpriteSet sprites) {
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new FXTaintParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, 0.5f);
        }
    }

    public static class SparkleProvider implements ParticleProvider<SimpleParticleType> {
        public SparkleProvider(SpriteSet sprites) {
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            FXGeneric particle = new FXGeneric(level, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.setParticles(512, 16, 1);
            particle.setLoop(true);
            particle.setLayer(0);
            particle.setScale(0.4f, 0.8f);
            return particle;
        }
    }
}
