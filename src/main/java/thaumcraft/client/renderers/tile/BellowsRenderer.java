package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.client.models.block.BellowsModel;
import thaumcraft.common.tiles.devices.TileBellows;

/**
 * Block entity renderer for the Bellows.
 * Renders an animated bellows model that inflates and deflates.
 */
@OnlyIn(Dist.CLIENT)
public class BellowsRenderer implements BlockEntityRenderer<TileBellows> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Thaumcraft.MODID, "textures/block/bellows.png");

    private final BellowsModel model;

    public BellowsRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new BellowsModel(context.bakeLayer(BellowsModel.LAYER_LOCATION));
    }

    @Override
    public void render(TileBellows tile, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {

        poseStack.pushPose();

        // Model parts are authored in 1/16 units and already scaled by ModelPart.
        // The original 1.12 renderer sat the model on the block floor after a Y flip.
        poseStack.translate(0.5, 1.5, 0.5);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0f));

        Direction facing = TileBellows.getFacing(tile.getBlockState());
        applyRotation(poseStack, facing);

        model.setInflation(tile.inflation);

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        model.renderToBuffer(poseStack, vertexConsumer, packedLight, packedOverlay, 1.0f, 1.0f, 1.0f, 1.0f);

        poseStack.popPose();
    }

    /**
     * Apply rotation based on the bellows facing direction.
     */
    private void applyRotation(PoseStack poseStack, Direction facing) {
        switch (facing) {
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(90));
            case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(-90));
            case NORTH -> {
                // Default orientation after the Y flip faces south; turn it north.
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
            }
            case SOUTH -> {
                // Facing already matches the flipped model.
            }
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90));
        }
    }
}
