package thaumcraft.client.gui.widgets;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.function.BooleanSupplier;

/**
 * Checkbox-style toggle used on the seal options category.
 */
@OnlyIn(Dist.CLIENT)
public class SealToggleButton extends Button {

    private final BooleanSupplier value;

    public SealToggleButton(int x, int y, int width, Component label, BooleanSupplier value, OnPress onPress) {
        super(x, y, width, 12, label, onPress, DEFAULT_NARRATION);
        this.value = value;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.blit(SealTextureButton.TEXTURE, getX() - 2, getY() - 2, 2, 18, 12, 12);
        if (value.getAsBoolean()) {
            graphics.blit(SealTextureButton.TEXTURE, getX() - 2, getY() - 2, 18, 18, 12, 12);
        }
        graphics.drawString(Minecraft.getInstance().font, getMessage(), getX() + 12, getY(), 0xFFFFFF, false);
    }
}
