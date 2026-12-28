package thaumcraft.client.gui.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.client.gui.widgets.HoverButton;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.menu.GolemBuilderMenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Golem Builder screen. Part cycling and crafting go through the menu buttons,
 * which call TileGolemBuilder's public API.
 */
@OnlyIn(Dist.CLIENT)
public class GolemBuilderScreen extends AbstractContainerScreen<GolemBuilderMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_golembuilder.png");
    private static final ResourceLocation MAT_ICON =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/item/golem.png");

    private final List<HoverButton> hoverButtons = new ArrayList<>();
    private CraftButton craftButton;
    private int lastSelectionHash = Integer.MIN_VALUE;

    public GolemBuilderScreen(GolemBuilderMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 208;
        this.imageHeight = 224;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        rebuildGolemWidgets();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int hash = selectionHash();
        if (hash != lastSelectionHash) {
            rebuildGolemWidgets();
        }
        if (craftButton != null) {
            craftButton.active = menu.getCost() <= 0 && hasAllComponents();
        }
    }

    private int selectionHash() {
        return menu.getSelectedMaterial()
                + 31 * menu.getSelectedHead()
                + 97 * menu.getSelectedArms()
                + 193 * menu.getSelectedLegs()
                + 389 * menu.getSelectedAddon()
                + 17 * menu.getCost();
    }

    private void rebuildGolemWidgets() {
        clearWidgets();
        hoverButtons.clear();
        lastSelectionHash = selectionHash();

        int x = this.leftPos;
        int y = this.topPos;
        boolean crafting = menu.getCost() > 0;

        if (countKnown(GolemHead.getHeads()) > 1) {
            addArrow(x + 101, y + 19, true, 0, crafting);
            addArrow(x + 129, y + 19, false, 1, crafting);
        }
        if (countKnown(GolemMaterial.getMaterials()) > 1) {
            addArrow(x + 5, y + 19, true, 2, crafting);
            addArrow(x + 33, y + 19, false, 3, crafting);
        }
        if (countKnown(GolemArm.getArms()) > 1) {
            addArrow(x + 101, y + 43, true, 4, crafting);
            addArrow(x + 129, y + 43, false, 5, crafting);
        }
        if (countKnown(GolemLeg.getLegs()) > 1) {
            addArrow(x + 101, y + 67, true, 6, crafting);
            addArrow(x + 129, y + 67, false, 7, crafting);
        }
        if (countKnown(GolemAddon.getAddons()) > 1) {
            addArrow(x + 5, y + 67, true, 8, crafting);
            addArrow(x + 33, y + 67, false, 9, crafting);
        }

        IGolemProperties props = menu.getCurrentGolemProperties();
        addPartHover(x + 24, y + 24, props.getMaterial() != null ? props.getMaterial().getLocalizedName() : Component.empty(),
                props.getMaterial() != null ? props.getMaterial().getLocalizedDescription() : Component.empty(),
                MAT_ICON, props.getMaterial() != null ? props.getMaterial().itemColor : 0xFFFFFF);
        addPartHover(x + 120, y + 24, props.getHead() != null ? props.getHead().getLocalizedName() : Component.empty(),
                props.getHead() != null ? props.getHead().getLocalizedDescription() : Component.empty(),
                props.getHead() != null ? props.getHead().icon : null, 0xFFFFFF);
        addPartHover(x + 120, y + 48, props.getArms() != null ? props.getArms().getLocalizedName() : Component.empty(),
                props.getArms() != null ? props.getArms().getLocalizedDescription() : Component.empty(),
                props.getArms() != null ? props.getArms().icon : null, 0xFFFFFF);
        addPartHover(x + 120, y + 72, props.getLegs() != null ? props.getLegs().getLocalizedName() : Component.empty(),
                props.getLegs() != null ? props.getLegs().getLocalizedDescription() : Component.empty(),
                props.getLegs() != null ? props.getLegs().icon : null, 0xFFFFFF);
        if (props.getAddon() != null && props.getAddon().key != null && !props.getAddon().key.equalsIgnoreCase("none")) {
            addPartHover(x + 24, y + 72, props.getAddon().getLocalizedName(), props.getAddon().getLocalizedDescription(),
                    props.getAddon().icon, 0xFFFFFF);
        }

        Set<EnumGolemTrait> traits = props.getTraits();
        if (traits != null && !traits.isEmpty()) {
            EnumGolemTrait[] tags = traits.toArray(EnumGolemTrait[]::new);
            int yy = (tags.length <= 4) ? ((tags.length - 1) % 4 * 8) : 24;
            int xx = (tags.length - 1) / 4 % 4 * 8;
            int i = 0;
            int q = 0;
            for (EnumGolemTrait tag : tags) {
                HoverButton button = new HoverButton(x + 72 + q * 16 - xx, y + 48 + 16 * i - yy, 16, 16,
                        tag.getLocalizedName().getString(), tag.getLocalizedDescription().getString(), tag.icon);
                hoverButtons.add(button);
                addRenderableWidget(button);
                if (++i > 3) {
                    i = 0;
                    ++q;
                }
            }
        }

        ItemStack[] components = props.generateComponents();
        if (components != null && components.length > 0) {
            HoverButton mechanism = new HoverButton(x + 152, y + 24, 16, 16,
                    Aspect.MECHANISM.getName(), Aspect.MECHANISM.getLocalizedDescription(), Aspect.MECHANISM);
            hoverButtons.add(mechanism);
            addRenderableWidget(mechanism);

            int i = 1;
            int q = 0;
            for (ItemStack stack : components) {
                HoverButton component = new HoverButton(x + 152 + q * 16, y + 24 + 16 * i, 16, 16,
                        stack.getHoverName().getString(), null, stack);
                hoverButtons.add(component);
                addRenderableWidget(component);
                if (++i > 3) {
                    i = 0;
                    ++q;
                }
            }
        }

        craftButton = new CraftButton(x + 120, y + 104, b -> sendButton(99));
        craftButton.active = !crafting && hasAllComponents();
        addRenderableWidget(craftButton);
    }

    private void addArrow(int x, int y, boolean left, int buttonId, boolean crafting) {
        var button = addRenderableWidget(net.minecraft.client.gui.components.Button.builder(
                Component.literal(left ? "<" : ">"),
                b -> sendButton(buttonId)
        ).bounds(x, y, 10, 10).build());
        button.active = !crafting;
    }

    private void addPartHover(int x, int y, Component name, Component description, Object content, int color) {
        if (content == null) {
            return;
        }
        HoverButton button = new HoverButton(x, y, 16, 16, name.getString(), description.getString(), content, color);
        hoverButtons.add(button);
        addRenderableWidget(button);
    }

    private int countKnown(Object[] parts) {
        if (parts == null || minecraft == null || minecraft.player == null) {
            return parts == null ? 0 : parts.length;
        }
        int count = 0;
        for (Object part : parts) {
            if (part == null) {
                continue;
            }
            String[] research = researchOf(part);
            if (research == null || research.length == 0
                    || ThaumcraftCapabilities.knowsResearchStrict(minecraft.player, research)) {
                count++;
            }
        }
        return count;
    }

    private String[] researchOf(Object part) {
        if (part instanceof GolemMaterial mat) {
            return mat.research;
        }
        if (part instanceof GolemHead head) {
            return head.research;
        }
        if (part instanceof GolemArm arm) {
            return arm.research;
        }
        if (part instanceof GolemLeg leg) {
            return leg.research;
        }
        if (part instanceof GolemAddon addon) {
            return addon.research;
        }
        return null;
    }

    private boolean hasAllComponents() {
        if (minecraft == null || minecraft.player == null) {
            return false;
        }
        ItemStack[] components = menu.getCurrentGolemProperties().generateComponents();
        if (components == null) {
            return true;
        }
        for (ItemStack component : components) {
            if (!InventoryUtils.isPlayerCarryingAmount(minecraft.player, component, true)) {
                return false;
            }
        }
        return true;
    }

    private void sendButton(int buttonId) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, 0, 0, 0.0F);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        for (HoverButton button : hoverButtons) {
            button.renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        int x = this.leftPos;
        int y = this.topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        IGolemProperties props = menu.getCurrentGolemProperties();
        ItemStack[] components = props.generateComponents();
        if (components != null && minecraft != null && minecraft.player != null) {
            int i = 1;
            int q = 0;
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.5f);
            for (ItemStack component : components) {
                if (!InventoryUtils.isPlayerCarryingAmount(minecraft.player, component, true)) {
                    graphics.blit(TEXTURE, x + 144 + q * 16, y + 16 + 16 * i, 240, 0, 16, 16);
                }
                if (++i > 3) {
                    i = 0;
                    ++q;
                }
            }
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }

        if (menu.getCost() > 0) {
            int progress = (int) (46.0f * menu.getCraftingProgress());
            graphics.blit(TEXTURE, x + 145, y + 89, 209, 89, progress, 6);
        }

        float[] stats = computeStats(props);
        graphics.drawCenteredString(this.font, String.format("%.1f", stats[0]), x + 48, y + 108, 0xFFFFFF);
        graphics.drawCenteredString(this.font, String.format("%.1f", stats[1]), x + 72, y + 108, 0xFFFFFF);
        graphics.drawCenteredString(this.font, String.format("%.1f", stats[2]), x + 97, y + 108, 0xFFFFFF);
    }

    private float[] computeStats(IGolemProperties props) {
        GolemMaterial mat = props.getMaterial();
        int health = 10 + (mat != null ? mat.healthMod : 0);
        int armor = mat != null ? mat.armor : 0;
        double damage = props.hasTrait(EnumGolemTrait.FIGHTER) && mat != null ? mat.damage : 0.0;
        if (props.hasTrait(EnumGolemTrait.FRAGILE)) {
            health = (int) (health * 0.75);
            armor = (int) (armor * 0.75);
        }
        if (props.hasTrait(EnumGolemTrait.ARMORED)) {
            armor = (int) Math.max(armor * 1.5, armor + 1);
        }
        if (props.hasTrait(EnumGolemTrait.BRUTAL)) {
            damage = Math.max(damage * 1.5, damage + 1.0);
        }
        return new float[] { health / 2.0f, armor / 2.0f, (float) (damage / 2.0) };
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        IGolemProperties props = menu.getCurrentGolemProperties();
        ItemStack[] components = props.generateComponents();
        int cost = 0;
        if (components != null) {
            cost = props.getTraits().size() * 2;
            for (ItemStack component : components) {
                cost += component.getCount();
            }
        }
        if (menu.getMaxCost() > 0) {
            cost = menu.getCost();
        }
        if (components != null && components.length > 0) {
            String text = String.valueOf(menu.getMaxCost() > 0 ? menu.getCost() : cost);
            graphics.drawString(font, text, 162 - font.width(text), 24, 0xFFFFFF, false);
        }

        graphics.blit(TEXTURE, 12, 12, 228, 124, 24, 24);
        graphics.blit(TEXTURE, 12, 60, 228, 124, 24, 24);
        graphics.blit(TEXTURE, 108, 12, 228, 124, 24, 24);
        graphics.blit(TEXTURE, 108, 36, 228, 124, 24, 24);
        graphics.blit(TEXTURE, 108, 60, 228, 124, 24, 24);
    }

    @OnlyIn(Dist.CLIENT)
    private static class CraftButton extends net.minecraft.client.gui.components.Button {
        CraftButton(int x, int y, OnPress onPress) {
            super(x, y, 24, 16, Component.translatable("gui.thaumcraft.golembuilder.craft"), onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            float brightness = active && isHoveredOrFocused() ? 1.0f : 0.9f;
            RenderSystem.setShaderColor(brightness, brightness, brightness, 1.0f);
            graphics.blit(TEXTURE, getX(), getY(), 216, 64, 24, 16);
            if (!active) {
                graphics.blit(TEXTURE, getX(), getY(), 216, 40, 24, 16);
            }
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }
}
