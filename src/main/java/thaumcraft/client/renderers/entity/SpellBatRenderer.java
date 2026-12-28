package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.client.models.entity.FireBatModel;
import thaumcraft.common.entities.monster.EntitySpellBat;

/**
 * Renders Spell Bats with the original bat model, tinted by the focus color.
 */
@OnlyIn(Dist.CLIENT)
public class SpellBatRenderer extends MobRenderer<EntitySpellBat, FireBatModel<EntitySpellBat>> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/spellbat.png");

    public SpellBatRenderer(EntityRendererProvider.Context context) {
        super(context, new FireBatModel<>(context.bakeLayer(FireBatModel.LAYER_LOCATION)), 0.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntitySpellBat entity) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(EntitySpellBat entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(entity));
    }

    @Override
    protected void scale(EntitySpellBat entity, PoseStack poseStack, float partialTicks) {
        poseStack.scale(0.35F, 0.35F, 0.35F);
    }

    @Override
    protected void setupRotations(EntitySpellBat entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        poseStack.translate(0.0F, -0.1F, 0.0F);
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, 1.0F);
    }
}
