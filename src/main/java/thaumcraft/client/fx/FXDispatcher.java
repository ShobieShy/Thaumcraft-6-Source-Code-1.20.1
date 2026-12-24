package thaumcraft.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.client.fx.beams.FXArc;
import thaumcraft.client.fx.beams.FXBeamBore;
import thaumcraft.client.fx.beams.FXBeamWand;
import thaumcraft.client.fx.beams.FXBolt;
import thaumcraft.client.fx.other.FXBoreStream;
import thaumcraft.client.fx.other.FXEssentiaStream;
import thaumcraft.client.fx.other.FXShieldRunes;
import thaumcraft.client.fx.other.FXVoidStream;
import thaumcraft.client.fx.particles.FXBlockRunes;
import thaumcraft.client.fx.particles.FXBlockWard;
import thaumcraft.client.fx.particles.FXBoreParticles;
import thaumcraft.client.fx.particles.FXBoreSparkle;
import thaumcraft.client.fx.particles.FXCrucibleBubble;
import thaumcraft.client.fx.particles.FXEssentiaTrail;
import thaumcraft.client.fx.particles.FXFireMote;
import thaumcraft.client.fx.particles.FXTaintParticle;
import thaumcraft.client.fx.particles.FXGeneric;
import thaumcraft.client.fx.particles.FXGenericGui;
import thaumcraft.client.fx.particles.FXPlane;
import thaumcraft.client.fx.particles.FXSlimyBubble;
import thaumcraft.client.fx.particles.FXSmokeSpiral;
import thaumcraft.client.fx.particles.FXSwarm;
import thaumcraft.client.fx.particles.FXVent;
import thaumcraft.client.fx.particles.FXVent2;
import thaumcraft.client.fx.particles.FXVisSparkle;
import thaumcraft.client.fx.particles.FXWisp;
import thaumcraft.init.ModSounds;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * FXDispatcher - Central particle effect dispatcher for Thaumcraft.
 * Custom particles are added through {@code particleEngine.add} until
 * ModParticles registration is wired by the integrator.
 */
@OnlyIn(Dist.CLIENT)
public class FXDispatcher {
    
    public static FXDispatcher INSTANCE = new FXDispatcher();
    
    private final Random rand = new Random();
    private final List<DelayedParticle> delayed = new ArrayList<>();
    
    public Level getWorld() {
        return Minecraft.getInstance().level;
    }

    /**
     * Get the client level, required for spawning custom particles
     */
    private ClientLevel getClientLevel() {
        return Minecraft.getInstance().level;
    }

    /**
     * Add a custom particle to the particle engine
     */
    private void addParticle(net.minecraft.client.particle.Particle particle) {
        addParticle(particle, 0);
    }

    private void addParticle(net.minecraft.client.particle.Particle particle, int delay) {
        if (particle == null) {
            return;
        }
        if (delay > 0) {
            delayed.add(new DelayedParticle(particle, delay));
        } else {
            Minecraft.getInstance().particleEngine.add(particle);
        }
    }

    /**
     * Advance delayed FX queued by dispatcher methods. Called from client tick.
     */
    public void tick() {
        if (delayed.isEmpty()) {
            return;
        }
        Iterator<DelayedParticle> iterator = delayed.iterator();
        while (iterator.hasNext()) {
            DelayedParticle pending = iterator.next();
            pending.delay--;
            if (pending.delay <= 0) {
                Minecraft.getInstance().particleEngine.add(pending.particle);
                iterator.remove();
            }
        }
    }
    
    // ==================== Fire/Alumentum Effects ====================
    
    public void drawFireMote(float x, float y, float z, float vx, float vy, float vz, 
            float r, float g, float b, float alpha, float scale) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXFireMote particle = new FXFireMote(level, x, y, z, vx, vy, vz, r, g, b, scale);
            particle.setAlpha(alpha);
            addParticle(particle);
        }
    }
    
    public void drawAlumentum(float x, float y, float z, float vx, float vy, float vz, 
            float r, float g, float b, float alpha, float scale) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            // Alumentum uses fire motes but with layer 1 (additive blending)
            FXFireMote particle = new FXFireMote(level, x, y, z, vx, vy, vz, r, g, b, scale, 1);
            particle.setAlpha(alpha);
            addParticle(particle);
        }
    }
    
    // ==================== Taint Effects ====================
    
    /**
     * Draw taint corruption particles.
     */
    public void drawTaintParticles(float x, float y, float z, float vx, float vy, float vz, float scale) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXTaintParticle particle = new FXTaintParticle(level, x, y, z, vx, vy, vz, scale);
            addParticle(particle);
        }
    }
    
    // ==================== Lightning/Spark Effects ====================
    
    public void drawLightningFlash(double x, double y, double z, float r, float g, float b, float alpha, float scale) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        FXGeneric fb = new FXGeneric(level, x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(5 + rand.nextInt(5));
        fb.setGridSize(16);
        fb.setColor(r, g, b);
        fb.setAlphaF(alpha, 0.0f);
        fb.setParticles(108 + rand.nextInt(4), 1, 1);
        fb.setScale(scale);
        fb.setLayer(0);
        fb.setRotationSpeedWithStart(rand.nextFloat(), 0.0f);
        addParticle(fb);
    }
    
    public void spark(double x, double y, double z, float size, float r, float g, float b, float a) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        FXGeneric fb = new FXGeneric(level, x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(5 + rand.nextInt(5));
        fb.setAlphaF(a);
        fb.setColor(r, g, b);
        fb.setGridSize(16);
        fb.setParticles(8 + rand.nextInt(3) * 16, 8, 1);
        fb.setScale(size);
        fb.setFlipped(rand.nextBoolean());
        addParticle(fb);
    }
    
    public void sparkle(float x, float y, float z, float r, float g, float b) {
        if (rand.nextInt(6) < 4) {
            drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, r, g, b, 0.9f, true, 320, 16, 1, 6 + rand.nextInt(4), 0, 0.6f + rand.nextFloat() * 0.2f, 0.0f, 0);
        }
    }
    
    /**
     * Creates a slimy bubble particle effect (for liquid death / flux goo).
     * Animated bubble that rises, inflates, and pops.
     */
    public void slimyBubbleFX(float x, float y, float z, float scale, float r, float g, float b) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXSlimyBubble bubble = new FXSlimyBubble(level, x, y, z, scale, r, g, b);
            addParticle(bubble);
        }
    }
    
    // ==================== Generic Particle Drawing ====================
    
    public void drawGenericParticles(double x, double y, double z, double mx, double my, double mz, 
            float r, float g, float b, float alpha, boolean loop, int start, int num, int inc, 
            int age, int delay, float scale, float rot, int layer) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXGeneric particle = new FXGeneric(level, x, y, z, mx, my, mz);
            particle.setColor(r, g, b);
            particle.setAlphaF(alpha);
            particle.setLoop(loop);
            particle.setParticles(start, num, inc);
            particle.setMaxAge(age);
            particle.setScale(scale);
            particle.setRotationSpeed(rot);
            particle.setLayer(layer);
            addParticle(particle, delay);
        }
    }
    
    public void drawGenericParticles16(double x, double y, double z, double x2, double y2, double z2, 
            float r, float g, float b, float alpha, boolean loop, int start, int num, int inc, 
            int age, int delay, float scale, float rot, int layer) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXGeneric particle = new FXGeneric(level, x, y, z, x2, y2, z2);
            particle.setGridSize(16);
            particle.setColor(r, g, b);
            particle.setAlphaF(alpha);
            particle.setLoop(loop);
            particle.setParticles(start, num, inc);
            particle.setMaxAge(age);
            particle.setScale(scale);
            particle.setRotationSpeed(rot);
            particle.setLayer(layer);
            addParticle(particle, delay);
        }
    }
    
    public void drawGenericParticles(double x, double y, double z, double mx, double my, double mz, GenPart part) {
        ClientLevel level = getClientLevel();
        if (level == null || part == null) {
            return;
        }
        FXGeneric fb = new FXGeneric(level, x, y, z, mx, my, mz);
        fb.setMaxAge(part.age > 0 ? part.age : 20);
        fb.setColorRange(part.redStart, part.greenStart, part.blueStart, part.redEnd, part.greenEnd, part.blueEnd);
        if (part.alphas != null && part.alphas.length > 0) {
            fb.setAlphaF(part.alphas);
        } else {
            fb.setAlphaF(part.alpha);
        }
        fb.setLoop(part.loop);
        fb.setParticles(part.partStart, part.partNum, part.partInc);
        if (part.scales != null && part.scales.length > 0) {
            fb.setScale(part.scales);
        } else {
            fb.setScale(part.scale);
        }
        fb.setLayer(part.layer);
        fb.setRotationSpeedWithStart(part.rotstart, part.rot);
        fb.setSlowDown(part.slowDown);
        fb.setGravity(part.grav);
        fb.setGridSize(part.grid);
        addParticle(fb, part.delay);
    }
    
    // ==================== Crucible Effects ====================
    
    /**
     * Create a colored bubble in the crucible.
     */
    public void crucibleBubble(float x, float y, float z, float cr, float cg, float cb) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXCrucibleBubble bubble = new FXCrucibleBubble(level, x, y, z, cr, cg, cb);
            addParticle(bubble);
        }
    }
    
    /**
     * Create boiling bubbles in the crucible.
     */
    public void crucibleBoil(BlockPos pos, Object tile, int aspectColor) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            // Extract color from aspect
            float r = ((aspectColor >> 16) & 0xFF) / 255.0f;
            float g = ((aspectColor >> 8) & 0xFF) / 255.0f;
            float b = (aspectColor & 0xFF) / 255.0f;
            
            for (int a = 0; a < 2; a++) {
                double x = pos.getX() + 0.2f + rand.nextFloat() * 0.6f;
                double y = pos.getY() + 0.65f;
                double z = pos.getZ() + 0.2f + rand.nextFloat() * 0.6f;
                
                FXCrucibleBubble bubble = new FXCrucibleBubble(level, x, y, z, r, g, b);
                addParticle(bubble);
            }
        }
    }
    
    /**
     * Create frothy splash particles on crucible surface.
     */
    public void crucibleFroth(float x, float y, float z) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            // Small white splash particle
            FXGeneric splash = new FXGeneric(level, x, y, z, 
                    (rand.nextFloat() - 0.5f) * 0.02, 0.02, (rand.nextFloat() - 0.5f) * 0.02);
            splash.setColor(0.9f, 0.9f, 1.0f);
            splash.setAlphaF(0.6f);
            splash.setMaxAge(6 + rand.nextInt(4));
            splash.setScale(0.2f + rand.nextFloat() * 0.1f);
            splash.setParticles(160, 1, 1);
            addParticle(splash);
        }
    }
    
    /**
     * Create dripping particles from crucible overflow.
     */
    public void crucibleFrothDown(float x, float y, float z) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            // Dripping particle that falls
            FXGeneric drip = new FXGeneric(level, x, y, z, 0, -0.01, 0);
            drip.setColor(0.6f, 0.7f, 0.9f);
            drip.setAlphaF(0.5f);
            drip.setMaxAge(15 + rand.nextInt(10));
            drip.setScale(0.15f);
            drip.setParticles(160, 1, 1);
            drip.setGravity(0.05f);
            addParticle(drip);
        }
    }
    
    // ==================== Bamf/Teleport Effects ====================
    
    public void drawBamf(BlockPos p, boolean sound, boolean flair, Direction side) {
        drawBamf(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, sound, flair, side);
    }
    
    public void drawBamf(BlockPos p, float r, float g, float b, boolean sound, boolean flair, Direction side) {
        drawBamf(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, r, g, b, sound, flair, side);
    }
    
    public void drawBamf(BlockPos p, int color, boolean sound, boolean flair, Direction side) {
        Color c = new Color(color);
        drawBamf(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 
                c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, sound, flair, side);
    }
    
    public void drawBamf(double x, double y, double z, int color, boolean sound, boolean flair, Direction side) {
        Color c = new Color(color);
        drawBamf(x, y, z, c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, sound, flair, side);
    }
    
    public void drawBamf(double x, double y, double z, boolean sound, boolean flair, Direction side) {
        drawBamf(x, y, z, 0.5f, 0.1f, 0.6f, sound, flair, side);
    }
    
    /**
     * Create a "bamf" teleportation poof effect with custom colors.
     */
    public void drawBamf(double x, double y, double z, float r, float g, float b, boolean sound, boolean flair, Direction side) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        if (sound) {
            level.playLocalSound(x, y, z, ModSounds.POOF.get(), SoundSource.BLOCKS, 
                    0.4f, 1.0f + (float) rand.nextGaussian() * 0.05f, false);
        }

        for (int a = 0; a < 6 + rand.nextInt(3) + 2; ++a) {
            double vx = (0.05f + rand.nextFloat() * 0.05f) * (rand.nextBoolean() ? -1 : 1);
            double vy = (0.05f + rand.nextFloat() * 0.05f) * (rand.nextBoolean() ? -1 : 1);
            double vz = (0.05f + rand.nextFloat() * 0.05f) * (rand.nextBoolean() ? -1 : 1);
            if (side != null) {
                vx += side.getStepX() * 0.1f;
                vy += side.getStepY() * 0.1f;
                vz += side.getStepZ() * 0.1f;
            }
            FXGeneric fb2 = new FXGeneric(level, x + vx * 2.0, y + vy * 2.0, z + vz * 2.0, vx / 2.0, vy / 2.0, vz / 2.0);
            fb2.setMaxAge(20 + rand.nextInt(15));
            fb2.setColor(
                    Mth.clamp(r * (1.0f + (float) rand.nextGaussian() * 0.1f), 0.0f, 1.0f),
                    Mth.clamp(g * (1.0f + (float) rand.nextGaussian() * 0.1f), 0.0f, 1.0f),
                    Mth.clamp(b * (1.0f + (float) rand.nextGaussian() * 0.1f), 0.0f, 1.0f));
            fb2.setAlphaF(1.0f, 0.1f);
            fb2.setGridSize(16);
            fb2.setParticles(123, 5, 1);
            fb2.setScale(3.0f, 4.0f + rand.nextFloat() * 3.0f);
            fb2.setLayer(1);
            fb2.setSlowDown(0.7);
            fb2.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -1.0f : 1.0f);
            addParticle(fb2);
        }
        if (flair) {
            for (int a = 0; a < 2 + rand.nextInt(3); ++a) {
                double vx = (0.025f + rand.nextFloat() * 0.025f) * (rand.nextBoolean() ? -1 : 1);
                double vy = (0.025f + rand.nextFloat() * 0.025f) * (rand.nextBoolean() ? -1 : 1);
                double vz = (0.025f + rand.nextFloat() * 0.025f) * (rand.nextBoolean() ? -1 : 1);
                drawWispyMotes(x + vx * 2.0, y + vy * 2.0, z + vz * 2.0, vx, vy, vz, 15 + rand.nextInt(10), -0.01f);
            }
            FXGeneric fb3 = new FXGeneric(level, x, y, z, 0.0, 0.0, 0.0);
            fb3.setMaxAge(10 + rand.nextInt(5));
            fb3.setColor(1.0f, 0.9f, 1.0f);
            fb3.setAlphaF(1.0f, 0.0f);
            fb3.setGridSize(16);
            fb3.setParticles(77, 1, 1);
            fb3.setScale(10.0f + rand.nextFloat() * 2.0f, 0.0f);
            fb3.setLayer(0);
            fb3.setRotationSpeedWithStart(rand.nextFloat(), (float) rand.nextGaussian());
            addParticle(fb3);
        }
        for (int a = 0; a < (flair ? 2 : 0) + rand.nextInt(3); ++a) {
            drawCurlyWisp(x, y, z, 0.0, 0.0, 0.0, 1.0f, (0.9f + rand.nextFloat() * 0.1f + r) / 2.0f, (0.1f + g) / 2.0f, (0.5f + rand.nextFloat() * 0.1f + b) / 2.0f, 0.75f, side, a, 0, 0);
        }
    }
    
    // ==================== Wispy Motes ====================
    
    /**
     * Create wispy mote particles rising from a block.
     */
    public void drawWispyMotesOnBlock(BlockPos pp, int age, float grav) {
        drawWispyMotes(pp.getX() + rand.nextFloat(), pp.getY(), pp.getZ() + rand.nextFloat(), 0.0, 0.0, 0.0, age, 0.4f + rand.nextFloat() * 0.6f, 0.6f + rand.nextFloat() * 0.4f, 0.6f + rand.nextFloat() * 0.4f, grav);
    }
    
    /**
     * Create a wispy mote particle with velocity.
     */
    public void drawWispyMotes(double x, double y, double z, double vx, double vy, double vz, int age, float grav) {
        drawWispyMotes(x, y, z, vx, vy, vz, age, 0.25f + rand.nextFloat() * 0.75f, 0.25f + rand.nextFloat() * 0.75f, 0.25f + rand.nextFloat() * 0.75f, grav);
    }
    
    /**
     * Create a colored wispy mote particle.
     */
    public void drawWispyMotes(double x, double y, double z, double vx, double vy, double vz, 
            int age, float r, float g, float b, float grav) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXGeneric mote = new FXGeneric(level, x, y, z, vx, vy, vz);
            mote.setMaxAge((int) ((age > 0 ? age : 15) + (age > 0 ? age : 15) / 2 * rand.nextFloat()));
            mote.setColor(r, g, b);
            mote.setAlphaF(0.0f, 0.6f, 0.6f, 0.0f);
            mote.setGridSize(64);
            mote.setParticles(512, 16, 1);
            mote.setScale(1.0f, 0.5f);
            mote.setLoop(true);
            mote.setWind(0.001);
            mote.setGravity(grav);
            mote.setRandomMovementScale(0.0025f, 0.0f, 0.0025f);
            addParticle(mote);
        }
    }
    
    // ==================== Scan Effects ====================
    
    /**
     * Highlight a block with scan sparkles.
     */
    public void scanHighlight(BlockPos p) {
        Level level = getWorld();
        if (level == null) return;
        
        AABB bb = level.getBlockState(p).getShape(level, p).bounds().move(p);
        scanHighlight(bb);
    }
    
    /**
     * Highlight an entity with scan sparkles.
     */
    public void scanHighlight(Entity e) {
        scanHighlight(e.getBoundingBox());
    }
    
    /**
     * Highlight a bounding box with scan sparkles.
     */
    public void scanHighlight(AABB bb) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        int num = Mth.ceil(bb.getSize() * 2.0);
        double ax = (bb.minX + bb.maxX) / 2.0;
        double ay = (bb.minY + bb.maxY) / 2.0;
        double az = (bb.minZ + bb.maxZ) / 2.0;
        for (Direction face : Direction.values()) {
            double mx = 0.5 + face.getStepX() * 0.51;
            double my = 0.5 + face.getStepY() * 0.51;
            double mz = 0.5 + face.getStepZ() * 0.51;
            for (int a = 0; a < num * 2; ++a) {
                double x = mx;
                double y = my;
                double z = mz;
                x += rand.nextGaussian() * (bb.maxX - bb.minX);
                y += rand.nextGaussian() * (bb.maxY - bb.minY);
                z += rand.nextGaussian() * (bb.maxZ - bb.minZ);
                x = Mth.clamp(x, bb.minX - ax, bb.maxX - ax);
                y = Mth.clamp(y, bb.minY - ay, bb.maxY - ay);
                z = Mth.clamp(z, bb.minZ - az, bb.maxZ - az);
                float r = Mth.nextInt(rand, 16, 32) / 255.0f;
                float g = Mth.nextInt(rand, 132, 165) / 255.0f;
                float b = Mth.nextInt(rand, 223, 239) / 255.0f;
                drawSimpleSparkle(rand, ax + x, ay + y, az + z, 0.0, 0.0, 0.0, 0.4f + (float) rand.nextGaussian() * 0.1f, r, g, b, rand.nextInt(10), 1.0f, 0.0f, 4);
            }
        }
    }
    
    /**
     * Create sparkles flowing from block toward a point.
     */
    public void drawBlockSparkles(BlockPos p, Vec3 start) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        AABB bs = level.getBlockState(p).getShape(level, p).bounds().move(p).inflate(0.1);
        int num = (int) (bs.getSize() * 20.0);
        for (Direction face : Direction.values()) {
            BlockState state = level.getBlockState(p.relative(face));
            if (!state.isSolidRender(level, p.relative(face))) {
                boolean rx = face.getStepX() == 0;
                boolean ry = face.getStepY() == 0;
                boolean rz = face.getStepZ() == 0;
                double mx = 0.5 + face.getStepX() * 0.51;
                double my = 0.5 + face.getStepY() * 0.51;
                double mz = 0.5 + face.getStepZ() * 0.51;
                for (int a = 0; a < num * 2; ++a) {
                    double x = mx;
                    double y = my;
                    double z = mz;
                    if (rx) {
                        x += rand.nextGaussian() * 0.6;
                    }
                    if (ry) {
                        y += rand.nextGaussian() * 0.6;
                    }
                    if (rz) {
                        z += rand.nextGaussian() * 0.6;
                    }
                    x = Mth.clamp(x, bs.minX - p.getX(), bs.maxX - p.getX());
                    y = Mth.clamp(y, bs.minY - p.getY(), bs.maxY - p.getY());
                    z = Mth.clamp(z, bs.minZ - p.getZ(), bs.maxZ - p.getZ());
                    float r = Mth.nextInt(rand, 255, 255) / 255.0f;
                    float g = Mth.nextInt(rand, 189, 255) / 255.0f;
                    float b = Mth.nextInt(rand, 64, 255) / 255.0f;
                    Vec3 v1 = new Vec3(p.getX() + x, p.getY() + y, p.getZ() + z);
                    double delay = rand.nextInt(5) + v1.distanceTo(start) * 16.0;
                    drawSimpleSparkle(rand, p.getX() + x, p.getY() + y, p.getZ() + z, 0.0, 0.0025, 0.0, 0.4f + (float) rand.nextGaussian() * 0.1f, r, g, b, (int) delay, 1.0f, 0.01f, 16);
                }
            }
        }
    }
    
    /**
     * Create a simple sparkle particle.
     */
    public void drawSimpleSparkle(Random rand, double x, double y, double z, double x2, double y2, double z2, 
            float scale, float r, float g, float b, int delay, float decay, float grav, int baseAge) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            boolean sp = rand.nextFloat() < 0.2;
            FXGeneric fb = new FXGeneric(level, x, y, z, x2, y2, z2);
            int age = baseAge * 4 + rand.nextInt(Math.max(1, baseAge));
            fb.setMaxAge(age);
            fb.setColor(r, g, b);
            float[] alphas = new float[6 + rand.nextInt(Math.max(1, age / 3))];
            for (int a = 1; a < alphas.length - 1; ++a) {
                alphas[a] = rand.nextFloat();
            }
            fb.setAlphaF(alphas);
            fb.setParticles(sp ? 320 : 512, 16, 1);
            fb.setLoop(true);
            fb.setGravity(grav);
            fb.setScale(scale, scale * 2.0f);
            fb.setLayer(0);
            fb.setSlowDown(decay);
            fb.setRandomMovementScale(5.0E-4f, 0.001f, 5.0E-4f);
            fb.setWind(5.0E-4);
            addParticle(fb, delay);
        }
    }
    
    /**
     * Create a line of sparkle particles.
     */
    public void drawLineSparkle(Random rand, double x, double y, double z, double x2, double y2, double z2, 
            float scale, float r, float g, float b, int delay, float decay, float grav, int baseAge) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        boolean sp = rand.nextFloat() < 0.2;
        FXGeneric fb = new FXGeneric(level, x, y, z, x2, y2, z2);
        int age = baseAge * 4 + rand.nextInt(Math.max(1, baseAge));
        fb.setMaxAge(age);
        fb.setColor(r, g, b);
        fb.setAlphaF(0.0f, 1.0f, 0.0f);
        fb.setParticles(sp ? 320 : 512, 16, 1);
        fb.setLoop(true);
        fb.setGravity(grav);
        fb.setScale(scale, scale * 2.0f, scale);
        fb.setLayer(0);
        fb.setSlowDown(decay);
        fb.setRandomMovementScale(5.0E-5f, 0.0f, 5.0E-5f);
        addParticle(fb, delay);
    }
    
    // ==================== Block Mist/Fog ====================
    
    public void drawBlockMistParticles(BlockPos p, int c) {
        ClientLevel level = getClientLevel();
        if (level == null) return;

        AABB bs = level.getBlockState(p).getShape(level, p).bounds();
        Color color = new Color(c);
        for (int a = 0; a < 8; ++a) {
            double x = p.getX() + bs.minX + rand.nextFloat() * (bs.maxX - bs.minX);
            double y = p.getY() + bs.minY + rand.nextFloat() * (bs.maxY - bs.minY);
            double z = p.getZ() + bs.minZ + rand.nextFloat() * (bs.maxZ - bs.minZ);
            FXGeneric fb = new FXGeneric(level, x, y, z, rand.nextGaussian() * 0.01, rand.nextFloat() * 0.075, rand.nextGaussian() * 0.01);
            fb.setMaxAge(50 + rand.nextInt(25));
            fb.setColor(color.getRed() / 255.0f, color.getGreen() / 255.0f, color.getBlue() / 255.0f);
            fb.setAlphaF(0.0f, 0.5f, 0.4f, 0.3f, 0.2f, 0.1f, 0.0f);
            fb.setGridSize(16);
            fb.setParticles(56, 1, 1);
            fb.setScale(5.0f, 1.0f);
            fb.setLayer(0);
            fb.setSlowDown(1.0);
            fb.setGravity(0.1f);
            fb.setWind(0.001);
            fb.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -1.0f : 1.0f);
            addParticle(fb);
        }
    }
    
    public void drawBlockMistParticlesFlat(BlockPos p, int c) {
        ClientLevel level = getClientLevel();
        if (level == null) return;

        Color color = new Color(c);
        for (int a = 0; a < 6; ++a) {
            double x = p.getX() + rand.nextFloat();
            double y = p.getY() + rand.nextFloat() * 0.125f;
            double z = p.getZ() + rand.nextFloat();
            FXGeneric fb = new FXGeneric(level, x, y, z, (rand.nextFloat() - rand.nextFloat()) * 0.005, 0.005, (rand.nextFloat() - rand.nextFloat()) * 0.005);
            fb.setMaxAge(400 + rand.nextInt(100));
            fb.setColor(color.getRed() / 255.0f, color.getGreen() / 255.0f, color.getBlue() / 255.0f);
            fb.setAlphaF(1.0f, 0.0f);
            fb.setGridSize(8);
            fb.setParticles(24, 1, 1);
            fb.setScale(2.0f, 5.0f);
            fb.setLayer(0);
            fb.setSlowDown(1.0);
            fb.setWind(0.001);
            fb.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -1.0f : 1.0f);
            addParticle(fb);
        }
    }
    
    public void drawFocusCloudParticle(double x, double y, double z, double mx, double my, double mz, int c) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        Color color = new Color(c);
        FXGeneric fb = new FXGeneric(level, x, y, z, mx, my, mz);
        fb.setMaxAge(20 + rand.nextInt(10));
        fb.setColor(color.getRed() / 255.0f, color.getGreen() / 255.0f, color.getBlue() / 255.0f);
        fb.setAlphaF(0.0f, 0.66f, 0.0f);
        fb.setGridSize(16);
        fb.setParticles(56 + rand.nextInt(4), 1, 1);
        fb.setScale(5.0f + rand.nextFloat(), 10.0f + rand.nextFloat());
        fb.setLayer(0);
        fb.setSlowDown(0.99);
        fb.setWind(0.001);
        fb.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -0.25f : 0.25f);
        addParticle(fb);
    }
    
    // ==================== Vis/Aura Effects ====================
    
    public void visSparkle(int x, int y, int z, int x2, int y2, int z2, int color) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            Color c = new Color(color);
            FXVisSparkle particle = new FXVisSparkle(level, 
                    x + rand.nextFloat(), y + rand.nextFloat(), z + rand.nextFloat(),
                    x2 + 0.5, y2 + 0.5, z2 + 0.5);
            particle.setColor(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f);
            addParticle(particle);
        }
    }
    
    public void drawLevitatorParticles(double x, double y, double z, double x2, double y2, double z2) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        FXGeneric fb = new FXGeneric(level, x, y, z, x2, y2, z2);
        fb.setMaxAge(200 + rand.nextInt(100));
        fb.setColor(0.5f, 0.5f, 0.2f);
        fb.setAlphaF(0.3f, 0.0f);
        fb.setGridSize(16);
        fb.setParticles(56, 1, 1);
        fb.setScale(2.0f, 5.0f);
        fb.setLayer(0);
        fb.setSlowDown(1.0);
        fb.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -1.0f : 1.0f);
        addParticle(fb);
    }
    
    public void drawStabilizerParticles(double x, double y, double z, double x2, double y2, double z2, int life) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        FXGeneric fb = new FXGeneric(level, x, y, z, x2, y2, z2);
        fb.setMaxAge(life + rand.nextInt(Math.max(1, life)));
        fb.setColor(0.5f, 0.2f, 0.5f);
        fb.setAlphaF(0.3f, 0.0f);
        fb.setGridSize(16);
        fb.setParticles(72 + rand.nextInt(4), 1, 1);
        fb.setScale(1.0f, 10.0f);
        fb.setLayer(0);
        fb.setSlowDown(1.01);
        fb.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -1.0f : 1.0f);
        addParticle(fb);
    }
    
    public void drawGolemFlyParticles(double x, double y, double z, double x2, double y2, double z2) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        try {
            FXGeneric fb = new FXGeneric(level, x, y, z, x2, y2, z2);
            fb.setMaxAge(20 + rand.nextInt(5));
            fb.setAlphaF(0.3f, 0.0f);
            fb.setGridSize(16);
            fb.setParticles(56, 1, 1);
            fb.setScale(1.5f, 3.0f, 8.0f);
            fb.setLayer(0);
            fb.setSlowDown(1.0);
            fb.setWind(0.001);
            fb.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -1.0f : 1.0f);
            addParticle(fb);
        } catch (Exception ignored) {
        }
    }
    
    public void drawPollutionParticles(BlockPos p) {
        ClientLevel level = getClientLevel();
        if (level == null) return;

        float x = p.getX() + 0.2f + rand.nextFloat() * 0.6f;
        float y = p.getY() + 0.2f + rand.nextFloat() * 0.6f;
        float z = p.getZ() + 0.2f + rand.nextFloat() * 0.6f;
        FXGeneric fb = new FXGeneric(level, x, y, z, (rand.nextFloat() - rand.nextFloat()) * 0.005, 0.02, (rand.nextFloat() - rand.nextFloat()) * 0.005);
        fb.setMaxAge(100 + rand.nextInt(60));
        fb.setColor(1.0f, 0.3f, 0.9f);
        fb.setAlphaF(0.5f, 0.0f);
        fb.setGridSize(16);
        fb.setParticles(56, 1, 1);
        fb.setScale(2.0f, 5.0f);
        fb.setLayer(1);
        fb.setSlowDown(1.0);
        fb.setWind(0.001);
        fb.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? -1.0f : 1.0f);
        addParticle(fb);
    }
    
    // ==================== Essentia Effects ====================
    
    /**
     * Create an essentia stream flowing from source to target.
     * Uses FXEssentiaTrail for a flowing chain of particles.
     */
    public void essentiaTrailFx(BlockPos p1, BlockPos p2, int count, int color, float scale, int ext) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        FXEssentiaStream fb = new FXEssentiaStream(level, p1.getX() + 0.5, p1.getY() + 0.5, p1.getZ() + 0.5, p2.getX() + 0.5, p2.getY() + 0.5, p2.getZ() + 0.5, count, color, scale, ext, 0.0);
        addParticle(fb);
    }
    
    /**
     * Create a small essentia drip/drop particle.
     */
    public void essentiaDropFx(double x, double y, double z, float r, float g, float b, float alpha) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            // Create a small colored drip particle
            FXGeneric drop = new FXGeneric(level, x, y, z, rand.nextGaussian() * 0.005, rand.nextGaussian() * 0.005, rand.nextGaussian() * 0.005);
            drop.setMaxAge(20 + rand.nextInt(10));
            drop.setColor(r, g, b);
            drop.setAlphaF(alpha);
            drop.setLoop(false);
            drop.setParticles(25, 1, 1);
            drop.setScale(0.4f + rand.nextFloat() * 0.2f, 0.2f);
            drop.setLayer(1);
            drop.setGravity(0.01f);
            drop.setRotationSpeed(0.0f);
            addParticle(drop);
        }
    }
    
    public void drawVentParticles(double x, double y, double z, double x2, double y2, double z2, int color) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXVent vent = new FXVent(level, x, y, z, x2, y2, z2, color);
            addParticle(vent);
        }
    }
    
    public void drawVentParticles(double x, double y, double z, double x2, double y2, double z2, int color, float scale) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXVent vent = new FXVent(level, x, y, z, x2, y2, z2, color);
            vent.setScale(scale);
            addParticle(vent);
        }
    }
    
    public void drawVentParticles2(double x, double y, double z, double x2, double y2, double z2, int color, float scale) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXVent2 vent = new FXVent2(level, x, y, z, x2, y2, z2, color);
            vent.setScale(scale);
            addParticle(vent);
            if (rand.nextInt(6) < 2) {
                drawGenericParticles(x, y, z, x2 / 2.0, y2 / 2.0, z2 / 2.0, 1.0f, 0.7f, 0.2f, 0.9f, true, 320, 16, 1, 10 + rand.nextInt(4), 0, 0.25f + rand.nextFloat() * 0.1f, 0.0f, 0);
            }
        }
    }
    
    public void jarSplashFx(double x, double y, double z) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        FXGeneric fb = new FXGeneric(level, x + rand.nextGaussian() * 0.075, y, z + rand.nextGaussian() * 0.075, rand.nextGaussian() * 0.015, 0.075f + rand.nextFloat() * 0.05f, rand.nextGaussian() * 0.015);
        fb.setMaxAge(20 + rand.nextInt(10));
        Color c = new Color(2650102);
        fb.setColor(c.getRed() / 255.0f, c.getGreen() / 255.0f, c.getBlue() / 255.0f);
        fb.setAlphaF(0.5f);
        fb.setLoop(false);
        fb.setParticles(73, 1, 1);
        fb.setScale(0.4f + rand.nextFloat() * 0.3f, 0.0f);
        fb.setLayer(1);
        fb.setGravity(0.3f);
        fb.setRotationSpeed(0.0f);
        addParticle(fb);
    }
    
    public void waterTrailFx(BlockPos p1, BlockPos p2, int count, int color, float scale) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        FXEssentiaStream fb = new FXEssentiaStream(level, p1.getX() + 0.5, p1.getY() + 0.66, p1.getZ() + 0.5, p2.getX() + 0.5, p2.getY() + 0.5, p2.getZ() + 0.5, count, color, scale, 0, 0.2);
        addParticle(fb);
    }
    
    // ==================== Infusion Effects ====================
    
    public void drawInfusionParticles1(double x, double y, double z, BlockPos pos, ItemStack stack) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXBoreParticles fb = new FXBoreParticles(level, x, y, z, pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5, (float) rand.nextGaussian() * 0.03f, (float) rand.nextGaussian() * 0.03f, (float) rand.nextGaussian() * 0.03f, stack).getObjectColor(pos);
            addParticle(fb);
        }
    }
    
    public void drawInfusionParticles2(double x, double y, double z, BlockPos pos, BlockState state, int md) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXBoreParticles fb = new FXBoreParticles(level, x, y, z, pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5, state, md).getObjectColor(pos);
            addParticle(fb);
        }
    }
    
    public void drawInfusionParticles3(double x, double y, double z, int x2, int y2, int z2) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXBoreSparkle fb = new FXBoreSparkle(level, x, y, z, x2 + 0.5, y2 - 0.5, z2 + 0.5);
            fb.setColor(0.4f + rand.nextFloat() * 0.2f, 0.2f, 0.6f + rand.nextFloat() * 0.3f);
            addParticle(fb);
        }
    }
    
    public void drawInfusionParticles4(double x, double y, double z, int x2, int y2, int z2) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXBoreSparkle fb = new FXBoreSparkle(level, x, y, z, x2 + 0.5, y2 - 0.5, z2 + 0.5);
            fb.setColor(0.2f, 0.6f + rand.nextFloat() * 0.3f, 0.3f);
            addParticle(fb);
        }
    }
    
    // ==================== Arc/Lightning ====================
    
    public void arcLightning(double x, double y, double z, double tx, double ty, double tz, float r, float g, float b, float h) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXArc arc = new FXArc(level, x, y, z, tx, ty, tz, r, g, b, h);
            addParticle(arc);
        }
    }
    
    public void arcBolt(double x, double y, double z, double tx, double ty, double tz, float r, float g, float b, float width) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXBolt bolt = new FXBolt(level, x, y, z, tx, ty, tz, r, g, b, width);
            addParticle(bolt);
        }
    }
    
    // ==================== Beam Effects ====================
    
    /**
     * Create or update a continuous beam from a living entity to a target point.
     * Used for wand/gauntlet casting effects.
     * 
     * @param p The source entity (caster)
     * @param tx Target X coordinate
     * @param ty Target Y coordinate
     * @param tz Target Z coordinate
     * @param type Beam texture type (0-3)
     * @param color Beam color as packed RGB int
     * @param reverse Reverse UV scroll direction
     * @param endmod End width modifier
     * @param input Existing beam particle to update, or null to create new
     * @param impact Impact flash counter (triggers flash effect when > 0)
     * @return The beam particle instance for subsequent calls
     */
    public Object beamCont(LivingEntity p, double tx, double ty, double tz, int type, int color, boolean reverse, float endmod, Object input, int impact) {
        ClientLevel level = getClientLevel();
        if (level == null) return null;
        
        FXBeamWand beam = null;
        Color c = new Color(color);
        
        // Check if we have an existing beam to update
        if (input instanceof FXBeamWand existingBeam) {
            beam = existingBeam;
        }
        
        // Create new beam if needed
        if (beam == null || !beam.isAlive()) {
            beam = new FXBeamWand(level, p, tx, ty, tz, 
                    c.getRed() / 255.0f, c.getGreen() / 255.0f, c.getBlue() / 255.0f, 8);
            beam.setType(type);
            beam.setEndMod(endmod);
            beam.setReverse(reverse);
            addParticle(beam);
        } else {
            // Update existing beam
            beam.updateBeam(tx, ty, tz);
            beam.setEndMod(endmod);
            beam.impact = impact;
        }
        
        return beam;
    }
    
    /**
     * Create or update a point-to-point beam (not attached to entity).
     * Used for arcane bore mining beams, infusion effects, etc.
     * 
     * @param px Source X coordinate
     * @param py Source Y coordinate
     * @param pz Source Z coordinate
     * @param tx Target X coordinate
     * @param ty Target Y coordinate
     * @param tz Target Z coordinate
     * @param type Beam texture type (0-3)
     * @param color Beam color as packed RGB int
     * @param reverse Reverse UV scroll direction
     * @param endmod End width modifier
     * @param input Existing beam particle to update, or null to create new
     * @param impact Impact flash counter (triggers flash effect when > 0)
     * @return The beam particle instance for subsequent calls
     */
    public Object beamBore(double px, double py, double pz, double tx, double ty, double tz, int type, int color, boolean reverse, float endmod, Object input, int impact) {
        ClientLevel level = getClientLevel();
        if (level == null) return null;
        
        FXBeamBore beam = null;
        Color c = new Color(color);
        
        // Check if we have an existing beam to update
        if (input instanceof FXBeamBore existingBeam) {
            beam = existingBeam;
        }
        
        // Create new beam if needed
        if (beam == null || !beam.isAlive()) {
            beam = new FXBeamBore(level, px, py, pz, tx, ty, tz, 
                    c.getRed() / 255.0f, c.getGreen() / 255.0f, c.getBlue() / 255.0f, 8);
            beam.setType(type);
            beam.setEndMod(endmod);
            beam.setReverse(reverse);
            addParticle(beam);
        } else {
            // Update existing beam
            beam.updateBeam(px, py, pz, tx, ty, tz);
            beam.setEndMod(endmod);
            beam.impact = impact;
        }
        
        return beam;
    }
    
    // ==================== Misc Effects ====================
    
    public void burst(double sx, double sy, double sz, float size) {
        ClientLevel level = getClientLevel();
        if (level == null) return;

        FXGeneric fb = new FXGeneric(level, sx, sy, sz, 0.0, 0.0, 0.0);
        fb.setMaxAge(31);
        fb.setGridSize(16);
        fb.setParticles(208, 31, 1);
        fb.setScale(size);
        addParticle(fb);
    }
    
    public void excavateFX(BlockPos pos, LivingEntity p, int progress) {
        // Block breaking animation is handled by vanilla
    }
    
    public void blockRunes(double x, double y, double z, float r, float g, float b, int dur, float grav) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXBlockRunes runes = new FXBlockRunes(level, x, y, z, r, g, b, dur);
            runes.setGravity(grav);
            addParticle(runes);
        }
    }
    
    public void blockRunes2(double x, double y, double z, float r, float g, float b, int dur, float grav) {
        blockRunes(x, y, z, r, g, b, dur, grav);
    }
    
    public void drawPedestalShield(BlockPos pos) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXShieldRunes fb = new FXShieldRunes(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, null, 8, 0.0f, 90.0f);
            addParticle(fb);
        }
    }
    
    public void blockWard(double x, double y, double z, Direction side, float r, float g, float b) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            // The r, g, b parameters here are actually hit coordinates on the block face (0-1)
            FXBlockWard ward = new FXBlockWard(level, x + 0.5, y + 0.5, z + 0.5, side, r, g, b);
            addParticle(ward);
        }
    }
    
    public void smokeSpiral(double x, double y, double z, float rad, int start, int miny, int color) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            Color c = new Color(color);
            FXSmokeSpiral spiral = new FXSmokeSpiral(level, x, y, z, rad, start, miny);
            spiral.setColor(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f);
            addParticle(spiral);
        }
    }
    
    public void drawCurlyWisp(double x, double y, double z, double vx, double vy, double vz, 
            float scale, float r, float g, float b, float a, Direction side, int seed, int layer, int delay) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        vx += (0.0025f + rand.nextFloat() * 0.005f) * (rand.nextBoolean() ? -1 : 1);
        vy += (0.0025f + rand.nextFloat() * 0.005f) * (rand.nextBoolean() ? -1 : 1);
        vz += (0.0025f + rand.nextFloat() * 0.005f) * (rand.nextBoolean() ? -1 : 1);
        if (side != null) {
            vx += side.getStepX() * 0.025f;
            vy += side.getStepY() * 0.025f;
            vz += side.getStepZ() * 0.025f;
        }
        FXGeneric fb2 = new FXGeneric(level, x + vx * 5.0, y + vy * 5.0, z + vz * 5.0, vx, vy, vz);
        if (seed > 0 && rand.nextBoolean()) {
            fb2.setAngles(90.0f * (float) rand.nextGaussian(), 90.0f * (float) rand.nextGaussian());
        }
        fb2.setMaxAge(25 + rand.nextInt(20 + 20 * seed));
        fb2.setColorRange(r, g, b, 0.1f, 0.0f, 0.1f);
        fb2.setAlphaF(a, 0.0f);
        fb2.setGridSize(16);
        fb2.setParticles(60 + rand.nextInt(4), 1, 1);
        fb2.setScale(5.0f * scale, (10.0f + rand.nextFloat() * 4.0f) * scale);
        fb2.setLayer(layer);
        fb2.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? (-2.0f - rand.nextFloat() * 2.0f) : (2.0f + rand.nextFloat() * 2.0f));
        addParticle(fb2, delay);
    }
    
    public void voidStreak(double x, double y, double z, double x2, double y2, double z2, int seed, float scale) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXVoidStream fb = new FXVoidStream(level, x, y, z, x2, y2, z2, seed, scale);
            addParticle(fb);
        }
    }
    
    public void furnaceLavaFx(int x, int y, int z, int facingX, int facingZ) {
        Level level = getWorld();
        if (level != null) {
            level.addParticle(ParticleTypes.LAVA, 
                    x + 0.5 + facingX * 0.6, y + 0.3, z + 0.5 + facingZ * 0.6, 0, 0, 0);
        }
    }
    
    public void bottleTaintBreak(double x, double y, double z) {
        Level level = getWorld();
        if (level == null) return;
        
        for (int i = 0; i < 8; i++) {
            level.addParticle(ParticleTypes.WITCH, x, y, z, 
                    rand.nextGaussian() * 0.15, rand.nextDouble() * 0.2, rand.nextGaussian() * 0.15);
        }
        level.playLocalSound(x, y, z, SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 
                1.0f, rand.nextFloat() * 0.1f + 0.9f, false);
    }
    
    public void cultistSpawn(double x, double y, double z, double a, double b, double c) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXGeneric fb = new FXGeneric(level, x, y, z, a, b, c);
            fb.setMaxAge(10 + rand.nextInt(10));
            fb.setColorRange(1.0f, 1.0f, 1.0f, 0.6f, 0.0f, 0.0f);
            fb.setAlphaF(0.8f);
            fb.setGridSize(16);
            fb.setParticles(160, 6, 1);
            fb.setScale(3.0f + rand.nextFloat() * 2.0f);
            fb.setLayer(1);
            addParticle(fb);
        }
    }
    
    public void pechsCurseTick(double posX, double posY, double posZ) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXGeneric fb2 = new FXGeneric(level, posX, posY, posZ, 0.0, 0.0, 0.0);
            fb2.setAngles(90.0f * (float) rand.nextGaussian(), 90.0f * (float) rand.nextGaussian());
            fb2.setMaxAge(50 + rand.nextInt(50));
            fb2.setColorRange(0.9f, 0.1f, 0.5f, 0.1f + rand.nextFloat() * 0.1f, 0.0f, 0.5f + rand.nextFloat() * 0.1f);
            fb2.setAlphaF(0.75f, 0.0f);
            fb2.setGridSize(8);
            fb2.setParticles(28 + rand.nextInt(4), 1, 1);
            fb2.setScale(3.0f, 5.0f + rand.nextFloat() * 2.0f);
            fb2.setLayer(0);
            fb2.setRotationSpeedWithStart(rand.nextFloat(), rand.nextBoolean() ? (-3.0f - rand.nextFloat() * 3.0f) : (3.0f + rand.nextFloat() * 3.0f));
            addParticle(fb2);
            drawWispyMotes(posX, posY, posZ, 0.0, 0.0, 0.0, 10 + rand.nextInt(10), -0.01f);
        }
    }
    
    public void wispFXEG(double posX, double posY, double posZ, Entity target) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXWisp particle = new FXWisp(level, posX, posY, posZ, target);
            addParticle(particle);
        }
    }
    
    public void drawSlash(double x, double y, double z, double x2, double y2, double z2, int dur) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXPlane fb = new FXPlane(level, x, y, z, x2, y2, z2, dur);
            addParticle(fb);
        }
    }
    
    /**
     * Create sparkle particles flying from a block to the bore entity.
     */
    public void boreDigFx(int x, int y, int z, Entity e, BlockState bi, int md, int delay) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        float p = 50.0f;
        for (int a = 0; a < p / delay; a++) {
            if (rand.nextInt(4) == 0) {
                FXBoreSparkle sparkle = new FXBoreSparkle(level, 
                        x + rand.nextFloat(), y + rand.nextFloat(), z + rand.nextFloat(), e);
                addParticle(sparkle);
            } else {
                FXBoreParticles debris = new FXBoreParticles(level,
                        x + rand.nextFloat(), y + rand.nextFloat(), z + rand.nextFloat(),
                        e.getX(), e.getY(), e.getZ(), bi, md);
                debris.setTarget(e);
                addParticle(debris);
            }
        }
    }
    
    public void sonicBoom(double x, double y, double z, Entity source, int duration) {
        ClientLevel level = getClientLevel();
        if (level == null || source == null) return;
        thaumcraft.client.fx.other.FXSonic fb = new thaumcraft.client.fx.other.FXSonic(level, x, y, z, source, duration);
        addParticle(fb);
    }
    
    public void boreTrailFx(BlockPos p1, Entity e, int count, int color, float scale, int ext) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        FXBoreStream fb = new FXBoreStream(level, p1.getX() + 0.5, p1.getY() + 0.5, p1.getZ() + 0.5, e.getX(), e.getY(), e.getZ(), scale);
        addParticle(fb);
    }
    
    // ==================== Entity Effects ====================
    
    public void splooshFX(Entity e) {
        Level level = getWorld();
        if (level != null) {
            level.addParticle(ParticleTypes.WITCH, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 
                    rand.nextGaussian() * 0.1, rand.nextGaussian() * 0.1, rand.nextGaussian() * 0.1);
        }
    }
    
    /**
     * Create explosion of taint particles from an entity.
     */
    public void taintsplosionFX(Entity e) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        for (int i = 0; i < 8; i++) {
            double px = e.getX() + rand.nextGaussian() * 0.3;
            double py = e.getY() + rand.nextFloat() * e.getBbHeight();
            double pz = e.getZ() + rand.nextGaussian() * 0.3;
            
            FXTaintParticle particle = new FXTaintParticle(level, px, py, pz,
                    rand.nextGaussian() * 0.15, rand.nextGaussian() * 0.15, rand.nextGaussian() * 0.15,
                    0.5f + rand.nextFloat() * 0.5f);
            addParticle(particle);
        }
    }
    
    /**
     * Create taint particles rising when tentacle emerges.
     */
    public void tentacleAriseFX(Entity e) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        int count = (int)(3 * e.getBbHeight());
        for (int i = 0; i < count; i++) {
            double px = e.getX() + rand.nextGaussian() * 0.3;
            double py = e.getY() + rand.nextFloat() * 0.3;
            double pz = e.getZ() + rand.nextGaussian() * 0.3;
            
            FXTaintParticle particle = new FXTaintParticle(level, px, py, pz,
                    rand.nextGaussian() * 0.02, 0.05 + rand.nextFloat() * 0.05, rand.nextGaussian() * 0.02,
                    0.4f + rand.nextFloat() * 0.3f);
            addParticle(particle);
        }
    }
    
    /**
     * Create taint splash when slime jumps.
     */
    public void slimeJumpFX(Entity e, int size) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        int count = 2 + size;
        for (int i = 0; i < count; i++) {
            double px = e.getX() + rand.nextGaussian() * 0.2 * size;
            double py = e.getY() + e.getBbHeight() / 2;
            double pz = e.getZ() + rand.nextGaussian() * 0.2 * size;
            
            FXTaintParticle particle = new FXTaintParticle(level, px, py, pz,
                    rand.nextGaussian() * 0.05, 0.05 + rand.nextFloat() * 0.05, rand.nextGaussian() * 0.05,
                    0.3f + rand.nextFloat() * 0.2f * size);
            addParticle(particle);
        }
    }
    
    /**
     * Create taint splatter when entity lands.
     */
    public void taintLandFX(Entity e) {
        ClientLevel level = getClientLevel();
        if (level == null) return;
        
        for (int i = 0; i < 4; i++) {
            double angle = rand.nextFloat() * Math.PI * 2;
            double speed = 0.05 + rand.nextFloat() * 0.05;
            
            FXTaintParticle particle = new FXTaintParticle(level, e.getX(), e.getY() + 0.1, e.getZ(),
                    Math.cos(angle) * speed, 0.02, Math.sin(angle) * speed,
                    0.3f + rand.nextFloat() * 0.2f);
            addParticle(particle);
        }
    }
    
    /**
     * Create a swarm particle that follows the target entity.
     * @param targetedEntity The entity to swarm around
     * @param speed Movement speed
     * @param turnSpeed Turn speed
     * @param pg Gravity
     * @return The created particle
     */
    public Object swarmParticleFX(Entity targetedEntity, float speed, float turnSpeed, float pg) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            // Spawn at random offset around target
            double x = targetedEntity.getX() + (rand.nextFloat() - rand.nextFloat()) * 2.0f;
            double y = targetedEntity.getY() + (rand.nextFloat() - rand.nextFloat()) * 2.0f;
            double z = targetedEntity.getZ() + (rand.nextFloat() - rand.nextFloat()) * 2.0f;
            
            // Purple/pink taint colors
            float r = 0.8f + rand.nextFloat() * 0.2f;
            float g = rand.nextFloat() * 0.4f;
            float b = 1.0f - rand.nextFloat() * 0.2f;
            
            FXSwarm swarm = new FXSwarm(level, x, y, z, targetedEntity, r, g, b, speed, turnSpeed, pg);
            addParticle(swarm);
            return swarm;
        }
        return null;
    }
    
    // ==================== Nitor Effects ====================
    
    /**
     * Draw the white core glow of a Nitor flame.
     */
    public void drawNitorCore(double x, double y, double z, double vx, double vy, double vz) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            FXGeneric particle = new FXGeneric(level, x, y, z, vx, vy, vz);
            particle.setMaxAge(10);
            particle.setColor(1.0f, 1.0f, 1.0f);
            particle.setAlphaF(1.0f);
            particle.setParticles(457, 1, 1);  // Bright glow particle
            particle.setScale(1.0f + (float)rand.nextGaussian() * 0.1f);
            particle.setLayer(1);
            particle.setRandomMovementScale(0.0002f, 0.0002f, 0.0002f);
            addParticle(particle);
        }
    }
    
    /**
     * Draw the colored flame particles of a Nitor.
     */
    public void drawNitorFlames(double x, double y, double z, double vx, double vy, double vz, int color, int delay) {
        ClientLevel level = getClientLevel();
        if (level != null) {
            Color c = new Color(color);
            FXGeneric particle = new FXGeneric(level, x, y, z, vx, vy, vz);
            particle.setMaxAge(10 + rand.nextInt(5));
            particle.setColor(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f);
            particle.setAlphaF(0.66f);
            particle.setLoop(true);
            particle.setGridSize(64);
            particle.setParticles(264, 8, 1);  // Flame animation
            particle.setScale(3.0f + rand.nextFloat());
            particle.setRandomMovementScale(0.0025f, 0.0f, 0.0025f);
            // Delay is not currently supported by FXGeneric - particle spawns immediately
            addParticle(particle);
        }
    }
    
    // ==================== GUI Effects ====================
    
    public void drawSimpleSparkleGui(Random rand, double x, double y, double x2, double y2, 
            float scale, float r, float g, float b, int delay, float decay, float grav) {
        ClientLevel level = getClientLevel();
        if (level == null) {
            return;
        }
        boolean sp = rand.nextFloat() < 0.2;
        FXGenericGui fb = new FXGenericGui(level, x, y, 0.0, x2, y2, 0.0);
        fb.setMaxAge(32 + rand.nextInt(8));
        fb.setColor(r, g, b);
        fb.setAlphaF(0.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 0.0f);
        fb.setParticles(sp ? 320 : 512, 16, 1);
        fb.setLoop(true);
        fb.setGravity(grav);
        fb.setScale(scale, scale * 2.0f);
        fb.setNoClip(false);
        fb.setLayer(4);
        fb.setSlowDown(decay);
        fb.setRandomMovementScale(0.025f, 0.025f, 0.0f);
        addParticle(fb, delay);
    }
    
    /**
     * GenPart - Generic particle configuration class.
     * Scalar fields remain for existing callers; optional arrays match original 1.12 keyframes.
     */
    public static class GenPart {
        public int age = 20;
        public float redStart = 1f, greenStart = 1f, blueStart = 1f;
        public float redEnd = 1f, greenEnd = 1f, blueEnd = 1f;
        public float alpha = 1f;
        public float[] alphas = null;
        public boolean loop = false;
        public int partStart = 0, partNum = 1, partInc = 1;
        public float scale = 1f;
        public float[] scales = null;
        public int layer = 0;
        public float rotstart = 0f, rot = 0f;
        public double slowDown = 0.9800000190734863;
        public float grav = 0f;
        public int grid = 64;
        public int delay = 0;
    }

    private static final class DelayedParticle {
        final net.minecraft.client.particle.Particle particle;
        int delay;

        DelayedParticle(net.minecraft.client.particle.Particle particle, int delay) {
            this.particle = particle;
            this.delay = delay;
        }
    }
}
