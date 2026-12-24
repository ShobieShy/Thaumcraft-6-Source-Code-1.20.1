package thaumcraft.client.lib.events;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.Thaumcraft;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.items.casters.ItemFocusPouch;
import thaumcraft.common.lib.compat.CuriosCompat;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.misc.PacketFocusChangeToServer;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Caster focus radial HUD restored from the 1.12 WandRenderingHandler.
 * Hold F to open, hover a focus, release or click to swap.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = Thaumcraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FocusRadialHud {

    private static final ResourceLocation RADIAL = new ResourceLocation(Thaumcraft.MODID, "textures/misc/radial.png");
    private static final ResourceLocation RADIAL2 = new ResourceLocation(Thaumcraft.MODID, "textures/misc/radial2.png");

    private static final TreeMap<String, Integer> FOCI = new TreeMap<>();
    private static final Map<String, ItemStack> FOCI_ITEM = new HashMap<>();
    private static final Map<String, Boolean> FOCI_HOVER = new HashMap<>();
    private static final Map<String, Float> FOCI_SCALE = new HashMap<>();

    private static float radialHudScale;
    private static long lastTime;
    private static boolean mouseReleased;

    private FocusRadialHud() {
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("thaumcraft_focus_radial", RADIAL_OVERLAY);
    }

    public static final IGuiOverlay RADIAL_OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        render(graphics, mc, screenWidth, screenHeight, partialTick);
    };

    private static void render(GuiGraphics graphics, Minecraft mc, int screenWidth, int screenHeight, float partialTick) {
        long time = System.currentTimeMillis();
        if (KeyHandler.radialActive || radialHudScale > 0.0f) {
            if (KeyHandler.radialActive) {
                if (mc.screen != null) {
                    KeyHandler.radialActive = false;
                    KeyHandler.radialLock = true;
                    return;
                }
                if (radialHudScale == 0.0f) {
                    collectFoci(mc.player);
                    if (!FOCI.isEmpty() && mc.mouseHandler.isMouseGrabbed()) {
                        mc.mouseHandler.releaseMouse();
                        mouseReleased = true;
                    }
                }
            } else if (mc.screen == null && mouseReleased) {
                mc.mouseHandler.grabMouse();
                mouseReleased = false;
            }

            drawRadial(graphics, mc, screenWidth, screenHeight, partialTick);
            if (time > lastTime) {
                for (String key : FOCI_HOVER.keySet()) {
                    if (Boolean.TRUE.equals(FOCI_HOVER.get(key))) {
                        if (!KeyHandler.radialActive && !KeyHandler.radialLock) {
                            PacketHandler.sendToServer(new PacketFocusChangeToServer(key));
                            KeyHandler.radialLock = true;
                        }
                        FOCI_SCALE.put(key, Math.min(1.3f, FOCI_SCALE.getOrDefault(key, 1.0f) + change(time, lastTime, 150L)));
                    } else {
                        FOCI_SCALE.put(key, Math.max(1.0f, FOCI_SCALE.getOrDefault(key, 1.0f) - change(time, lastTime, 250L)));
                    }
                }
                if (!KeyHandler.radialActive) {
                    radialHudScale -= change(time, lastTime, 150L);
                } else if (radialHudScale < 1.0f) {
                    radialHudScale += change(time, lastTime, 150L);
                }
                radialHudScale = Mth.clamp(radialHudScale, 0.0f, 1.0f);
                if (radialHudScale == 0.0f) {
                    KeyHandler.radialLock = false;
                }
            }
        }
        lastTime = time;
    }

    private static float change(long time, long last, long duration) {
        return (time - last) / (float) duration;
    }

    private static void collectFoci(Player player) {
        FOCI.clear();
        FOCI_ITEM.clear();
        FOCI_HOVER.clear();
        FOCI_SCALE.clear();
        int pouchCount = 0;

        for (int slot = 0; slot < 36; slot++) {
            pouchCount = addStack(player.getInventory().items.get(slot), slot, pouchCount);
        }
        CuriosCompat.forEachCuriosItem(player, stack -> addCurioPouch(stack));
    }

    private static int addStack(ItemStack stack, int slot, int pouchCount) {
        if (stack.isEmpty()) {
            return pouchCount;
        }
        if (stack.getItem() instanceof ItemFocus focus) {
            String key = focus.getSortingHelper(stack);
            if (key != null) {
                putFocus(key, slot, stack);
            }
        }
        if (stack.getItem() instanceof ItemFocusPouch pouch) {
            pouchCount++;
            var inventory = pouch.getInventory(stack);
            for (int q = 0; q < inventory.size(); q++) {
                ItemStack focusStack = inventory.get(q);
                if (!focusStack.isEmpty() && focusStack.getItem() instanceof ItemFocus focus) {
                    String key = focus.getSortingHelper(focusStack);
                    if (key != null) {
                        putFocus(key, q + pouchCount * 1000, focusStack);
                    }
                }
            }
        }
        return pouchCount;
    }

    private static void addCurioPouch(ItemStack stack) {
        if (stack.getItem() instanceof ItemFocusPouch) {
            addStack(stack, -1, FOCI.size() + 10);
        }
    }

    private static void putFocus(String key, int location, ItemStack stack) {
        FOCI.put(key, location);
        FOCI_ITEM.put(key, stack.copy());
        FOCI_SCALE.put(key, 1.0f);
        FOCI_HOVER.put(key, false);
    }

    private static void drawRadial(GuiGraphics graphics, Minecraft mc, int screenWidth, int screenHeight, float partialTick) {
        Player player = mc.player;
        ItemStack casterStack = player.getMainHandItem();
        if (!(casterStack.getItem() instanceof ICaster caster)) {
            casterStack = player.getOffhandItem();
            if (!(casterStack.getItem() instanceof ICaster offhandCaster)) {
                return;
            }
            caster = offhandCaster;
        }
        if (FOCI_ITEM.isEmpty()) {
            return;
        }

        double mouseX = mc.mouseHandler.xpos() * screenWidth / mc.getWindow().getScreenWidth();
        double mouseY = mc.mouseHandler.ypos() * screenHeight / mc.getWindow().getScreenHeight();
        int centerX = screenWidth / 2;
        int centerY = screenHeight / 2;
        float width = 16.0f + FOCI_ITEM.size() * 2.5f;
        float rotation = partialTick + player.tickCount % 720 / 2.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0);
        graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(rotation));
        blitCentered(graphics, RADIAL, width * 2.75f * radialHudScale, 0.5f);
        graphics.pose().popPose();

        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0);
        graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-rotation));
        blitCentered(graphics, RADIAL2, width * 2.55f * radialHudScale, 0.5f);
        graphics.pose().popPose();

        ItemStack tooltip = ItemStack.EMPTY;
        ItemStack equipped = caster.getFocusStack(casterStack);
        if (equipped != null && !equipped.isEmpty()) {
            graphics.renderItem(equipped, centerX - 8, centerY - 8);
            if (Math.abs(mouseX - centerX) <= 10 && Math.abs(mouseY - centerY) <= 10) {
                tooltip = equipped;
            }
        }

        float currentRot = -90.0f * radialHudScale;
        float pieSlice = 360.0f / FOCI_ITEM.size();
        String key = FOCI.firstKey();
        for (int i = 0; i < FOCI_ITEM.size(); i++) {
            double xx = Mth.cos(currentRot / 180.0f * (float) Math.PI) * width;
            double yy = Mth.sin(currentRot / 180.0f * (float) Math.PI) * width;
            currentRot += pieSlice;
            float scale = FOCI_SCALE.getOrDefault(key, 1.0f) * radialHudScale;
            ItemStack item = FOCI_ITEM.get(key);
            graphics.pose().pushPose();
            graphics.pose().translate(centerX + xx, centerY + yy, 0);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.renderItem(item, -8, -8);
            graphics.pose().popPose();

            if (!KeyHandler.radialLock && KeyHandler.radialActive) {
                double mx = mouseX - centerX - xx;
                double my = mouseY - centerY - yy;
                boolean hover = mx >= -10 && mx <= 10 && my >= -10 && my <= 10;
                FOCI_HOVER.put(key, hover);
                if (hover) {
                    tooltip = item;
                    if (org.lwjgl.glfw.GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
                        KeyHandler.radialActive = false;
                        KeyHandler.radialLock = true;
                        PacketHandler.sendToServer(new PacketFocusChangeToServer(key));
                        break;
                    }
                }
            }
            key = FOCI.higherKey(key);
            if (key == null) {
                break;
            }
        }

        if (!tooltip.isEmpty()) {
            graphics.renderTooltip(mc.font, tooltip, (int) mouseX, (int) mouseY);
        }
        RenderSystem.disableBlend();
    }

    private static void blitCentered(GuiGraphics graphics, ResourceLocation texture, float size, float alpha) {
        RenderSystem.setShaderColor(0.5f, 0.5f, 0.5f, alpha);
        int s = Math.max(1, Math.round(size));
        graphics.blit(texture, -s / 2, -s / 2, 0, 0, s, s, s, s);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
