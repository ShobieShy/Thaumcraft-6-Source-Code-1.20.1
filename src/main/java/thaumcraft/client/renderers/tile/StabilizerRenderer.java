package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.devices.TileStabilizer;

/**
 * Draws the original stabilizer node overlay, brighter while the stabilizer holds charge.
 */
@OnlyIn(Dist.CLIENT)
public class StabilizerRenderer implements BlockEntityRenderer<TileStabilizer> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Thaumcraft.MODID, "textures/models/node_stabilizer.png");
    private static final ResourceLocation TEXTURE_OVER =
            new ResourceLocation(Thaumcraft.MODID, "textures/models/node_stabilizer_over.png");

    public StabilizerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TileStabilizer tile, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5, 1.05, 0.5);
        float time = (tile.getLevel() != null ? tile.getLevel().getGameTime() : 0) + partialTick;
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
        float scale = 0.6f + Math.min(tile.getEnergy(), 15) * 0.02f;
        poseStack.scale(scale, scale, scale);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        drawQuad(poseStack, consumer, packedLight, 1.0f);
        VertexConsumer overlay = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE_OVER));
        drawQuad(poseStack, overlay, packedLight, 0.35f + Math.min(tile.getEnergy(), 15) / 30.0f);
        poseStack.popPose();
    }

    private static void drawQuad(PoseStack poseStack, VertexConsumer consumer, int packedLight, float alpha) {
        Matrix4f matrix = poseStack.last().pose();
        consumer.vertex(matrix, -0.5f, -0.5f, 0).color(1f, 1f, 1f, alpha).uv(0, 1)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(0, 1, 0).endVertex();
        consumer.vertex(matrix, 0.5f, -0.5f, 0).color(1f, 1f, 1f, alpha).uv(1, 1)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(0, 1, 0).endVertex();
        consumer.vertex(matrix, 0.5f, 0.5f, 0).color(1f, 1f, 1f, alpha).uv(1, 0)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(0, 1, 0).endVertex();
        consumer.vertex(matrix, -0.5f, 0.5f, 0).color(1f, 1f, 1f, alpha).uv(0, 0)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(0, 1, 0).endVertex();
    }
}
