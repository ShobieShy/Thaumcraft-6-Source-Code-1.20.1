package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.obj.ObjModel;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;

/**
 * Renders the original golem press OBJ model, including the animated press plate.
 */
@OnlyIn(Dist.CLIENT)
public class GolemBuilderRenderer implements BlockEntityRenderer<TileGolemBuilder> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/block/golembuilder.png");
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "models/block/golembuilder.obj");

    public GolemBuilderRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TileGolemBuilder tile, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (tile.getLevel() == null) {
            return;
        }

        Direction facing = Direction.NORTH;
        if (tile.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            facing = tile.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 0.0, 0.5);
        float rotation = switch (facing) {
            case EAST -> 270.0f;
            case WEST -> 90.0f;
            case SOUTH -> 180.0f;
            default -> 0.0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        ObjModel model = ObjModel.get(MODEL);
        var consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        // Original 1.12 loader flipped V, then this renderer flipped the texture matrix again.
        model.renderAllExcept("press", poseStack, consumer, packedLight, packedOverlay, false);

        poseStack.pushPose();
        float pressHeight = tile.pressAnimation;
        double offset = Math.sin(Math.toRadians(pressHeight)) * 0.625;
        poseStack.translate(0.0, -offset, 0.0);
        model.renderPart("press", poseStack, consumer, packedLight, packedOverlay, false);
        poseStack.popPose();

        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(TileGolemBuilder blockEntity) {
        return true;
    }
}
