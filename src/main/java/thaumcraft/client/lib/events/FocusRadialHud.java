package thaumcraft.client.lib.events;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.minecraft.client.gui.LayeredDraw;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;
import thaumcraft.Thaumcraft;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.items.casters.ItemFocusPouch;
import thaumcraft.common.lib.compat.CuriosCompat;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.misc.PacketFocusChangeToServer;

import java.util.HashMap;
import java.util.TreeMap;

/**
 * Caster focus radial HUD. Shows while {@link KeyHandler#radialActive} is true,
 * collects foci from inventory, focus pouches, and Curios slots, and sends
 * {@link PacketFocusChangeToServer} on selection.
 *
 * Registers itself on the MOD bus so Thaumcraft.java does not need to change.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FocusRadialHud {

    private static final ResourceLocation RADIAL_1 =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/radial.png");
    private static final ResourceLocation RADIAL_2 =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/radial2.png");

    private static final TreeMap<String, Integer> FOCI = new TreeMap<>();
    private static final HashMap<String, ItemStack> FOCI_ITEM = new HashMap<>();
    private static final HashMap<String, Boolean> FOCI_HOVER = new HashMap<>();
    private static final HashMap<String, Float> FOCI_SCALE = new HashMap<>();

    private static float radialHudScale = 0.0f;
    private static long lastTime = 0L;
    private static boolean lastState = false;
    private static boolean mouseReleased = false;

    private FocusRadialHud() {
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "focus_radial"), RADIAL_OVERLAY);
    }

    public static final LayeredDraw.Layer RADIAL_OVERLAY = (graphics, deltaTracker) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        render(graphics, mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), deltaTracker.getGameTimeDeltaPartialTick(false));
    };

    /**
     * Client tick hook: cancel the radial if a screen opens, and keep mouse state in sync.
     */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            resetMouse(mc);
            KeyHandler.radialActive = false;
            return;
        }
        if (KeyHandler.radialActive && mc.screen != null) {
            KeyHandler.radialActive = false;
            KeyHandler.radialLock = true;
            resetMouse(mc);
        }
    }

    public static boolean isVisible() {
        return KeyHandler.radialActive || radialHudScale > 0.0f;
    }

    private static void render(GuiGraphics graphics, Minecraft mc, int screenWidth, int screenHeight, float partialTick) {
        long time = System.currentTimeMillis();
        Player player = mc.player;

        if (KeyHandler.radialActive || radialHudScale > 0.0f) {
            if (KeyHandler.radialActive) {
                if (mc.screen != null) {
                    KeyHandler.radialActive = false;
                    KeyHandler.radialLock = true;
                    resetMouse(mc);
                    lastTime = time;
                    return;
                }
                if (radialHudScale == 0.0f) {
                    collectFoci(mc);
                    if (!FOCI.isEmpty() && mc.mouseHandler.isMouseGrabbed()) {
                        mc.mouseHandler.releaseMouse();
                        mouseReleased = true;
                    }
                }
            } else if (mc.screen == null && lastState) {
                resetMouse(mc);
                lastState = false;
            }

            renderFocusRadialHUD(graphics, mc, player, screenWidth, screenHeight, time, partialTick);

            if (time > lastTime) {
                for (String key : FOCI_HOVER.keySet()) {
                    boolean hover = Boolean.TRUE.equals(FOCI_HOVER.get(key));
                    float scale = FOCI_SCALE.getOrDefault(key, 1.0f);
                    if (hover) {
                        if (!KeyHandler.radialActive && !KeyHandler.radialLock) {
                            PacketHandler.sendToServer(new PacketFocusChangeToServer(key));
                            KeyHandler.radialLock = true;
                        }
                        if (scale < 1.3f) {
                            FOCI_SCALE.put(key, Math.min(1.3f, scale + radialChange(time, lastTime, 150L)));
                        }
                    } else if (scale > 1.0f) {
                        FOCI_SCALE.put(key, Math.max(1.0f, scale - radialChange(time, lastTime, 250L)));
                    }
                }
                if (!KeyHandler.radialActive) {
                    radialHudScale -= radialChange(time, lastTime, 150L);
                } else if (radialHudScale < 1.0f) {
                    radialHudScale += radialChange(time, lastTime, 150L);
                }
                if (radialHudScale > 1.0f) {
                    radialHudScale = 1.0f;
                }
                if (radialHudScale < 0.0f) {
                    radialHudScale = 0.0f;
                    KeyHandler.radialLock = false;
                }
                lastState = KeyHandler.radialActive;
            }
        }
        lastTime = time;
    }

    private static float radialChange(long time, long last, long total) {
        return (time - last) / (float) total;
    }

    private static void collectFoci(Minecraft mc) {
        FOCI.clear();
        FOCI_ITEM.clear();
        FOCI_HOVER.clear();
        FOCI_SCALE.clear();
        if (mc.player == null) {
            return;
        }

        int[] pouchCount = {0};

        CuriosCompat.forEachCuriosItem(mc.player, stack -> addPouchContents(stack, pouchCount));

        for (int slot = 0; slot < 36; slot++) {
            ItemStack item = mc.player.getInventory().items.get(slot);
            if (item.isEmpty()) {
                continue;
            }
            if (item.getItem() instanceof ItemFocus focus) {
                String key = focus.getSortingHelper(item);
                if (key != null) {
                    putFocus(key, slot, item);
                }
            }
            addPouchContents(item, pouchCount);
        }
    }

    private static void addPouchContents(ItemStack stack, int[] pouchCount) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFocusPouch pouch)) {
            return;
        }
        pouchCount[0]++;
        NonNullList<ItemStack> inv = pouch.getInventory(stack);
        for (int q = 0; q < inv.size(); q++) {
            ItemStack focusStack = inv.get(q);
            if (!focusStack.isEmpty() && focusStack.getItem() instanceof ItemFocus focus) {
                String key = focus.getSortingHelper(focusStack);
                if (key != null) {
                    putFocus(key, q + pouchCount[0] * 1000, focusStack);
                }
            }
        }
    }

    private static void putFocus(String key, int location, ItemStack stack) {
        FOCI.put(key, location);
        FOCI_ITEM.put(key, stack.copy());
        FOCI_SCALE.put(key, 1.0f);
        FOCI_HOVER.put(key, false);
    }

    private static void renderFocusRadialHUD(GuiGraphics graphics, Minecraft mc, Player player,
                                             double sw, double sh, long time, float partialTicks) {
        ItemStack casterStack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(casterStack.getItem() instanceof ICaster)) {
            casterStack = player.getItemInHand(InteractionHand.OFF_HAND);
        }
        if (!(casterStack.getItem() instanceof ICaster caster)) {
            return;
        }
        if (FOCI_ITEM.isEmpty()) {
            return;
        }

        double mouseX = mc.mouseHandler.xpos() * sw / mc.getWindow().getScreenWidth();
        double mouseY = mc.mouseHandler.ypos() * sh / mc.getWindow().getScreenHeight();
        boolean leftClick = GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(sw / 2.0, sh / 2.0, 0.0);

        ItemStack tooltipStack = null;
        float width = 16.0f + FOCI_ITEM.size() * 2.5f;
        float ringScale = radialHudScale;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(partialTicks + player.tickCount % 720 / 2.0f));
        blitCentered(graphics, RADIAL_1, width * 2.75f * ringScale, 0.5f);
        pose.popPose();

        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-(partialTicks + player.tickCount % 720 / 2.0f)));
        blitCentered(graphics, RADIAL_2, width * 2.55f * ringScale, 0.5f);
        pose.popPose();

        ItemStack equipped = caster.getFocusStack(casterStack);
        if (equipped != null && !equipped.isEmpty()) {
            graphics.renderItem(equipped, -8, -8);
            int mx = (int) (mouseX - sw / 2.0);
            int my = (int) (mouseY - sh / 2.0);
            if (mx >= -10 && mx <= 10 && my >= -10 && my <= 10) {
                tooltipStack = equipped;
            }
        }

        pose.scale(ringScale, ringScale, ringScale);
        float currentRot = -90.0f * ringScale;
        float pieSlice = 360.0f / FOCI_ITEM.size();
        String key = FOCI.firstKey();
        for (int a = 0; a < FOCI_ITEM.size(); ++a) {
            double xx = Mth.cos(currentRot / 180.0f * 3.1415927f) * width;
            double yy = Mth.sin(currentRot / 180.0f * 3.1415927f) * width;
            currentRot += pieSlice;

            pose.pushPose();
            pose.translate((int) xx, (int) yy, 100.0);
            float itemScale = FOCI_SCALE.getOrDefault(key, 1.0f);
            pose.scale(itemScale, itemScale, itemScale);
            ItemStack item = FOCI_ITEM.get(key);
            graphics.renderItem(item, -8, -8);
            pose.popPose();

            if (!KeyHandler.radialLock && KeyHandler.radialActive) {
                int mx = (int) (mouseX - sw / 2.0 - xx);
                int my = (int) (mouseY - sh / 2.0 - yy);
                if (mx >= -10 && mx <= 10 && my >= -10 && my <= 10) {
                    FOCI_HOVER.put(key, true);
                    tooltipStack = item;
                    if (leftClick) {
                        KeyHandler.radialActive = false;
                        KeyHandler.radialLock = true;
                        PacketHandler.sendToServer(new PacketFocusChangeToServer(key));
                        break;
                    }
                } else {
                    FOCI_HOVER.put(key, false);
                }
            }
            key = FOCI.higherKey(key);
            if (key == null) {
                break;
            }
        }

        pose.popPose();

        if (tooltipStack != null) {
            graphics.renderTooltip(mc.font, tooltipStack, (int) mouseX, (int) mouseY);
        }
        RenderSystem.disableBlend();
    }

    private static void blitCentered(GuiGraphics graphics, ResourceLocation texture, float size, float alpha) {
        int s = Math.max(1, Math.round(size));
        graphics.setColor(1.0f, 1.0f, 1.0f, alpha);
        graphics.blit(texture, -s / 2, -s / 2, 0, 0, s, s, s, s);
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void resetMouse(Minecraft mc) {
        if (mouseReleased && mc.screen == null && mc.player != null) {
            mc.mouseHandler.grabMouse();
        }
        mouseReleased = false;
    }
}
