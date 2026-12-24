package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.common.blocks.crafting.BlockThaumatorium;
import thaumcraft.common.tiles.crafting.TileThaumatorium;

/**
 * Renders the floating queued recipe output on the Thaumatorium display shelf.
 * Cycles through queued recipes once per second, matching the original TESR.
 */
@OnlyIn(Dist.CLIENT)
public class ThaumatoriumRenderer implements BlockEntityRenderer<TileThaumatorium> {

    private final ItemRenderer itemRenderer;

    public ThaumatoriumRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(TileThaumatorium tile, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {

        if (tile.getLevel() == null || tile.recipeHash == null || tile.recipeHash.isEmpty()) {
            return;
        }

        Direction facing = Direction.NORTH;
        if (tile.getBlockState().hasProperty(BlockThaumatorium.FACING)) {
            facing = tile.getBlockState().getValue(BlockThaumatorium.FACING);
        }

        int stack = 0;
        if (Minecraft.getInstance().getCameraEntity() != null) {
            stack = Minecraft.getInstance().getCameraEntity().tickCount / 20 % tile.recipeHash.size();
        }
        ItemStack displayItem = tile.getQueuedOutput(stack);
        if (displayItem == null || displayItem.isEmpty()) {
            return;
        }
        displayItem = displayItem.copy();
        displayItem.setCount(1);

        poseStack.pushPose();
        poseStack.translate(0.5, 1.125, 0.5);
        poseStack.translate(facing.getStepX() / 1.99f, 0, facing.getStepZ() / 1.99f);

        float rotation = switch (facing) {
            case EAST -> 90.0f;
            case WEST -> 270.0f;
            case NORTH -> 180.0f;
            default -> 0.0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.scale(0.75f, 0.75f, 0.75f);

        itemRenderer.renderStatic(displayItem, ItemDisplayContext.FIXED, packedLight,
                packedOverlay, poseStack, buffer, tile.getLevel(), 0);

        poseStack.popPose();
    }
}
