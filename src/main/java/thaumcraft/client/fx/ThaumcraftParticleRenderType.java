package thaumcraft.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;

/**
 * Particle render types that bind Thaumcraft's {@code textures/misc/particles.png}
 * atlas instead of the vanilla particle sheet. Custom TextureSheetParticle UVs
 * are laid out on a 64x64 (or 16x16) grid of that texture.
 */
@OnlyIn(Dist.CLIENT)
public final class ThaumcraftParticleRenderType implements ParticleRenderType {

    public static final ResourceLocation PARTICLES =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/particles.png");

    /** Original FX layer 0: additive glow. */
    public static final ThaumcraftParticleRenderType ADDITIVE =
            new ThaumcraftParticleRenderType("THAUMCRAFT_PARTICLE_ADDITIVE", true);

    /** Original FX layer 1: translucent. */
    public static final ThaumcraftParticleRenderType TRANSLUCENT =
            new ThaumcraftParticleRenderType("THAUMCRAFT_PARTICLE_TRANSLUCENT", false);

    private final String name;
    private final boolean additive;

    private ThaumcraftParticleRenderType(String name, boolean additive) {
        this.name = name;
        this.additive = additive;
    }

    public static ParticleRenderType forLayer(int layer) {
        return layer == 0 ? ADDITIVE : TRANSLUCENT;
    }

    @Override
    public void begin(BufferBuilder builder, TextureManager textureManager) {
        RenderSystem.depthMask(true);
        RenderSystem.enableBlend();
        if (additive) {
            RenderSystem.blendFunc(770, 1);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShader(GameRenderer::getParticleShader);
        RenderSystem.setShaderTexture(0, PARTICLES);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    @Override
    public void end(Tesselator tesselator) {
        tesselator.buildOrThrow();
    }

    @Override
    public String toString() {
        return name;
    }
}
