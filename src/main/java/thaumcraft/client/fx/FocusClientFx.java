package thaumcraft.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.client.fx.particles.FXGeneric;

/**
 * Client-only focus particle rendering restored from the 1.12 FX implementations.
 */
@OnlyIn(Dist.CLIENT)
public final class FocusClientFx {

    private FocusClientFx() {
    }

    public static void render(String key, Level level, double x, double y, double z, double mx, double my, double mz) {
        ClientLevel clientLevel = asClient(level);
        if (clientLevel == null) {
            return;
        }
        switch (key) {
            case "thaumcraft.FIRE" -> fire(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.FROST" -> frost(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.AIR" -> air(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.EARTH" -> earth(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.HEAL" -> heal(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.FLUX" -> flux(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.CURSE" -> curse(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.BREAK" -> breakFx(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.EXCHANGE" -> exchange(clientLevel, x, y, z, mx, my, mz);
            case "thaumcraft.RIFT" -> rift(clientLevel, x, y, z, mx, my, mz);
            default -> {
            }
        }
    }

    public static void cloud(FocusPackage pack, double x, double y, double z, float radius) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || pack == null) {
            return;
        }
        FocusEffect[] effects = pack.getFocusEffects();
        if (effects == null || effects.length == 0) {
            return;
        }
        int count = Math.max(1, (int) radius);
        for (int i = 0; i < count; i++) {
            FocusEffect effect = effects[level.random.nextInt(effects.length)];
            FXDispatcher.INSTANCE.drawFocusCloudParticle(
                    x + level.random.nextGaussian() * radius / 2.0 * 0.85,
                    y + level.random.nextGaussian() * radius / 2.0 * 0.85,
                    z + level.random.nextGaussian() * radius / 2.0 * 0.85,
                    level.random.nextGaussian() * 0.01,
                    level.random.nextGaussian() * 0.01,
                    level.random.nextGaussian() * 0.01,
                    FocusEngine.getElementColor(effect.getKey()));
            effect.renderParticleFX(level,
                    x + level.random.nextGaussian() * radius / 2.0,
                    y + level.random.nextGaussian() * radius / 2.0,
                    z + level.random.nextGaussian() * radius / 2.0,
                    level.random.nextGaussian() * 0.01,
                    level.random.nextGaussian() * 0.01,
                    level.random.nextGaussian() * 0.01);
        }
    }

    public static void mine(FocusPackage pack, double x, double y, double z) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || pack == null) {
            return;
        }
        FocusEffect[] effects = pack.getFocusEffects();
        if (effects == null) {
            return;
        }
        for (FocusEffect effect : effects) {
            effect.renderParticleFX(level,
                    x + level.random.nextGaussian() * 0.1,
                    y + level.random.nextGaussian() * 0.1,
                    z + level.random.nextGaussian() * 0.1,
                    level.random.nextGaussian() * 0.01,
                    level.random.nextGaussian() * 0.01,
                    level.random.nextGaussian() * 0.01);
        }
    }

    public static void manipulatorCraft(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        FXDispatcher.INSTANCE.drawGenericParticles(
                pos.getX() + 0.5 + (level.random.nextFloat() - level.random.nextFloat()) * 0.3f,
                pos.getY() + 1.4 + (level.random.nextFloat() - level.random.nextFloat()) * 0.3f,
                pos.getZ() + 0.5 + (level.random.nextFloat() - level.random.nextFloat()) * 0.3f,
                0.0, 0.0, 0.0,
                0.5f + level.random.nextFloat() * 0.4f,
                1.0f - level.random.nextFloat() * 0.4f,
                1.0f - level.random.nextFloat() * 0.4f,
                0.8f, false, 448, 9, 1, 6 + level.random.nextInt(5), 0,
                0.3f + level.random.nextFloat() * 0.3f, 0.0f, 0);
    }

    public static void manipulatorSparkle(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        FXDispatcher.INSTANCE.visSparkle(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY() + 1, pos.getZ(), 0x9966FF);
    }

    private static void fire(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.grav = -0.2f;
        part.age = 10;
        part.alpha = 0.7f;
        part.partStart = 640;
        part.partInc = 1;
        part.partNum = 10;
        part.slowDown = 0.75;
        part.scale = (float) (1.5 + level.random.nextGaussian() * 0.2);
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, mx, my, mz, part);
    }

    private static void air(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.grav = -0.1f;
        part.age = 20 + level.random.nextInt(10);
        part.alpha = 0.5f;
        part.grid = 32;
        part.partStart = 337;
        part.partInc = 1;
        part.partNum = 5;
        part.slowDown = 0.75;
        part.rot = (float) level.random.nextGaussian() / 2.0f;
        float scale = (float) (2.0 + level.random.nextGaussian() * 0.5);
        part.scale = scale;
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, mx, my, mz, part);
    }

    private static void earth(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.grav = 0.4f;
        part.layer = 1;
        part.age = 20 + level.random.nextInt(10);
        part.alpha = 1.0f;
        part.partStart = 75 + level.random.nextInt(4);
        part.partInc = 1;
        part.partNum = 1;
        part.slowDown = 0.9;
        part.rot = (float) level.random.nextGaussian();
        part.scale = (float) (1.0 + level.random.nextGaussian() * 0.2);
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, mx, my, mz, part);
    }

    private static void frost(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXGeneric particle = new FXGeneric(level, x, y, z, mx, my, mz);
        particle.setMaxAge(40 + level.random.nextInt(40));
        particle.setAlphaKeyframes(1.0f, 0.0f);
        particle.setParticles(8, 1, 1);
        particle.setGravity(0.033f);
        particle.setSlowDown(0.8);
        particle.setRandomMovementScale(0.0025f, 1.0E-4f, 0.0025f);
        particle.setScale((float) (0.7 + level.random.nextGaussian() * 0.3));
        particle.setRotationSpeed(level.random.nextFloat() * 3.0f);
        add(particle);
    }

    private static void heal(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXGeneric particle = new FXGeneric(level, x, y, z, mx + level.random.nextGaussian() * 0.01, my + level.random.nextGaussian() * 0.01, mz + level.random.nextGaussian() * 0.01);
        particle.setMaxAge((int) (10.0f + 10.0f * level.random.nextFloat()));
        particle.setColor(1.0f, 1.0f, 1.0f);
        particle.setAlphaKeyframes(0.0f, 0.7f, 0.7f, 0.0f);
        particle.setGridSize(64);
        particle.setParticles(0, 1, 1);
        particle.setScaleKeyframes(level.random.nextFloat() * 2.0f, level.random.nextFloat());
        particle.setSlowDown(0.8);
        particle.setGravity((float) (level.random.nextGaussian() * 0.1));
        particle.setRandomMovementScale(0.0125f, 0.0125f, 0.0125f);
        particle.setRotationSpeed((float) level.random.nextGaussian());
        add(particle);
    }

    private static void flux(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXGeneric particle = new FXGeneric(level, x, y, z, mx + level.random.nextGaussian() * 0.01, my + level.random.nextGaussian() * 0.01, mz + level.random.nextGaussian() * 0.01);
        particle.setMaxAge((int) (15.0f + 10.0f * level.random.nextFloat()));
        particle.setColor(0.25f + level.random.nextFloat() * 0.25f, 0.0f, 0.25f + level.random.nextFloat() * 0.25f);
        particle.setAlphaKeyframes(0.0f, 1.0f, 1.0f, 0.0f);
        particle.setGridSize(64);
        particle.setParticles(128, 14, 1);
        particle.setScaleKeyframes(2.0f + level.random.nextFloat(), 0.25f + level.random.nextFloat() * 0.25f);
        particle.setLoop(true);
        particle.setSlowDown(0.9);
        particle.setGravity((float) (level.random.nextGaussian() * 0.1));
        particle.setRandomMovementScale(0.0125f, 0.0125f, 0.0125f);
        particle.setRotationSpeed((float) level.random.nextGaussian());
        add(particle);
    }

    private static void curse(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXGeneric particle = new FXGeneric(level, x, y, z, mx, my, mz);
        particle.setMaxAge(8);
        particle.setColor(0.41f + level.random.nextFloat() * 0.2f, 0.0f, 0.019f + level.random.nextFloat() * 0.2f);
        particle.setAlphaKeyframes(0.0f, level.random.nextFloat(), level.random.nextFloat(), level.random.nextFloat(), 0.0f);
        particle.setGridSize(16);
        particle.setParticles(72 + level.random.nextInt(4), 1, 1);
        particle.setScale(2.0f + level.random.nextFloat() * 4.0f);
        particle.setLoop(false);
        particle.setSlowDown(0.9);
        particle.setGravity(0.0f);
        particle.setRotationSpeedWithStart(level.random.nextFloat(), 0.0f);
        add(particle);
    }

    private static void breakFx(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXGeneric particle = new FXGeneric(level, x, y, z, mx, my, mz);
        particle.setMaxAge(6 + level.random.nextInt(6));
        particle.setParticles(704 + level.random.nextInt(4) * 3, 3, 1);
        particle.setSlowDown(0.8);
        particle.setScale((float) (1.7 + level.random.nextGaussian() * 0.3));
        add(particle);
    }

    private static void exchange(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXGeneric particle = new FXGeneric(level, x, y, z, mx + level.random.nextGaussian() * 0.01, my + level.random.nextGaussian() * 0.01, mz + level.random.nextGaussian() * 0.01);
        particle.setMaxAge(9);
        particle.setColor(0.25f + level.random.nextFloat() * 0.25f, 0.25f + level.random.nextFloat() * 0.25f, 0.25f + level.random.nextFloat() * 0.25f);
        particle.setAlphaKeyframes(0.0f, 0.6f, 0.6f, 0.0f);
        particle.setGridSize(64);
        particle.setParticles(448, 9, 1);
        particle.setScaleKeyframes(0.5f, 0.25f);
        particle.setGravity((float) (level.random.nextGaussian() * 0.01));
        particle.setRandomMovementScale(0.0025f, 0.0025f, 0.0025f);
        add(particle);
    }

    private static void rift(ClientLevel level, double x, double y, double z, double mx, double my, double mz) {
        FXGeneric particle = new FXGeneric(level, x, y, z, mx, my, mz);
        particle.setMaxAge(16 + level.random.nextInt(16));
        particle.setParticles(384 + level.random.nextInt(16), 1, 1);
        particle.setSlowDown(0.75);
        particle.setAlphaKeyframes(1.0f, 0.0f);
        particle.setScale((float) (0.7 + level.random.nextGaussian() * 0.3));
        particle.setColor(0.25f, 0.25f, 1.0f);
        particle.setRandomMovementScale(0.01f, 0.01f, 0.01f);
        add(particle);
    }

    private static void add(FXGeneric particle) {
        Minecraft.getInstance().particleEngine.add(particle);
    }

    private static ClientLevel asClient(Level level) {
        return level instanceof ClientLevel clientLevel ? clientLevel : Minecraft.getInstance().level;
    }
}
