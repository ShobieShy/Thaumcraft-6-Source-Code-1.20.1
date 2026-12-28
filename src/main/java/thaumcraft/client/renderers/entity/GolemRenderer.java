package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.api.golems.parts.PartModel;
import thaumcraft.client.lib.obj.ObjModel;
import thaumcraft.client.models.entity.GolemModel;
import thaumcraft.common.golems.EntityThaumcraftGolem;

/**
 * Renders Thaumcraft golems with the original OBJ part models and material textures.
 */
@OnlyIn(Dist.CLIENT)
public class GolemRenderer extends MobRenderer<EntityThaumcraftGolem, GolemModel> {

    private static final ResourceLocation DEFAULT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/golems/mat_wood.png");
    private static final ResourceLocation BASE_MODEL =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "models/obj/golem_base.obj");

    public GolemRenderer(EntityRendererProvider.Context context) {
        super(context, new GolemModel(context.bakeLayer(GolemModel.LAYER_LOCATION)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityThaumcraftGolem entity) {
        if (entity.getProperties() != null && entity.getProperties().getMaterial() != null
                && entity.getProperties().getMaterial().texture != null) {
            return entity.getProperties().getMaterial().texture;
        }
        return DEFAULT_TEXTURE;
    }

    @Override
    public void render(EntityThaumcraftGolem entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.5F, 0.0F);

        ResourceLocation material = getTextureLocation(entity);
        ObjModel base = ObjModel.get(BASE_MODEL);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(material));

        float limbSwing = entity.walkAnimation.position(partialTicks);
        float limbAmount = entity.walkAnimation.speed(partialTicks);
        float headYaw = Mth.rotLerp(partialTicks, entity.yHeadRotO, entity.yHeadRot) - entityYaw;
        float headPitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());

        boolean wheeledOrFlyer = entity.getProperties() != null
                && (entity.getProperties().hasTrait(EnumGolemTrait.WHEELED)
                || entity.getProperties().hasTrait(EnumGolemTrait.FLYER));

        // Body
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.5F, 0.0F);
        base.renderPart("chest", poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        base.renderPart("waist", poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        renderAddon(entity, poseStack, buffer, packedLight, material);
        poseStack.popPose();

        // Head
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.75F, -0.03125F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-headYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-headPitch));
        renderHead(entity, poseStack, buffer, packedLight, material);
        poseStack.popPose();

        float armSwing = Mth.cos(limbSwing * 0.6662F) * 40.0F * limbAmount;
        if (wheeledOrFlyer) {
            armSwing = 0.0F;
        }

        // Right arm
        poseStack.pushPose();
        poseStack.translate(0.20625F, 0.6875F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(armSwing));
        consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(material));
        base.renderPart("arm", poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        renderArms(entity, poseStack, buffer, packedLight, material);
        poseStack.popPose();

        // Left arm
        poseStack.pushPose();
        poseStack.translate(-0.20625F, 0.6875F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-armSwing));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(material));
        base.renderPart("arm", poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        renderArms(entity, poseStack, buffer, packedLight, material);
        poseStack.popPose();

        float legSwing = Mth.cos(limbSwing * 0.6662F) * 50.0F * limbAmount;
        poseStack.pushPose();
        poseStack.translate(0.09375F, 0.375F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(legSwing));
        renderLegs(entity, poseStack, buffer, packedLight, material);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(-0.09375F, 0.375F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-legSwing));
        renderLegs(entity, poseStack, buffer, packedLight, material);
        poseStack.popPose();

        poseStack.popPose();

        if (this.shouldShowName(entity)) {
            this.renderNameTag(entity, entity.getDisplayName(), poseStack, buffer, packedLight, 0.0F);
        }
    }

    private void renderHead(EntityThaumcraftGolem entity, PoseStack poseStack, MultiBufferSource buffer,
                            int packedLight, ResourceLocation material) {
        GolemHead head = entity.getProperties() != null ? entity.getProperties().getHead() : null;
        if (head != null && head.model != null) {
            renderPartModel(head.model, poseStack, buffer, packedLight, material);
        } else {
            ObjModel.get(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "models/obj/golem_head_basic.obj"))
                    .renderAll(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(material)),
                            packedLight, OverlayTexture.NO_OVERLAY);
        }
    }

    private void renderArms(EntityThaumcraftGolem entity, PoseStack poseStack, MultiBufferSource buffer,
                            int packedLight, ResourceLocation material) {
        GolemArm arms = entity.getProperties() != null ? entity.getProperties().getArms() : null;
        if (arms != null && arms.model != null) {
            renderPartModel(arms.model, poseStack, buffer, packedLight, material);
        }
    }

    private void renderLegs(EntityThaumcraftGolem entity, PoseStack poseStack, MultiBufferSource buffer,
                            int packedLight, ResourceLocation material) {
        GolemLeg legs = entity.getProperties() != null ? entity.getProperties().getLegs() : null;
        if (legs != null && legs.model != null) {
            renderPartModel(legs.model, poseStack, buffer, packedLight, material);
        } else {
            ObjModel.get(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "models/obj/golem_legs_walker.obj"))
                    .renderAll(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(material)),
                            packedLight, OverlayTexture.NO_OVERLAY);
        }
    }

    private void renderAddon(EntityThaumcraftGolem entity, PoseStack poseStack, MultiBufferSource buffer,
                             int packedLight, ResourceLocation material) {
        GolemAddon addon = entity.getProperties() != null ? entity.getProperties().getAddon() : null;
        if (addon != null && addon.model != null) {
            renderPartModel(addon.model, poseStack, buffer, packedLight, material);
        }
    }

    private void renderPartModel(PartModel part, PoseStack poseStack, MultiBufferSource buffer,
                                 int packedLight, ResourceLocation material) {
        ObjModel model = ObjModel.get(part.getObjModel());
        ResourceLocation partTexture = part.getTexture() != null ? part.getTexture() : material;
        for (String name : model.getPartNames()) {
            ResourceLocation texture = part.useMaterialTextureForObjectPart(name) ? material : partTexture;
            model.renderPart(name, poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture)),
                    packedLight, OverlayTexture.NO_OVERLAY);
        }
    }
}
