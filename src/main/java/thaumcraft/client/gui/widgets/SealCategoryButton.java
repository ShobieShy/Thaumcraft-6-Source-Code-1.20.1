package thaumcraft.client.gui.widgets;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Category tab around the seal GUI circle. Icons live at v=120 on gui_base.png.
 */
@OnlyIn(Dist.CLIENT)
public class SealCategoryButton extends Button {

    private final int category;
    private final boolean selected;

    public SealCategoryButton(int x, int y, int category, boolean selected, OnPress onPress) {
        super(x, y, 16, 16, Component.translatable("button.category." + category), onPress, DEFAULT_NARRATION);
        this.category = category;
        this.selected = selected;
    }

    public int getCategory() {
        return category;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float brightness;
        float alpha;
        if (selected) {
            brightness = 1.0f;
            alpha = 1.0f;
        } else if (isHoveredOrFocused()) {
            brightness = 0.9f;
            alpha = 0.9f;
        } else {
            brightness = 0.7f;
            alpha = 0.7f;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(brightness, brightness, brightness, alpha);
        graphics.blit(SealTextureButton.TEXTURE, getX(), getY(), category * 16, 120, 16, 16);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (isHoveredOrFocused()) {
            graphics.drawString(Minecraft.getInstance().font, getMessage(),
                    getX() - 2 - Minecraft.getInstance().font.width(getMessage()), getY() + 4, 0xFFFFFF, true);
        }
    }
}
