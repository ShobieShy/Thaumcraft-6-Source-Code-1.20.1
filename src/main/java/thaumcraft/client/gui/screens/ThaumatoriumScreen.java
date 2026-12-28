package thaumcraft.client.gui.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.client.lib.AspectRenderer;
import thaumcraft.common.lib.crafting.CrucibleRecipeType;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.misc.PacketSelectThaumotoriumRecipeToServer;
import thaumcraft.common.menu.ThaumatoriumMenu;
import thaumcraft.common.tiles.crafting.TileThaumatorium;
import thaumcraft.init.ModSounds;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Client GUI for the Thaumatorium. Lists available and queued crucible recipes,
 * pages them like the original GuiThaumatorium, and sends
 * PacketSelectThaumotoriumRecipeToServer when a recipe icon is clicked.
 */
@OnlyIn(Dist.CLIENT)
public class ThaumatoriumScreen extends AbstractContainerScreen<ThaumatoriumMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_thaumatorium.png");
    private static final Map<Integer, CrucibleRecipeType> RECIPE_CACHE = new HashMap<>();

    private int index;
    private ArrayList<Integer> hashList = new ArrayList<>();
    private long lastHLUpdate;

    public ThaumatoriumScreen(ThaumatoriumMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 175;
        this.imageHeight = 216;
        this.inventoryLabelY = this.imageHeight - 94;
        TileThaumatorium tile = menu.getBlockEntity();
        if (tile != null && minecraftPlayer() != null) {
            tile.updateRecipes(minecraftPlayer());
        }
    }

    private net.minecraft.world.entity.player.Player minecraftPlayer() {
        return this.minecraft != null ? this.minecraft.player : null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, 0, 0, 0.0F);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        renderRecipeTooltip(mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        int k = this.leftPos;
        int l = this.topPos;
        graphics.blit(TEXTURE, k, l, 0, 0, this.imageWidth, this.imageHeight);

        TileThaumatorium inventory = menu.getBlockEntity();
        if (inventory == null) {
            return;
        }
        if (this.minecraft != null && this.minecraft.player != null) {
            inventory.updateRecipes(this.minecraft.player);
        }

        long t = System.currentTimeMillis();
        if (t > lastHLUpdate) {
            hashList = inventory.generateRecipeHashlist();
            lastHLUpdate = t + 500L;
        }
        if (!hashList.isEmpty()) {
            if (index > hashList.size() / 2) {
                index = hashList.size() / 2;
            }
            if (index < 0 || hashList.size() <= 6) {
                index = 0;
            }
            if (hashList.size() > 6) {
                if (index > 0) {
                    graphics.blit(TEXTURE, k + 82, l + 56, 176, 56, 8, 11);
                }
                if (index < hashList.size() / 2.0f - 3.0f) {
                    graphics.blit(TEXTURE, k + 82, l + 93, 176, 93, 8, 11);
                }
            }
        }
        drawAspects(graphics, k, l, t, inventory);
        int maxRecipes = Math.max(menu.getMaxRecipes(), inventory.maxRecipes);
        if (maxRecipes > 1) {
            String text = inventory.recipeHash.size() + "/" + maxRecipes;
            graphics.pose().pushPose();
            graphics.pose().translate(k + 64, l + 48, 0);
            graphics.pose().scale(0.5f, 0.5f, 1.0f);
            int ll = this.font.width(text) / 2;
            graphics.drawString(this.font, text, -ll, 0, 0xFFFFFF, false);
            graphics.pose().popPose();
        }
        drawOutput(graphics, k, l, t, inventory);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }

    private CrucibleRecipeType getRecipeCached(int hash) {
        if (RECIPE_CACHE.containsKey(hash)) {
            return RECIPE_CACHE.get(hash);
        }
        TileThaumatorium tile = menu.getBlockEntity();
        CrucibleRecipeType recipe = tile != null ? TileThaumatorium.findRecipeByHash(tile.getLevel(), hash) : null;
        if (recipe != null) {
            RECIPE_CACHE.put(hash, recipe);
        }
        return recipe;
    }

    private void drawAspects(GuiGraphics graphics, int k, int l, long time, TileThaumatorium inventory) {
        if (inventory.recipeHash.isEmpty()) {
            return;
        }
        int hash = inventory.recipeHash.get((int) (time / 1000L % inventory.recipeHash.size()));
        CrucibleRecipeType cr = getRecipeCached(hash);
        if (cr == null) {
            return;
        }
        int count = 0;
        int px = 0;
        int py = 0;
        for (Aspect aspect : cr.getAspects().getAspectsSortedByName()) {
            graphics.blit(TEXTURE, k + 98 + 16 * px, l + 40 + 20 * py, 176, 4, 12, 3);
            int i1 = (int) (inventory.essentia.getAmount(aspect) / (float) cr.getAspects().getAmount(aspect) * 12.0f);
            i1 = Math.max(0, Math.min(12, i1));
            int color = aspect.getColor();
            float r = ((color >> 16) & 0xFF) / 255.0f;
            float g = ((color >> 8) & 0xFF) / 255.0f;
            float b = (color & 0xFF) / 255.0f;
            RenderSystem.setShaderColor(r, g, b, 1.0f);
            graphics.blit(TEXTURE, k + 98 + 16 * px, l + 40 + 20 * py, 176, 0, i1, 3);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            if (++px > 1) {
                px = 0;
                ++py;
            }
            if (++count >= 8) {
                break;
            }
        }
        count = 0;
        px = 0;
        py = 0;
        for (Aspect aspect : cr.getAspects().getAspectsSortedByName()) {
            AspectRenderer.drawAspect(graphics, k + 96 + 16 * px, l + 24 + 20 * py, aspect,
                    cr.getAspects().getAmount(aspect));
            if (++px > 1) {
                px = 0;
                ++py;
            }
            if (++count >= 8) {
                break;
            }
        }
    }

    private void drawOutput(GuiGraphics graphics, int x, int y, long time, TileThaumatorium inventory) {
        int px = 0;
        int py = 0;
        int q = 0;
        int idx = 0;
        for (int hash : hashList) {
            if (q++ < index * 2) {
                continue;
            }
            CrucibleRecipeType cr = getRecipeCached(hash);
            if (cr == null) {
                continue;
            }
            drawOutputIcon(graphics, x + 48 + px * 16, y + 56 + py * 16, cr, time, inventory);
            if (++px > 1) {
                px = 0;
                ++py;
            }
            if (++idx >= 6) {
                break;
            }
        }
    }

    private void drawOutputIcon(GuiGraphics graphics, int x, int y, CrucibleRecipeType cr, long time,
                                TileThaumatorium inventory) {
        int hash = TileThaumatorium.hashOf(cr);
        if (inventory.recipeHash.contains(hash)) {
            int current = inventory.recipeHash.get((int) (time / 1000L % inventory.recipeHash.size()));
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.7f);
            graphics.blit(TEXTURE, x, y, 176, 8, 16, 16);
            if (inventory.recipeHash.size() > 1 && current == hash) {
                graphics.blit(TEXTURE, x, y, 176, 8, 16, 16);
            }
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
        }
        ItemStack output = cr.getResultItem();
        graphics.renderItem(output, x, y);
        graphics.renderItemDecorations(this.font, output, x, y);
    }

    private void renderRecipeTooltip(int mx, int my) {
        int x = this.leftPos;
        int y = this.topPos;
        int px = 0;
        int py = 0;
        int q = 0;
        int idx = 0;
        for (int hash : hashList) {
            if (q++ < index * 2) {
                continue;
            }
            CrucibleRecipeType cr = getRecipeCached(hash);
            if (cr == null) {
                continue;
            }
            int xx = mx - (x + 48 + px * 16);
            int yy = my - (y + 56 + py * 16);
            if (xx >= 0 && yy >= 0 && xx < 16 && yy < 16) {
                this.setTooltipForNextRenderPass(cr.getResultItem().getHoverName());
                return;
            }
            if (++px > 1) {
                px = 0;
                ++py;
            }
            if (++idx >= 6) {
                break;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        boolean handled = super.mouseClicked(mx, my, button);
        TileThaumatorium inventory = menu.getBlockEntity();
        if (inventory == null || this.minecraft == null || this.minecraft.player == null) {
            return handled;
        }
        int gx = this.leftPos;
        int gy = this.topPos;
        int px = 0;
        int py = 0;
        int q = 0;
        int idx = 0;
        for (int hash : hashList) {
            if (q++ < index * 2) {
                continue;
            }
            CrucibleRecipeType cr = getRecipeCached(hash);
            if (cr == null) {
                continue;
            }
            double x = mx - (gx + 48 + px * 16);
            double y = my - (gy + 56 + py * 16);
            if (x >= 0 && y >= 0 && x < 16 && y < 16) {
                PacketHandler.sendToServer(new PacketSelectThaumotoriumRecipeToServer(
                        this.minecraft.player, inventory.getBlockPos(), hash));
                playButtonSelect();
                lastHLUpdate = 0L;
                return true;
            }
            if (++px > 1) {
                px = 0;
                ++py;
            }
            if (++idx >= 6) {
                break;
            }
        }
        if (hashList.size() > 6) {
            if (index > 0) {
                double x2 = mx - (gx + 82);
                double y2 = my - (gy + 56);
                if (x2 >= 0 && y2 >= 0 && x2 < 8 && y2 < 11) {
                    --index;
                    playButtonClick();
                    lastHLUpdate = 0L;
                    return true;
                }
            }
            if (index < hashList.size() / 2.0f - 3.0f) {
                double x2 = mx - (gx + 82);
                double y2 = my - (gy + 93);
                if (x2 >= 0 && y2 >= 0 && x2 < 8 && y2 < 11) {
                    ++index;
                    playButtonClick();
                    lastHLUpdate = 0L;
                    return true;
                }
            }
        }
        return handled;
    }

    private void playButtonSelect() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HH_ON.get(), 1.0f, 0.3f));
        }
    }

    private void playButtonClick() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CLACK.get(), 1.0f, 0.4f));
        }
    }
}
