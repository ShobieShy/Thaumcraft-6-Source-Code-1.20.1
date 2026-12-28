package thaumcraft.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.crafting.RecipeLookup;
import thaumcraft.client.lib.AspectRenderer;
import thaumcraft.common.lib.crafting.CrucibleRecipeType;
import thaumcraft.common.lib.crafting.InfusionRecipeType;

import java.util.ArrayList;
import java.util.List;

/**
 * RecipeRenderer - Helper class for rendering recipes in the Thaumonomicon.
 * 
 * Supports:
 * - Vanilla crafting recipes (shaped and shapeless)
 * - Arcane crafting recipes
 * - Crucible recipes
 * - Infusion recipes
 * 
 * Ported from GuiResearchPage recipe rendering code.
 */
@OnlyIn(Dist.CLIENT)
public class RecipeRenderer {
    
    private static final ResourceLocation OVERLAY_TEXTURE = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_researchbook_overlay.png");
    private static final ResourceLocation BOOK_TEXTURE = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_researchbook.png");
    
    private static final int SLOT_SIZE = 18;
    private static final int ITEM_SIZE = 16;
    
    // Cycle counter for animated ingredients
    private static long lastCycleTime = 0;
    private static int cycleIndex = 0;
    
    /**
     * Render a recipe at the given position.
     * 
     * @param graphics the graphics context
     * @param recipeId the recipe resource location
     * @param x center X position
     * @param y center Y position
     * @param mouseX mouse X for tooltips
     * @param mouseY mouse Y for tooltips
     * @param font the font renderer
     * @return list of tooltip components if hovering over an item, null otherwise
     */
    public static List<net.minecraft.network.chat.Component> renderRecipe(
            GuiGraphics graphics, ResourceLocation recipeId, int x, int y, 
            int mouseX, int mouseY, Font font) {
        
        // Update cycle for animated ingredients
        updateCycle();
        
        // Try to find the recipe
        Object recipe = findRecipe(recipeId);
        
        if (recipe == null) {
            // Recipe not found - draw placeholder
            graphics.drawCenteredString(font, "Recipe not found:", x, y - 20, 0x804040);
            String idStr = recipeId.toString();
            if (idStr.length() > 30) {
                idStr = "..." + idStr.substring(idStr.length() - 27);
            }
            graphics.drawCenteredString(font, idStr, x, y - 8, 0x606060);
            return null;
        }
        
        // Render based on recipe type
        if (recipe instanceof CrucibleRecipe crucible) {
            return renderCrucibleRecipe(graphics, crucible.getRecipeOutput(), crucible.getCatalyst(),
                    crucible.getAspects(), x, y, mouseX, mouseY, font);
        } else if (recipe instanceof CrucibleRecipeType crucible) {
            return renderCrucibleRecipe(graphics, crucible.getResultItem(), crucible.getCatalyst(),
                    crucible.getAspects(), x, y, mouseX, mouseY, font);
        } else if (recipe instanceof InfusionRecipe infusion) {
            return renderInfusionRecipe(graphics, infusion.getRecipeInput(), infusion.getComponents(),
                    infusion.getRecipeOutput() instanceof ItemStack stack ? stack : ItemStack.EMPTY,
                    infusion.getAspects(), infusion.instability, x, y, mouseX, mouseY, font);
        } else if (recipe instanceof InfusionRecipeType infusion) {
            return renderInfusionRecipe(graphics, infusion.getCentralItem(), infusion.getComponents(),
                    infusion.getResultItem(), infusion.getAspects(), infusion.getInstability(),
                    x, y, mouseX, mouseY, font);
        } else if (recipe instanceof IArcaneRecipe arcane) {
            return renderArcaneRecipe(graphics, arcane, x, y, mouseX, mouseY, font);
        } else if (recipe instanceof CraftingRecipe crafting) {
            return renderCraftingRecipe(graphics, crafting, x, y, mouseX, mouseY, font);
        } else if (recipe instanceof ThaumcraftApi.BluePrint blueprint) {
            return renderBlueprint(graphics, blueprint, x, y, mouseX, mouseY, font);
        } else {
            // Unknown recipe type
            graphics.drawCenteredString(font, "Unknown recipe type", x, y, 0x804040);
            return null;
        }
    }
    
    /**
     * Find a recipe by its resource location.
     */
    private static Object findRecipe(ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        RecipeManager manager = mc.level != null ? mc.level.getRecipeManager() : null;
        return RecipeLookup.find(id, manager);
    }
    
    /**
     * Update the cycle index for animated ingredients.
     */
    private static void updateCycle() {
        long now = System.currentTimeMillis();
        if (now - lastCycleTime > 1000) {
            cycleIndex++;
            lastCycleTime = now;
        }
    }
    
    /**
     * Get the current item from an ingredient (cycles through options).
     */
    private static ItemStack cycleIngredient(Ingredient ingredient, int slotIndex) {
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) return ItemStack.EMPTY;
        return items[(cycleIndex + slotIndex) % items.length];
    }
    
    // ==================== Vanilla Crafting ====================
    
    private static List<net.minecraft.network.chat.Component> renderCraftingRecipe(
            GuiGraphics graphics, CraftingRecipe recipe, int x, int y, 
            int mouseX, int mouseY, Font font) {
        
        List<net.minecraft.network.chat.Component> tooltip = null;
        
        // Draw title
        String title = recipe instanceof ShapedRecipe ? "Crafting (Shaped)" : "Crafting (Shapeless)";
        graphics.drawCenteredString(font, title, x, y - 70, 0x505050);
        
        // Draw crafting grid background
        graphics.fill(x - 30, y - 50, x + 30, y + 10, 0x20000000);
        
        // Draw output
        ItemStack output = recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
        renderItem(graphics, output, x - 8, y + 25);
        tooltip = checkItemTooltip(output, x - 8, y + 25, mouseX, mouseY, tooltip);
        
        // Draw arrow
        graphics.drawString(font, "→", x + 20, y - 18, 0x404040, false);
        
        // Draw ingredients
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : (ingredients.size() + 2) / 3;
        
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ing = ingredients.get(i);
            if (ing.isEmpty()) continue;
            
            int gridX, gridY;
            if (recipe instanceof ShapedRecipe) {
                gridX = i % width;
                gridY = i / width;
            } else {
                gridX = i % 3;
                gridY = i / 3;
            }
            
            int itemX = x - 28 + gridX * SLOT_SIZE;
            int itemY = y - 48 + gridY * SLOT_SIZE;
            
            ItemStack stack = cycleIngredient(ing, i);
            renderItem(graphics, stack, itemX, itemY);
            tooltip = checkItemTooltip(stack, itemX, itemY, mouseX, mouseY, tooltip);
        }
        
        return tooltip;
    }
    
    // ==================== Arcane Crafting ====================
    
    private static List<net.minecraft.network.chat.Component> renderArcaneRecipe(
            GuiGraphics graphics, IArcaneRecipe recipe, int x, int y, 
            int mouseX, int mouseY, Font font) {
        
        List<net.minecraft.network.chat.Component> tooltip = null;
        
        // Draw title
        graphics.drawCenteredString(font, "Arcane Crafting", x, y - 70, 0x505050);
        
        // Draw crafting grid background
        graphics.fill(x - 30, y - 50, x + 30, y + 10, 0x20404080);
        
        // Draw output
        ItemStack output = recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
        renderItem(graphics, output, x - 8, y + 30);
        tooltip = checkItemTooltip(output, x - 8, y + 30, mouseX, mouseY, tooltip);
        
        // Draw vis cost
        int visCost = recipe.getVis();
        if (visCost > 0) {
            graphics.drawCenteredString(font, "Vis: " + visCost, x, y + 52, 0x8080FF);
        }
        
        // Draw crystal requirements
        AspectList crystals = recipe.getCrystals();
        if (crystals != null && crystals.size() > 0) {
            int totalWidth = crystals.size() * 20 - 4;
            int crystalX = x - totalWidth / 2;
            int crystalY = y + 58;
            
            for (Aspect aspect : crystals.getAspects()) {
                int amount = crystals.getAmount(aspect);
                // Draw small aspect icon with amount for crystals
                AspectRenderer.drawAspectSmall(graphics, crystalX, crystalY, aspect);
                graphics.drawString(font, "x" + amount, crystalX + 10, crystalY + 2, 0xFFFFFF, false);
                crystalX += 28;
            }
        }
        
        // Draw ingredients (3x3 grid)
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        for (int i = 0; i < ingredients.size() && i < 9; i++) {
            Ingredient ing = ingredients.get(i);
            if (ing.isEmpty()) continue;
            
            int gridX = i % 3;
            int gridY = i / 3;
            int itemX = x - 28 + gridX * SLOT_SIZE;
            int itemY = y - 48 + gridY * SLOT_SIZE;
            
            ItemStack stack = cycleIngredient(ing, i);
            renderItem(graphics, stack, itemX, itemY);
            tooltip = checkItemTooltip(stack, itemX, itemY, mouseX, mouseY, tooltip);
        }
        
        return tooltip;
    }
    
    // ==================== Crucible ====================
    
    private static List<net.minecraft.network.chat.Component> renderCrucibleRecipe(
            GuiGraphics graphics, ItemStack output, Ingredient catalystIngredient, AspectList aspects,
            int x, int y, int mouseX, int mouseY, Font font) {
        
        List<net.minecraft.network.chat.Component> tooltip = null;
        
        // Draw title
        graphics.drawCenteredString(font, "Crucible", x, y - 70, 0x505050);
        
        // Draw crucible shape (simplified)
        graphics.fill(x - 25, y - 30, x + 25, y + 30, 0x30804020);
        graphics.fill(x - 20, y - 25, x + 20, y + 25, 0x40402010);
        
        // Draw output above
        renderItem(graphics, output, x - 8, y - 55);
        tooltip = checkItemTooltip(output, x - 8, y - 55, mouseX, mouseY, tooltip);
        
        // Draw catalyst to the left
        ItemStack catalyst = cycleIngredient(catalystIngredient, 0);
        renderItem(graphics, catalyst, x - 50, y - 10);
        tooltip = checkItemTooltip(catalyst, x - 50, y - 10, mouseX, mouseY, tooltip);
        graphics.drawString(font, "→", x - 32, y - 6, 0x404040, false);
        
        // Draw aspects required
        if (aspects != null && aspects.size() > 0) {
            int aspectY = y + 40;
            graphics.drawCenteredString(font, "Essentia:", x, aspectY, 0x606060);
            aspectY += 12;
            
            // Center the aspects
            int totalWidth = aspects.size() * 20 - 4;
            int aspectX = x - totalWidth / 2;
            
            for (Aspect aspect : aspects.getAspects()) {
                int amount = aspects.getAmount(aspect);
                List<net.minecraft.network.chat.Component> aspectTooltip = 
                        AspectRenderer.drawAspectWithTooltip(graphics, aspectX, aspectY, 
                                aspect, amount, mouseX, mouseY);
                if (aspectTooltip != null && tooltip == null) {
                    tooltip = aspectTooltip;
                }
                aspectX += 20;
            }
        }
        
        return tooltip;
    }
    
    // ==================== Infusion ====================
    
    private static List<net.minecraft.network.chat.Component> renderInfusionRecipe(
            GuiGraphics graphics, Ingredient centralIngredient, NonNullList<Ingredient> components,
            ItemStack output, AspectList aspects, int instability,
            int x, int y, int mouseX, int mouseY, Font font) {
        
        List<net.minecraft.network.chat.Component> tooltip = null;
        
        // Draw title
        graphics.drawCenteredString(font, "Infusion", x, y - 70, 0x505050);
        
        // Draw matrix shape (center circle)
        graphics.fill(x - 12, y - 12, x + 12, y + 12, 0x40800080);
        
        // Draw central item
        ItemStack central = cycleIngredient(centralIngredient, 0);
        renderItem(graphics, central, x - 8, y - 8);
        tooltip = checkItemTooltip(central, x - 8, y - 8, mouseX, mouseY, tooltip);
        
        // Draw output above
        renderItem(graphics, output, x - 8, y - 55);
        tooltip = checkItemTooltip(output, x - 8, y - 55, mouseX, mouseY, tooltip);
        
        // Draw components in a circle
        int numComponents = components.size();
        int radius = 35;
        
        for (int i = 0; i < numComponents; i++) {
            double angle = (2 * Math.PI * i / Math.max(1, numComponents)) - Math.PI / 2;
            int compX = x + (int)(Math.cos(angle) * radius) - 8;
            int compY = y + (int)(Math.sin(angle) * radius) - 8;
            
            ItemStack comp = cycleIngredient(components.get(i), i);
            renderItem(graphics, comp, compX, compY);
            tooltip = checkItemTooltip(comp, compX, compY, mouseX, mouseY, tooltip);
        }
        
        // Draw aspects required
        if (aspects != null && aspects.size() > 0) {
            int aspectY = y + 50;
            graphics.drawCenteredString(font, "Essentia:", x, aspectY, 0x606060);
            aspectY += 12;
            
            // Limit to 5 aspects, center them
            int displayCount = Math.min(aspects.size(), 5);
            int totalWidth = displayCount * 20 - 4;
            int aspectX = x - totalWidth / 2;
            
            int count = 0;
            for (Aspect aspect : aspects.getAspects()) {
                if (count >= 5) {
                    graphics.drawString(font, "...", aspectX, aspectY + 4, 0x808080, false);
                    break;
                }
                int amount = aspects.getAmount(aspect);
                List<net.minecraft.network.chat.Component> aspectTooltip = 
                        AspectRenderer.drawAspectWithTooltip(graphics, aspectX, aspectY, 
                                aspect, amount, mouseX, mouseY);
                if (aspectTooltip != null && tooltip == null) {
                    tooltip = aspectTooltip;
                }
                aspectX += 20;
                count++;
            }
        }
        
        // Draw instability
        if (instability > 0) {
            String instText = "Instability: " + instability;
            int instColor = instability > 3 ? 0xFF6060 : (instability > 1 ? 0xFFFF60 : 0x60FF60);
            graphics.drawCenteredString(font, instText, x, y + 80, instColor);
        }
        
        return tooltip;
    }

    private static List<net.minecraft.network.chat.Component> renderBlueprint(
            GuiGraphics graphics, ThaumcraftApi.BluePrint blueprint, int x, int y,
            int mouseX, int mouseY, Font font) {
        List<net.minecraft.network.chat.Component> tooltip = null;
        graphics.drawCenteredString(font, "Multiblock", x, y - 70, 0x505050);
        ItemStack display = blueprint.getDisplayStack();
        if (display != null && !display.isEmpty()) {
            renderItem(graphics, display, x - 8, y - 50);
            tooltip = checkItemTooltip(display, x - 8, y - 50, mouseX, mouseY, tooltip);
        }
        ItemStack[] ingredients = blueprint.getIngredientList();
        if (ingredients != null) {
            int startX = x - (ingredients.length * SLOT_SIZE) / 2;
            for (int i = 0; i < ingredients.length; i++) {
                ItemStack stack = ingredients[i];
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                int itemX = startX + i * SLOT_SIZE;
                renderItem(graphics, stack, itemX, y);
                tooltip = checkItemTooltip(stack, itemX, y, mouseX, mouseY, tooltip);
            }
        }
        return tooltip;
    }
    
    // ==================== Helpers ====================
    
    /**
     * Render an item stack at the given position.
     */
    private static void renderItem(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
    
    /**
     * Check if mouse is hovering over an item and return tooltip if so.
     */
    private static List<net.minecraft.network.chat.Component> checkItemTooltip(
            ItemStack stack, int itemX, int itemY, int mouseX, int mouseY,
            List<net.minecraft.network.chat.Component> existingTooltip) {
        
        if (existingTooltip != null) return existingTooltip;
        if (stack.isEmpty()) return null;
        
        if (mouseX >= itemX && mouseX < itemX + ITEM_SIZE && 
            mouseY >= itemY && mouseY < itemY + ITEM_SIZE) {
            return stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(Minecraft.getInstance().level), Minecraft.getInstance().player, 
                    Minecraft.getInstance().options.advancedItemTooltips ? 
                    net.minecraft.world.item.TooltipFlag.Default.ADVANCED : 
                    net.minecraft.world.item.TooltipFlag.Default.NORMAL);
        }
        return null;
    }
}
