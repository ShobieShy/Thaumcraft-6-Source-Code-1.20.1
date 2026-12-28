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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.devices.TileStabilizer;

/**
 * Draws the original stabilizer node overlay, brighter while the stabilizer holds charge.
 */
@OnlyIn(Dist.CLIENT)
public class StabilizerRenderer implements BlockEntityRenderer<TileStabilizer> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/node_stabilizer.png");
    private static final ResourceLocation TEXTURE_OVER =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/node_stabilizer_over.png");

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
        consumer.addVertex(matrix, -0.5f, -0.5f, 0).setColor(1f, 1f, 1f, alpha).setUv(0, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);
        consumer.addVertex(matrix, 0.5f, -0.5f, 0).setColor(1f, 1f, 1f, alpha).setUv(1, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);
        consumer.addVertex(matrix, 0.5f, 0.5f, 0).setColor(1f, 1f, 1f, alpha).setUv(1, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);
        consumer.addVertex(matrix, -0.5f, 0.5f, 0).setColor(1f, 1f, 1f, alpha).setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);
    }
}
