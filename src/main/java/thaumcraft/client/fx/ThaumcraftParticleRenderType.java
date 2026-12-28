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

@OnlyIn(Dist.CLIENT)
public final class ThaumcraftParticleRenderType implements ParticleRenderType {

    public static final ResourceLocation PARTICLES =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/particles.png");

    public static final ThaumcraftParticleRenderType ADDITIVE =
            new ThaumcraftParticleRenderType("THAUMCRAFT_PARTICLE_ADDITIVE", true);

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
    public BufferBuilder begin(Tesselator tesselator, TextureManager textureManager) {
        RenderSystem.depthMask(true);
        RenderSystem.enableBlend();
        if (additive) {
            RenderSystem.blendFunc(770, 1);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShader(GameRenderer::getParticleShader);
        RenderSystem.setShaderTexture(0, PARTICLES);
        return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    @Override
    public String toString() {
        return name;
    }
}
