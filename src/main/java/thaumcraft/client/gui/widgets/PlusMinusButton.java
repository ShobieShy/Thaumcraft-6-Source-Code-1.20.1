package thaumcraft.client.gui.widgets;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;

/**
 * 10x10 plus/minus button using gui_base.png, matching the 1.12 seal and logistics GUIs.
 */
@OnlyIn(Dist.CLIENT)
public class PlusMinusButton extends Button {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_base.png");

    private final boolean minus;

    public PlusMinusButton(int x, int y, boolean minus, OnPress onPress) {
        super(x, y, 10, 10, Component.empty(), onPress, DEFAULT_NARRATION);
        this.minus = minus;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float brightness = isHoveredOrFocused() ? 1.0f : 0.9f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(brightness, brightness, brightness, brightness);
        graphics.blit(TEXTURE, getX(), getY(), minus ? 0 : 10, 0, 10, 10);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
