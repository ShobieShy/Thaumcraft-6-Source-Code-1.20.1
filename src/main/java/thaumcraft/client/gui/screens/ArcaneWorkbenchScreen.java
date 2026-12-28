package thaumcraft.client.gui.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.menu.ArcaneWorkbenchMenu;

/**
 * ArcaneWorkbenchScreen - Client-side GUI for the Arcane Workbench.
 * 
 * Displays:
 * - 3x3 crafting grid
 * - 6 crystal slots around the grid (one per primal aspect)
 * - Output slot
 * - Vis cost and availability
 * - Player inventory
 */
@OnlyIn(Dist.CLIENT)
public class ArcaneWorkbenchScreen extends AbstractContainerScreen<ArcaneWorkbenchMenu> {
    
    private static final ResourceLocation TEXTURE = 
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/arcaneworkbench.png");
    
    // Crystal highlight colors for each primal aspect
    private static final int[] ASPECT_COLORS = {
        Aspect.AIR.getColor(),
        Aspect.FIRE.getColor(),
        Aspect.WATER.getColor(),
        Aspect.EARTH.getColor(),
        Aspect.ORDER.getColor(),
        Aspect.ENTROPY.getColor()
    };
    
    public ArcaneWorkbenchScreen(ArcaneWorkbenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 190;
        this.imageHeight = 234;
        // Adjust label positions for the larger GUI
        this.titleLabelY = 6;
        this.inventoryLabelX = 16;
        this.inventoryLabelY = 140;
    }
    
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, 0, 0, 0.0F);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
    
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        int x = this.leftPos;
        int y = this.topPos;
        
        // Draw main background
        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);
        
        // Get recipe info for highlighting crystals
        IArcaneRecipe recipe = ThaumcraftCraftingManager.findMatchingArcaneRecipe(
                menu.getCraftMatrix(), this.minecraft.player);

        AspectList crystals = null;
        int visCost = 0;

        if (recipe != null) {
            crystals = recipe.getCrystals();
            visCost = ArcaneWorkbenchMenu.discountedVisCost(recipe.getVis(), this.minecraft.player);
        }
        
        // Draw crystal slot highlights if recipe requires crystals
        if (crystals != null && crystals.size() > 0) {
            RenderSystem.enableBlend();
            for (Aspect aspect : crystals.getAspects()) {
                int slotIndex = getAspectSlotIndex(aspect);
                if (slotIndex >= 0) {
                    int slotX = x + ArcaneWorkbenchMenu.CRYSTAL_X[slotIndex];
                    int slotY = y + ArcaneWorkbenchMenu.CRYSTAL_Y[slotIndex];
                    
                    // Draw colored highlight
                    int color = aspect.getColor();
                    float r = ((color >> 16) & 0xFF) / 255.0f;
                    float g = ((color >> 8) & 0xFF) / 255.0f;
                    float b = (color & 0xFF) / 255.0f;
                    
                    RenderSystem.setShaderColor(r, g, b, 0.4f);
                    graphics.blit(TEXTURE, slotX - 1, slotY - 1, 192, 0, 18, 18);
                }
            }
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
        }
    }
    
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Don't draw default title - draw custom vis info instead
        
        int auraVis = menu.getAuraVis();

        IArcaneRecipe recipe = ThaumcraftCraftingManager.findMatchingArcaneRecipe(
                menu.getCraftMatrix(), this.minecraft.player);

        int visCost = 0;
        int discount = 0;

        if (recipe != null) {
            float discountPct = CasterManager.getTotalVisDiscount(this.minecraft.player);
            discount = (int) (discountPct * 100);
            visCost = ArcaneWorkbenchMenu.discountedVisCost(recipe.getVis(), this.minecraft.player);
        }
        
        // Draw vis available text (right side, scaled down)
        graphics.pose().pushPose();
        graphics.pose().translate(168, 46, 0);
        graphics.pose().scale(0.5f, 0.5f, 1.0f);
        
        String availText = auraVis + " " + Component.translatable("gui.thaumcraft.workbench.available").getString();
        int textWidth = this.font.width(availText);
        int textColor = (auraVis < visCost) ? 0xEE4444 : 0x6E8E5E; // Red if not enough, green if ok
        graphics.drawString(this.font, availText, -textWidth / 2, 0, textColor, false);
        
        graphics.pose().popPose();
        
        // Draw vis cost if there's a recipe
        if (visCost > 0) {
            graphics.pose().pushPose();
            graphics.pose().translate(168, 38, 0);
            graphics.pose().scale(0.5f, 0.5f, 1.0f);
            
            String costText = visCost + " " + Component.translatable("gui.thaumcraft.workbench.cost").getString();
            if (discount > 0) {
                costText += " (" + discount + "% " + Component.translatable("gui.thaumcraft.workbench.discount").getString() + ")";
            }
            textWidth = this.font.width(costText);
            graphics.drawString(this.font, costText, -textWidth / 2, 0, 0xC0C0FF, false);
            
            graphics.pose().popPose();
            
            // If not enough vis, gray out the result slot area
            if (auraVis < visCost) {
                // Draw semi-transparent overlay on output slot
                RenderSystem.enableBlend();
                graphics.fill(159, 63, 177, 81, 0x80000000);
                RenderSystem.disableBlend();
            }
        }
        
        // Draw inventory label
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }
    
    /**
     * Get the slot index (0-5) for a primal aspect.
     */
    private int getAspectSlotIndex(Aspect aspect) {
        for (int i = 0; i < ArcaneWorkbenchMenu.PRIMAL_ASPECTS.length; i++) {
            if (ArcaneWorkbenchMenu.PRIMAL_ASPECTS[i] == aspect) {
                return i;
            }
        }
        return -1;
    }
}
