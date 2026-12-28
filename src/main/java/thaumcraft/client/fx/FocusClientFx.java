package thaumcraft.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.IFocusElement;
import thaumcraft.client.fx.particles.FXFireMote;
import thaumcraft.client.fx.particles.FXGeneric;
import thaumcraft.common.entities.monster.EntitySpellBat;
import thaumcraft.common.entities.projectile.EntityFocusCloud;
import thaumcraft.common.entities.projectile.EntityFocusMine;
import thaumcraft.common.entities.projectile.EntityFocusProjectile;

import java.awt.Color;

/**
 * Client-only focus particle and packet FX.
 * Common foci, entities, tiles, and packets dispatch here through DistHelper.
 */
@OnlyIn(Dist.CLIENT)
public final class FocusClientFx {

    private FocusClientFx() {
    }

    public static void render(String key, Level level, double x, double y, int color) {
        render(key, level, x, y, 0.0, 0.0, 0.0, 0.0);
    }

    public static void render(String key, Level level, double x, double y, double z, double mx, double my, double mz) {
        switch (key) {
            case "thaumcraft.FIRE" -> fire(level, x, y, z, mx, my, mz);
            case "thaumcraft.FROST" -> frost(level, x, y, z, mx, my, mz);
            case "thaumcraft.AIR" -> air(level, x, y, z, mx, my, mz);
            case "thaumcraft.EARTH" -> earth(level, x, y, z, mx, my, mz);
            case "thaumcraft.HEAL" -> heal(level, x, y, z, mx, my, mz);
            case "thaumcraft.FLUX" -> flux(level, x, y, z, mx, my, mz);
            case "thaumcraft.CURSE" -> curse(level, x, y, z, mx, my, mz);
            case "thaumcraft.BREAK" -> breakEffect(level, x, y, z, mx, my, mz);
            case "thaumcraft.EXCHANGE" -> exchange(level, x, y, z, mx, my, mz);
            case "thaumcraft.RIFT" -> rift(level, x, y, z, mx, my, mz);
            default -> {
            }
        }
    }

    public static void manipulatorCraft(net.minecraft.core.BlockPos pos) {
        focalManipulatorCraft(Minecraft.getInstance().level, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5);
    }

    public static void manipulatorSparkle(net.minecraft.core.BlockPos pos) {
        focalManipulatorVisSparkle(Minecraft.getInstance().level, pos.getX(), pos.getY(), pos.getZ(), 0x9966FF);
    }

    public static void handleFocusEffect(float x, float y, float z, float mx, float my, float mz, String parts) {
        ClientLevel level = clientLevel();
        if (level == null || parts == null || parts.isEmpty()) {
            return;
        }
        String[] partKeys = parts.split("%");
        int amount = Math.max(1, 10 / partKeys.length);
        RandomSource rand = level.random;
        for (String key : partKeys) {
            IFocusElement element = FocusEngine.getElement(key);
            if (element instanceof FocusEffect effect) {
                for (int i = 0; i < amount; i++) {
                    effect.renderParticleFX(level, x, y, z,
                            mx + rand.nextGaussian() / 20.0,
                            my + rand.nextGaussian() / 20.0,
                            mz + rand.nextGaussian() / 20.0);
                }
            }
        }
    }

    public static void handleFocusImpact(float x, float y, float z, String parts) {
        spawnImpact(x, y, z, parts, 15, 0.15);
    }

    public static void handleFocusImpactBurst(float x, float y, float z, String parts) {
        spawnImpact(x, y, z, parts, 20, 0.4);
    }

    private static void spawnImpact(float x, float y, float z, String parts, int baseAmount, double spread) {
        ClientLevel level = clientLevel();
        if (level == null || parts == null || parts.isEmpty()) {
            return;
        }
        String[] partKeys = parts.split("%");
        int amount = Math.max(1, baseAmount / partKeys.length);
        RandomSource rand = level.random;
        for (String key : partKeys) {
            IFocusElement element = FocusEngine.getElement(key);
            if (element instanceof FocusEffect effect) {
                for (int i = 0; i < amount; i++) {
                    effect.renderParticleFX(level, x, y, z,
                            rand.nextGaussian() * spread,
                            rand.nextGaussian() * spread,
                            rand.nextGaussian() * spread);
                }
            }
        }
    }

    public static void air(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z, mx, my, mz);
        particle.setGravity(-0.1f);
        particle.setMaxAge(20 + rand.nextInt(10));
        particle.setAlphaKeyframes(0.5f, 0.0f);
        particle.setGridSize(32);
        particle.setParticles(337, 5, 1);
        particle.setSlowDown(0.75);
        particle.setRotationSpeed((float) rand.nextGaussian() / 2.0f);
        float scale = (float) (2.0 + rand.nextGaussian() * 0.5);
        particle.setScaleKeyframes(scale, scale * 2.0f);
        add(particle);
    }

    public static void fire(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z, mx, my, mz);
        particle.setGravity(-0.2f);
        particle.setMaxAge(10);
        particle.setAlphaF(0.7f);
        particle.setParticles(640, 10, 1);
        particle.setSlowDown(0.75);
        particle.setScale((float) (1.5 + rand.nextGaussian() * 0.2));
        add(particle);
    }

    public static void earth(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z, mx, my, mz);
        particle.setGravity(0.4f);
        particle.setLayer(1);
        particle.setMaxAge(20 + rand.nextInt(10));
        particle.setAlphaKeyframes(1.0f, 0.0f);
        particle.setParticles(75 + rand.nextInt(4), 1, 1);
        particle.setSlowDown(0.9);
        particle.setRotationSpeed((float) rand.nextGaussian());
        float scale = (float) (1.0 + rand.nextGaussian() * 0.2);
        particle.setScaleKeyframes(scale, scale / 2.0f);
        add(particle);
    }

    public static void frost(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z, mx, my, mz);
        particle.setMaxAge(40 + rand.nextInt(40));
        particle.setAlphaKeyframes(1.0f, 0.0f);
        particle.setParticles(8, 1, 1);
        particle.setGravity(0.033f);
        particle.setSlowDown(0.8);
        particle.setRandomMovementScale(0.0025f, 1.0E-4f, 0.0025f);
        particle.setScale((float) (0.7 + rand.nextGaussian() * 0.3));
        particle.setRotationSpeedWithStart(rand.nextFloat() * 3.0f, (float) rand.nextGaussian() / 4.0f);
        add(particle);
    }

    public static void heal(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z,
                mx + rand.nextGaussian() * 0.01,
                my + rand.nextGaussian() * 0.01,
                mz + rand.nextGaussian() * 0.01);
        particle.setMaxAge((int) (10.0f + 10.0f * rand.nextFloat()));
        particle.setColor(1.0f, 1.0f, 1.0f);
        particle.setAlphaKeyframes(0.0f, 0.7f, 0.7f, 0.0f);
        particle.setGridSize(64);
        particle.setParticles(0, 1, 1);
        particle.setScaleKeyframes(rand.nextFloat() * 2.0f, rand.nextFloat());
        particle.setSlowDown(0.8);
        particle.setGravity((float) (rand.nextGaussian() * 0.1));
        particle.setRandomMovementScale(0.0125f, 0.0125f, 0.0125f);
        particle.setRotationSpeed((float) rand.nextGaussian());
        addDelayed(client, particle, rand.nextInt(4));
    }

    public static void flux(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z,
                mx + rand.nextGaussian() * 0.01,
                my + rand.nextGaussian() * 0.01,
                mz + rand.nextGaussian() * 0.01);
        particle.setMaxAge((int) (15.0f + 10.0f * rand.nextFloat()));
        particle.setColor(0.25f + rand.nextFloat() * 0.25f, 0.0f, 0.25f + rand.nextFloat() * 0.25f);
        particle.setAlphaKeyframes(0.0f, 1.0f, 1.0f, 0.0f);
        particle.setGridSize(64);
        particle.setParticles(128, 14, 1);
        particle.setScaleKeyframes(2.0f + rand.nextFloat(), 0.25f + rand.nextFloat() * 0.25f);
        particle.setLoop(true);
        particle.setSlowDown(0.9);
        particle.setGravity((float) (rand.nextGaussian() * 0.1));
        particle.setRandomMovementScale(0.0125f, 0.0125f, 0.0125f);
        particle.setRotationSpeed((float) rand.nextGaussian());
        addDelayed(client, particle, rand.nextInt(4));
    }

    public static void curse(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z, mx, my, mz);
        particle.setMaxAge(8);
        particle.setColor(0.41f + rand.nextFloat() * 0.2f, 0.0f, 0.019f + rand.nextFloat() * 0.2f);
        particle.setAlphaKeyframes(0.0f, rand.nextFloat(), rand.nextFloat(), rand.nextFloat(), 0.0f);
        particle.setGridSize(16);
        particle.setParticles(72 + rand.nextInt(4), 1, 1);
        particle.setScale(2.0f + rand.nextFloat() * 4.0f);
        particle.setLoop(false);
        particle.setSlowDown(0.9);
        particle.setGravity(0.0f);
        particle.setRotationSpeedWithStart(rand.nextFloat(), 0.0f);
        addDelayed(client, particle, rand.nextInt(4));
    }

    public static void breakEffect(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z, mx, my, mz);
        particle.setMaxAge(6 + rand.nextInt(6));
        int frame = rand.nextInt(4);
        particle.setParticles(704 + frame * 3, 3, 1);
        particle.setSlowDown(0.8);
        particle.setScale((float) (1.7 + rand.nextGaussian() * 0.3));
        add(particle);
    }

    public static void exchange(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z,
                mx + rand.nextGaussian() * 0.01,
                my + rand.nextGaussian() * 0.01,
                mz + rand.nextGaussian() * 0.01);
        particle.setMaxAge(9);
        particle.setColor(0.25f + rand.nextFloat() * 0.25f, 0.25f + rand.nextFloat() * 0.25f, 0.25f + rand.nextFloat() * 0.25f);
        particle.setAlphaKeyframes(0.0f, 0.6f, 0.6f, 0.0f);
        particle.setGridSize(64);
        particle.setParticles(448, 9, 1);
        particle.setScaleKeyframes(0.5f, 0.25f);
        particle.setGravity((float) (rand.nextGaussian() * 0.01));
        particle.setRandomMovementScale(0.0025f, 0.0025f, 0.0025f);
        add(particle);
    }

    public static void rift(Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXGeneric particle = new FXGeneric(client, x, y, z, mx, my, mz);
        particle.setMaxAge(16 + rand.nextInt(16));
        particle.setParticles(384 + rand.nextInt(16), 1, 1);
        particle.setSlowDown(0.75);
        particle.setAlphaKeyframes(1.0f, 0.0f);
        particle.setScale((float) (0.7 + rand.nextGaussian() * 0.3));
        particle.setColor(0.25f, 0.25f, 1.0f);
        particle.setRandomMovementScale(0.01f, 0.01f, 0.01f);
        add(particle);
    }

    public static void focalManipulatorCraft(Level level, double x, double y, double z) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXDispatcher.INSTANCE.drawGenericParticles(
                x + 0.5 + (rand.nextFloat() - rand.nextFloat()) * 0.3f,
                y + 1.4 + (rand.nextFloat() - rand.nextFloat()) * 0.3f,
                z + 0.5 + (rand.nextFloat() - rand.nextFloat()) * 0.3f,
                0.0, 0.0, 0.0,
                0.5f + rand.nextFloat() * 0.4f,
                1.0f - rand.nextFloat() * 0.4f,
                1.0f - rand.nextFloat() * 0.4f,
                0.8f, false, 448, 9, 1, 6 + rand.nextInt(5), 0,
                0.3f + rand.nextFloat() * 0.3f, 0.0f, 0);
    }

    public static void focalManipulatorVisSparkle(Level level, int x, int y, int z, int color) {
        ClientLevel client = asClient(level);
        if (client == null) {
            return;
        }
        RandomSource rand = client.random;
        FXDispatcher.INSTANCE.visSparkle(
                x + rand.nextInt(3) - rand.nextInt(3),
                y + rand.nextInt(3),
                z + rand.nextInt(3) - rand.nextInt(3),
                x, y + 1, z, color);
    }

    public static void cloudParticles(EntityFocusCloud cloud) {
        if (cloud == null || cloud.getFocusPackage() == null) {
            return;
        }
        ClientLevel level = asClient(cloud.level());
        if (level == null) {
            return;
        }
        FocusEffect[] effects = cloud.getFocusPackage().getFocusEffects();
        if (effects == null || effects.length == 0) {
            return;
        }
        float radius = cloud.getRadius();
        RandomSource rand = level.random;
        for (int i = 0; i < radius; i++) {
            FocusEffect effect = effects[rand.nextInt(effects.length)];
            FXDispatcher.INSTANCE.drawFocusCloudParticle(
                    cloud.getX() + rand.nextGaussian() * radius / 2.0 * 0.85,
                    cloud.getY() + rand.nextGaussian() * radius / 2.0 * 0.85,
                    cloud.getZ() + rand.nextGaussian() * radius / 2.0 * 0.85,
                    rand.nextGaussian() * 0.01,
                    rand.nextGaussian() * 0.01,
                    rand.nextGaussian() * 0.01,
                    FocusEngine.getElementColor(effect.getKey()));
            effect.renderParticleFX(level,
                    cloud.getX() + rand.nextGaussian() * radius / 2.0,
                    cloud.getY() + rand.nextGaussian() * radius / 2.0,
                    cloud.getZ() + rand.nextGaussian() * radius / 2.0,
                    rand.nextGaussian() * 0.01,
                    rand.nextGaussian() * 0.01,
                    rand.nextGaussian() * 0.01);
        }
    }

    public static void mineParticles(EntityFocusMine mine) {
        if (mine == null || mine.getFocusPackage() == null) {
            return;
        }
        ClientLevel level = asClient(mine.level());
        if (level == null) {
            return;
        }
        FocusEffect[] effects = mine.getFocusPackage().getFocusEffects();
        if (effects == null || effects.length == 0) {
            return;
        }
        RandomSource rand = level.random;
        FocusEffect effect = effects[rand.nextInt(effects.length)];
        effect.renderParticleFX(level,
                mine.getX() + rand.nextGaussian() * 0.1,
                mine.getY() + rand.nextGaussian() * 0.1,
                mine.getZ() + rand.nextGaussian() * 0.1,
                rand.nextGaussian() * 0.01,
                rand.nextGaussian() * 0.01,
                rand.nextGaussian() * 0.01);
    }

    public static void projectileParticles(EntityFocusProjectile projectile, float partialTick) {
        if (projectile == null || projectile.getFocusPackage() == null) {
            return;
        }
        ClientLevel level = asClient(projectile.level());
        if (level == null) {
            return;
        }
        FocusEffect[] effects = projectile.getFocusPackage().getFocusEffects();
        if (effects == null || effects.length == 0) {
            return;
        }
        RandomSource rand = level.random;
        FocusEffect effect = effects[rand.nextInt(effects.length)];
        Color color = new Color(FocusEngine.getElementColor(effect.getKey()));
        float x = (float) (projectile.xOld + (projectile.getX() - projectile.xOld) * partialTick);
        float y = (float) (projectile.yOld + (projectile.getY() - projectile.yOld) * partialTick) + projectile.getBbHeight() / 2.0f;
        float z = (float) (projectile.zOld + (projectile.getZ() - projectile.zOld) * partialTick);
        FXFireMote mote = new FXFireMote(level, x, y, z,
                0.0125f * (rand.nextFloat() - 0.5f),
                0.0125f * (rand.nextFloat() - 0.5f),
                0.0125f * (rand.nextFloat() - 0.5f),
                color.getRed() / 255.0f, color.getGreen() / 255.0f, color.getBlue() / 255.0f, 7.0f);
        mote.setAlpha(0.5f);
        add(mote);
        effect.renderParticleFX(level,
                x + rand.nextGaussian() * 0.1,
                y + rand.nextGaussian() * 0.1,
                z + rand.nextGaussian() * 0.1,
                rand.nextGaussian() * 0.01,
                rand.nextGaussian() * 0.01,
                rand.nextGaussian() * 0.01);
    }

    public static void spellBatParticles(EntitySpellBat bat) {
        if (bat == null || bat.getFocusPackage() == null) {
            return;
        }
        ClientLevel level = asClient(bat.level());
        if (level == null) {
            return;
        }
        FocusPackage pack = bat.getFocusPackage();
        FocusEffect[] effects = pack.getFocusEffects();
        if (effects == null || effects.length == 0) {
            return;
        }
        if (bat.color == 0xFFFFFF) {
            int r = 0;
            int g = 0;
            int b = 0;
            for (FocusEffect effect : effects) {
                Color color = new Color(FocusEngine.getElementColor(effect.getKey()));
                r += color.getRed();
                g += color.getGreen();
                b += color.getBlue();
            }
            r /= effects.length;
            g /= effects.length;
            b /= effects.length;
            bat.color = new Color(r, g, b).getRGB();
        }
        RandomSource rand = level.random;
        FocusEffect effect = effects[rand.nextInt(effects.length)];
        effect.renderParticleFX(level,
                bat.getX() + rand.nextGaussian() * 0.125,
                bat.getY() + bat.getBbHeight() / 2.0f + rand.nextGaussian() * 0.125,
                bat.getZ() + rand.nextGaussian() * 0.125,
                0.0, 0.0, 0.0);
    }

    private static void addDelayed(ClientLevel level, Particle particle, int delay) {
        if (delay <= 0) {
            add(particle);
            return;
        }
        thaumcraft.common.lib.events.ServerEvents.addRunnableClient(level, () -> add(particle), delay);
    }

    private static void add(Particle particle) {
        if (particle != null) {
            Minecraft.getInstance().particleEngine.add(particle);
        }
    }

    private static ClientLevel clientLevel() {
        return Minecraft.getInstance().level;
    }

    private static ClientLevel asClient(Level level) {
        if (level instanceof ClientLevel client) {
            return client;
        }
        return clientLevel();
    }
}
