package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.client.models.entity.FireBatModel;
import thaumcraft.common.entities.monster.EntityFireBat;

/**
 * Renders Fire Bats with the original long-bodied bat model and firebat texture.
 */
@OnlyIn(Dist.CLIENT)
public class FireBatRenderer extends MobRenderer<EntityFireBat, FireBatModel<EntityFireBat>> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/firebat.png");

    public FireBatRenderer(EntityRendererProvider.Context context) {
        super(context, new FireBatModel<>(context.bakeLayer(FireBatModel.LAYER_LOCATION)), 0.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityFireBat entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(EntityFireBat entity, PoseStack poseStack, float partialTicks) {
        poseStack.scale(0.35F, 0.35F, 0.35F);
    }

    @Override
    protected void setupRotations(EntityFireBat entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        if (entity.getIsBatHanging()) {
            poseStack.translate(0.0F, -0.1F, 0.0F);
        } else {
            poseStack.translate(0.0F, Mth.cos(bob * 0.3F) * 0.1F, 0.0F);
        }
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, 1.0F);
    }
}
