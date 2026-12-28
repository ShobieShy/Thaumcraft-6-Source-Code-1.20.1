package thaumcraft.client.lib.events;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.minecraft.client.gui.LayeredDraw;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.items.tools.ItemThaumometer;
import thaumcraft.common.world.aura.AuraChunk;

import java.awt.Color;
import java.text.DecimalFormat;

/**
 * HudHandler - Renders Thaumcraft HUD overlays.
 *
 * Displays:
 * - Thaumometer aura gauge (vis/flux levels)
 * - Caster gauntlet vis gauge and focus info
 *
 * The caster focus radial is registered separately by {@link FocusRadialHud}.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class HudHandler {

    private static final ResourceLocation HUD_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/hud.png");

    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("#######.#");

    public static AuraChunk currentAura = new AuraChunk(null, (short) 0, 0.0f, 0.0f);

    private static final float MAX_VIS = 525.0f;

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "hud"), THAUMCRAFT_HUD);
        Thaumcraft.LOGGER.info("Registered Thaumcraft HUD overlay");
    }

    public static final LayeredDraw.Layer THAUMCRAFT_HUD = (graphics, deltaTracker) -> {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        if (player == null || mc.options.hideGui) return;

        int yOffset = 0;

        for (int hand = 0; hand < 2; hand++) {
            ItemStack stack = hand == 0 ? player.getMainHandItem() : player.getOffhandItem();

            if (stack.isEmpty()) continue;

            if (stack.getItem() instanceof ICaster) {
                renderCasterHud(graphics, mc, player, stack, yOffset, partialTick);
                yOffset += 36;
            } else if (stack.getItem() instanceof ItemThaumometer) {
                renderThaumometerHud(graphics, mc, player, yOffset, partialTick);
                yOffset += 80;
            }
        }
    };

    private static void renderThaumometerHud(GuiGraphics graphics, Minecraft mc, Player player,
                                              int yOffset, float partialTicks) {

        int x = 2;
        int y = yOffset + 2;

        float base = currentAura != null ? currentAura.getBase() : 100;
        float vis = currentAura != null ? currentAura.getVis() : 50;
        float flux = currentAura != null ? currentAura.getFlux() : 10;

        float visNorm = Mth.clamp(vis / MAX_VIS, 0, 1);
        float fluxNorm = Mth.clamp(flux / MAX_VIS, 0, 1);
        float baseNorm = Mth.clamp(base / MAX_VIS, 0, 1);

        if (visNorm + fluxNorm > 1) {
            float scale = 1.0f / (visNorm + fluxNorm);
            visNorm *= scale;
            fluxNorm *= scale;
            baseNorm *= scale;
        }

        int gaugeHeight = 64;
        int gaugeWidth = 8;

        graphics.blit(HUD_TEXTURE, x, y, 72, 48, 16, 80);

        if (visNorm > 0) {
            int visHeight = (int) (gaugeHeight * visNorm);
            int visY = y + 10 + (gaugeHeight - visHeight);
            graphics.setColor(0.7f, 0.4f, 0.9f, 1.0f);
            graphics.blit(HUD_TEXTURE, x + 5, visY, 88, 56, gaugeWidth, visHeight, 256, 256);
            graphics.setColor(1.0f, 1.0f, 1.0f, 0.5f);
            float shimmer = (player.tickCount + partialTicks) % 64;
            graphics.blit(HUD_TEXTURE, x + 5, visY, 96, 56 + shimmer, gaugeWidth, visHeight, 256, 256);
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        }

        if (fluxNorm > 0) {
            int fluxHeight = (int) (gaugeHeight * fluxNorm);
            int fluxY = y + 10 + (int) (gaugeHeight * (1 - visNorm - fluxNorm));
            graphics.setColor(0.25f, 0.1f, 0.3f, 1.0f);
            graphics.blit(HUD_TEXTURE, x + 5, fluxY, 88, 56, gaugeWidth, fluxHeight, 256, 256);
            graphics.setColor(0.7f, 0.4f, 1.0f, 0.5f);
            float shimmer = (player.tickCount / 3.0f + partialTicks) % 64;
            graphics.blit(HUD_TEXTURE, x + 5, fluxY, 104, 120 - shimmer, gaugeWidth, fluxHeight, 256, 256);
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        }

        int baseY = y + 8 + (int) ((1 - baseNorm) * gaugeHeight);
        graphics.blit(HUD_TEXTURE, x + 2, baseY, 117, 61, 14, 5);

        if (player.isShiftKeyDown()) {
            Font font = mc.font;
            graphics.pose().pushPose();
            graphics.pose().scale(0.5f, 0.5f, 1.0f);

            int textX = (x + 18) * 2;
            int visTextY = (y + 20) * 2;
            int fluxTextY = (y + 40) * 2;

            graphics.drawString(font, DECIMAL_FORMAT.format(vis), textX, visTextY, 0xEE99FF, false);
            graphics.drawString(font, DECIMAL_FORMAT.format(flux), textX, fluxTextY, 0xAA33BB, false);

            graphics.pose().popPose();
        }
    }

    private static void renderCasterHud(GuiGraphics graphics, Minecraft mc, Player player,
                                         ItemStack casterStack, int yOffset, float partialTicks) {

        ICaster caster = (ICaster) casterStack.getItem();

        int x = 2;
        int y = yOffset + 2;

        float maxVis = currentAura != null ? Math.max(1.0f, currentAura.getBase()) : 100;
        float currentVis = currentAura != null ? currentAura.getVis() : 50;

        graphics.pose().pushPose();
        graphics.pose().scale(0.5f, 0.5f, 1.0f);
        graphics.blit(HUD_TEXTURE, x * 2, y * 2, 0, 0, 64, 64);
        graphics.pose().popPose();

        float visRatio = Mth.clamp(currentVis / maxVis, 0, 1);
        int loc = (int) (30.0f * visRatio);

        int barX = x + 34;
        int barY = y + 2;

        graphics.pose().pushPose();
        graphics.pose().scale(0.5f, 0.5f, 1.0f);
        Color visColor = new Color(Aspect.ENERGY.getColor());
        graphics.setColor(visColor.getRed() / 255.0f, visColor.getGreen() / 255.0f, visColor.getBlue() / 255.0f, 0.8f);
        graphics.blit(HUD_TEXTURE, (barX) * 2 - 4, barY * 2 + (35 - loc), 104, 0, 8, loc, 256, 256);
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.blit(HUD_TEXTURE, barX * 2, barY * 2, 72, 0, 16, 42);
        graphics.pose().popPose();

        ItemStack focusStack = caster.getFocusStack(casterStack);
        if (focusStack != null && !focusStack.isEmpty() && focusStack.getItem() instanceof ItemFocus focus) {
            graphics.renderItem(focusStack, x + 4, y + 4);

            if (player.isShiftKeyDown()) {
                float visCost = focus.getVisCost(focusStack);
                if (visCost > 0) {
                    float mod = caster.getConsumptionModifier(casterStack, player, false);
                    String costStr = DECIMAL_FORMAT.format(visCost * mod);

                    graphics.pose().pushPose();
                    graphics.pose().scale(0.5f, 0.5f, 1.0f);
                    int textX = (x + 24) * 2;
                    int textY = (y + 24) * 2;
                    graphics.drawString(mc.font, costStr, textX, textY, 0xFFFFFF, false);
                    graphics.pose().popPose();
                }
            }
        }

        if (player.isShiftKeyDown()) {
            graphics.pose().pushPose();
            graphics.pose().scale(0.5f, 0.5f, 1.0f);
            String visStr = DECIMAL_FORMAT.format(currentVis);
            graphics.drawString(mc.font, visStr, (barX - 8) * 2, (barY + 22) * 2, 0xFFFFFF, false);
            graphics.pose().popPose();
        }
    }

    public static void updateAura(AuraChunk aura) {
        currentAura = aura;
    }

    public static void updateAura(float base, float vis, float flux) {
        if (currentAura == null) {
            currentAura = new AuraChunk(null, (short) 0, vis, flux);
        }
        currentAura.setBase((short) base);
        currentAura.setVis(vis);
        currentAura.setFlux(flux);
    }
}
