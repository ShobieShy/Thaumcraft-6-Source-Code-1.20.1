package thaumcraft.client.fx.other;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.particles.ThaumcraftParticle;
import thaumcraft.common.entities.monster.cult.EntityCultist;

/**
 * Shield rune / hemisphere flash shown when runic shielding absorbs a hit.
 * Original 1.12 used hemis.obj with ripple/hemis frame textures.
 */
@OnlyIn(Dist.CLIENT)
public class FXShieldRunes extends ThaumcraftParticle {

    private static final ResourceLocation[] RIPPLE = new ResourceLocation[15];
    private static final ResourceLocation[] HEMIS = new ResourceLocation[15];

    static {
        for (int a = 0; a < 15; ++a) {
            RIPPLE[a] = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/ripple" + (a + 1) + ".png");
            HEMIS[a] = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/hemis" + (a + 1) + ".png");
        }
    }

    private final Entity target;
    private final float yaw;
    private final float pitch;

    public FXShieldRunes(ClientLevel level, double x, double y, double z, Entity target, int age, float yaw, float pitch) {
        super(level, x, y, z);
        this.target = target;
        this.yaw = yaw;
        this.pitch = pitch;
        this.rCol = 1.0f;
        this.gCol = 1.0f;
        this.bCol = 1.0f;
        this.gravity = 0.0f;
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.lifetime = age + this.random.nextInt(Math.max(1, age / 2));
        this.setSize(0.01f, 0.01f);
        this.quadSize = 1.0f;
        this.noClip = true;
        this.hasPhysics = false;
        if (target != null) {
            this.x = target.getX();
            this.xo = this.x;
            this.y = (target.getBoundingBox().minY + target.getBoundingBox().maxY) / 2.0;
            this.yo = this.y;
            this.z = target.getZ();
            this.zo = this.z;
        }
    }

    /**
     * Compatibility constructor used by older dispatcher stubs.
     */
    public FXShieldRunes(ClientLevel level, Entity target, float r, float g, float b, int lifetime) {
        this(level, target.getX(), target.getY(), target.getZ(), target, lifetime, 0.0f, 90.0f);
        this.rCol = r;
        this.gCol = g;
        this.bCol = b;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        if (target != null) {
            this.x = target.getX();
            this.y = (target.getBoundingBox().minY + target.getBoundingBox().maxY) / 2.0;
            this.z = target.getZ();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Tesselator.getInstance().buildOrThrow();

        float fade = (this.age + partialTicks) / this.lifetime;
        int frame = Math.min(15, (int) (14.0f * fade) + 1);
        boolean hostile = target instanceof Monster && !(target instanceof EntityCultist);
        ResourceLocation texture = hostile ? RIPPLE[frame - 1] : HEMIS[frame - 1];
        float brightness = hostile ? 0.5f : 1.0f;
        float alpha = Math.min(1.0f, (1.0f - fade) * 3.0f);
        if (target == null) {
            brightness = 1.0f;
            this.rCol = 0.65f;
            this.gCol = 0.1f;
            this.bCol = 0.5f;
        }

        Vec3 cameraPos = camera.getPosition();
        float px = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cameraPos.x());
        float py = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cameraPos.y());
        float pz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cameraPos.z());

        float height = target == null ? 2.0f : target.getBbHeight();
        float size = 0.2f * height;

        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(770, 1);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        PoseStack pose = new PoseStack();
        pose.translate(px, py, pz);
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.scale(size, size, size);

        BufferBuilder builder = Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // Billboarded hemisphere disc; original used hemis.obj, this keeps the same textures and fade.
        float cr = target == null ? this.rCol : brightness;
        float cg = target == null ? this.gCol : brightness;
        float cb = target == null ? this.bCol : brightness;
        var mat = pose.last().pose();
        builder.addVertex(mat, -1.0f, -1.0f, 0.0f).setUv(0.0f, 1.0f).setColor(cr, cg, cb, alpha);
        builder.addVertex(mat, -1.0f, 1.0f, 0.0f).setUv(0.0f, 0.0f).setColor(cr, cg, cb, alpha);
        builder.addVertex(mat, 1.0f, 1.0f, 0.0f).setUv(1.0f, 0.0f).setColor(cr, cg, cb, alpha);
        builder.addVertex(mat, 1.0f, -1.0f, 0.0f).setUv(1.0f, 1.0f).setColor(cr, cg, cb, alpha);

        Tesselator.getInstance().buildOrThrow();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, TextureManager.INTENTIONAL_MISSING_TEXTURE);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000DC;
    }
}
