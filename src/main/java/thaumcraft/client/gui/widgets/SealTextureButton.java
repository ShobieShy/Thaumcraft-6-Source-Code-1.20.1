package thaumcraft.client.gui.widgets;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * 16x16 seal GUI icon button drawn from gui_base.png.
 */
@OnlyIn(Dist.CLIENT)
public class SealTextureButton extends Button {

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_base.png");

    private final int uOff;
    private final int vOff;
    private final int uOn;
    private final int vOn;
    private final BooleanSupplier state;
    private final Supplier<Component> tooltip;

    public SealTextureButton(int x, int y, int uOff, int vOff, int uOn, int vOn,
                             BooleanSupplier state, Supplier<Component> tooltip, OnPress onPress) {
        super(x, y, 16, 16, Component.empty(), onPress, DEFAULT_NARRATION);
        this.uOff = uOff;
        this.vOff = vOff;
        this.uOn = uOn;
        this.vOn = vOn;
        this.state = state;
        this.tooltip = tooltip;
    }

    public Component getSealTooltip() {
        return tooltip != null ? tooltip.get() : Component.empty();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean on = state != null && state.getAsBoolean();
        float brightness = isHoveredOrFocused() ? 1.0f : 0.9f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(brightness, brightness, brightness, 1.0f);
        graphics.blit(TEXTURE, getX(), getY(), on ? uOn : uOff, on ? vOn : vOff, 16, 16);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
