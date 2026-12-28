package thaumcraft.client.gui.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.client.gui.widgets.PlusMinusButton;
import thaumcraft.client.gui.widgets.SealCategoryButton;
import thaumcraft.client.gui.widgets.SealTextureButton;
import thaumcraft.client.gui.widgets.SealToggleButton;
import thaumcraft.common.menu.SealMenu;

import java.util.ArrayList;
import java.util.List;

/**
 * Seal configuration screen with category tabs for priority/color, filter, area,
 * toggles, and tags.
 */
@OnlyIn(Dist.CLIENT)
public class SealScreen extends AbstractContainerScreen<SealMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_base.png");

    private final int middleX;
    private final int middleY;
    private int lastCategory = Integer.MIN_VALUE;
    private int lastToggleHash;
    private final List<SealTextureButton> tooltipButtons = new ArrayList<>();

    public SealScreen(SealMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 232;
        this.middleX = imageWidth / 2;
        this.middleY = (imageHeight - 72) / 2 - 8;
    }

    @Override
    protected void init() {
        super.init();
        setupCategories();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int category = menu.getCurrentCategory();
        int toggleHash = toggleHash();
        if (category != lastCategory || toggleHash != lastToggleHash) {
            setupCategories();
        }
    }

    private int toggleHash() {
        ISealEntity seal = menu.getSeal();
        if (!(seal.getSeal() instanceof ISealConfigToggles toggles) || toggles.getToggles() == null) {
            return 0;
        }
        int hash = 1;
        for (ISealConfigToggles.SealToggle toggle : toggles.getToggles()) {
            hash = 31 * hash + (toggle.getValue() ? 1 : 0);
        }
        return hash;
    }

    private void setupCategories() {
        clearWidgets();
        tooltipButtons.clear();

        int[] categories = menu.getAvailableCategories();
        int currentCategory = menu.getCurrentCategory();
        lastCategory = currentCategory;
        lastToggleHash = toggleHash();

        int c = 0;
        float slice = 60.0f / Math.max(1, categories.length);
        float start = -180.0f + (categories.length - 1) * slice / 2.0f;
        slice = Mth.clamp(slice, 12.0f, 24.0f);

        for (int cat : categories) {
            if (categories.length > 1) {
                int xx = (int) (Mth.cos((start - c * slice) / 180.0f * (float) Math.PI) * 86.0f);
                int yy = (int) (Mth.sin((start - c * slice) / 180.0f * (float) Math.PI) * 86.0f);
                final int catIndex = c;
                addRenderableWidget(new SealCategoryButton(
                        leftPos + middleX + xx - 8,
                        topPos + middleY + yy - 8,
                        cat,
                        currentCategory == cat,
                        b -> switchCategory(catIndex)));
            }
            c++;
        }

        int xxRedstone = (int) (Mth.cos((start - c * slice) / 180.0f * (float) Math.PI) * 86.0f);
        int yyRedstone = (int) (Mth.sin((start - c * slice) / 180.0f * (float) Math.PI) * 86.0f);
        SealTextureButton redstone = new SealTextureButton(
                leftPos + middleX + xxRedstone - 8,
                topPos + middleY + yyRedstone - 8,
                80, 136, 64, 136,
                menu::isRedstoneSensitive,
                () -> Component.translatable(menu.isRedstoneSensitive() ? "golem.prop.redon" : "golem.prop.redoff"),
                b -> toggleRedstone());
        redstone.active = minecraft != null && minecraft.player != null && menu.isOwner(minecraft.player);
        addRenderableWidget(redstone);
        tooltipButtons.add(redstone);

        switch (currentCategory) {
            case ISealGui.CAT_PRIORITY -> setupPriorityCategory();
            case ISealGui.CAT_FILTER -> setupFilterCategory();
            case ISealGui.CAT_AREA -> setupAreaCategory();
            case ISealGui.CAT_TOGGLES -> setupTogglesCategory();
            default -> {
            }
        }
    }

    private void setupPriorityCategory() {
        addRenderableWidget(new PlusMinusButton(leftPos + middleX - 19, topPos + middleY - 17, true, b -> adjustPriority(-1)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX + 9, topPos + middleY - 17, false, b -> adjustPriority(1)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX + 6, topPos + middleY + 4, true, b -> adjustColor(-1)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX + 29, topPos + middleY + 4, false, b -> adjustColor(1)));

        if (minecraft != null && minecraft.player != null && menu.isOwner(minecraft.player)) {
            SealTextureButton lock = new SealTextureButton(
                    leftPos + middleX - 32, topPos + middleY,
                    48, 136, 32, 136,
                    menu::isLocked,
                    () -> Component.translatable(menu.isLocked() ? "golem.prop.lock" : "golem.prop.unlock"),
                    b -> toggleLock());
            addRenderableWidget(lock);
            tooltipButtons.add(lock);
        }
    }

    private void setupFilterCategory() {
        int size = menu.getFilterSize();
        if (size <= 0) {
            return;
        }
        int sy = 16 + (size - 1) / 3 * 12;
        SealTextureButton blacklist = new SealTextureButton(
                leftPos + middleX - 8,
                topPos + middleY + (size - 1) / 3 * 24 - sy + 27,
                16, 136, 0, 136,
                menu::isBlacklist,
                () -> Component.translatable(menu.isBlacklist() ? "button.bl" : "button.wl"),
                b -> toggleBlacklist());
        addRenderableWidget(blacklist);
        tooltipButtons.add(blacklist);
    }

    private void setupAreaCategory() {
        addRenderableWidget(new PlusMinusButton(leftPos + middleX - 19, topPos + middleY - 25, true, b -> adjustArea(0, -1, 0)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX + 9, topPos + middleY - 25, false, b -> adjustArea(0, 1, 0)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX - 19, topPos + middleY, true, b -> adjustArea(-1, 0, 0)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX + 9, topPos + middleY, false, b -> adjustArea(1, 0, 0)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX - 19, topPos + middleY + 25, true, b -> adjustArea(0, 0, -1)));
        addRenderableWidget(new PlusMinusButton(leftPos + middleX + 9, topPos + middleY + 25, false, b -> adjustArea(0, 0, 1)));
    }

    private void setupTogglesCategory() {
        ISealEntity seal = menu.getSeal();
        if (!(seal.getSeal() instanceof ISealConfigToggles toggles) || toggles.getToggles() == null) {
            return;
        }
        ISealConfigToggles.SealToggle[] props = toggles.getToggles();
        int spacing = props.length < 4 ? 8 : props.length < 6 ? 7 : props.length < 9 ? 6 : 5;
        int h = (props.length - 1) * spacing;
        int w = 12;
        for (ISealConfigToggles.SealToggle prop : props) {
            int ww = 12 + Math.min(100, font.width(Component.translatable(prop.getName())));
            ww /= 2;
            if (ww > w) {
                w = ww;
            }
        }
        for (int i = 0; i < props.length; i++) {
            final int toggleIndex = i;
            ISealConfigToggles.SealToggle prop = props[i];
            addRenderableWidget(new SealToggleButton(
                    leftPos + middleX - w,
                    topPos + middleY - 5 - h + i * (spacing * 2),
                    w * 2,
                    Component.translatable(prop.getName()),
                    prop::getValue,
                    b -> toggleProp(toggleIndex)));
        }
    }

    private void sendButton(int buttonId) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
        }
    }

    private void switchCategory(int catIndex) {
        sendButton(catIndex);
    }

    private void adjustPriority(int delta) {
        sendButton(delta > 0 ? 81 : 80);
    }

    private void adjustColor(int delta) {
        sendButton(delta > 0 ? 83 : 82);
    }

    private void adjustArea(int dx, int dy, int dz) {
        int buttonId = 90;
        if (dy != 0) {
            buttonId = dy > 0 ? 91 : 90;
        } else if (dx != 0) {
            buttonId = dx > 0 ? 93 : 92;
        } else if (dz != 0) {
            buttonId = dz > 0 ? 95 : 94;
        }
        sendButton(buttonId);
    }

    private void toggleLock() {
        sendButton(menu.isLocked() ? 26 : 25);
    }

    private void toggleRedstone() {
        sendButton(menu.isRedstoneSensitive() ? 28 : 27);
    }

    private void toggleBlacklist() {
        sendButton(menu.isBlacklist() ? 21 : 20);
    }

    private void toggleProp(int index) {
        ISealEntity seal = menu.getSeal();
        if (seal.getSeal() instanceof ISealConfigToggles toggles && toggles.getToggles() != null
                && index >= 0 && index < toggles.getToggles().length) {
            boolean currentValue = toggles.getToggles()[index].getValue();
            sendButton(currentValue ? 60 + index : 30 + index);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, 0, 0, 0.0F);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        renderFilterCounts(graphics);
        for (SealTextureButton button : tooltipButtons) {
            if (button.isHoveredOrFocused()) {
                graphics.renderTooltip(font, button.getSealTooltip(), mouseX, mouseY);
            }
        }
        renderTagTooltips(graphics, mouseX, mouseY);
        renderColorTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.blit(TEXTURE, leftPos + middleX - 80, topPos + middleY - 80, 96, 0, 160, 160);
        graphics.blit(TEXTURE, leftPos, topPos + 143, 0, 167, 176, 89);

        int currentCategory = menu.getCurrentCategory();
        graphics.drawCenteredString(font, Component.translatable("button.category." + currentCategory),
                leftPos + middleX, topPos + middleY - 64, 0xFFFFFF);

        switch (currentCategory) {
            case ISealGui.CAT_PRIORITY -> renderPriorityCategory(graphics);
            case ISealGui.CAT_FILTER -> renderFilterCategory(graphics);
            case ISealGui.CAT_AREA -> renderAreaCategory(graphics);
            case ISealGui.CAT_TAGS -> renderTagsCategory(graphics);
            default -> {
            }
        }
    }

    private void renderPriorityCategory(GuiGraphics graphics) {
        graphics.blit(TEXTURE, leftPos + middleX + 17, topPos + middleY + 3, 2, 18, 12, 12);
        int color = menu.getColor();
        if (color >= 1 && color <= 16) {
            DyeColor dye = DyeColor.byId(color - 1);
            int rgb = dye.getTextColor();
            float r = ((rgb >> 16) & 255) / 255.0f;
            float g = ((rgb >> 8) & 255) / 255.0f;
            float b = (rgb & 255) / 255.0f;
            RenderSystem.setShaderColor(r, g, b, 1.0f);
            graphics.blit(TEXTURE, leftPos + middleX + 20, topPos + middleY + 6, 74, 31, 6, 6);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }

        graphics.drawCenteredString(font, Component.translatable("golem.prop.priority"),
                leftPos + middleX, topPos + middleY - 28, 0xBBAAFF);
        graphics.drawCenteredString(font, String.valueOf(menu.getPriority()),
                leftPos + middleX, topPos + middleY - 16, 0xFFFFFF);

        if (minecraft != null && minecraft.player != null && menu.isOwner(minecraft.player)) {
            graphics.drawCenteredString(font, Component.translatable("golem.prop.owner"),
                    leftPos + middleX, topPos + middleY + 32, 0xBBAAFF);
        }
    }

    private void renderFilterCategory(GuiGraphics graphics) {
        int size = menu.getFilterSize();
        if (size <= 0) {
            return;
        }
        int sx = 16 + (size - 1) % 3 * 12;
        int sy = 16 + (size - 1) / 3 * 12;
        for (int i = 0; i < size; i++) {
            int x = i % 3;
            int y = i / 3;
            graphics.blit(TEXTURE,
                    leftPos + middleX + x * 24 - sx,
                    topPos + middleY + y * 24 - sy,
                    0, 56, 32, 32);
        }
    }

    private void renderAreaCategory(GuiGraphics graphics) {
        BlockPos area = menu.getArea();
        graphics.drawCenteredString(font, Component.translatable("button.caption.y"),
                leftPos + middleX, topPos + middleY - 33, 0xDDDDDD);
        graphics.drawCenteredString(font, Component.translatable("button.caption.x"),
                leftPos + middleX, topPos + middleY - 9, 0xDDDDDD);
        graphics.drawCenteredString(font, Component.translatable("button.caption.z"),
                leftPos + middleX, topPos + middleY + 15, 0xDDDDDD);
        graphics.drawCenteredString(font, String.valueOf(area.getY()),
                leftPos + middleX, topPos + middleY - 24, 0xFFFFFF);
        graphics.drawCenteredString(font, String.valueOf(area.getX()),
                leftPos + middleX, topPos + middleY, 0xFFFFFF);
        graphics.drawCenteredString(font, String.valueOf(area.getZ()),
                leftPos + middleX, topPos + middleY + 24, 0xFFFFFF);
    }

    private void renderTagsCategory(GuiGraphics graphics) {
        ISealEntity seal = menu.getSeal();
        graphics.drawCenteredString(font, Component.translatable("button.caption.required"),
                leftPos + middleX, topPos + middleY - 26, 0xDDDDDD);
        graphics.drawCenteredString(font, Component.translatable("button.caption.forbidden"),
                leftPos + middleX, topPos + middleY + 6, 0xDDDDDD);

        if (seal.getSeal() == null) {
            return;
        }
        drawTraitRow(graphics, seal.getSeal().getRequiredTags(), topPos + middleY - 8);
        drawTraitRow(graphics, seal.getSeal().getForbiddenTags(), topPos + middleY + 24);
    }

    private void drawTraitRow(GuiGraphics graphics, EnumGolemTrait[] tags, int y) {
        if (tags == null || tags.length == 0) {
            return;
        }
        int startX = leftPos + middleX - (tags.length - 1) * 9 - 8;
        for (int i = 0; i < tags.length; i++) {
            graphics.blit(tags[i].icon, startX + i * 18, y, 0, 0, 16, 16, 16, 16);
        }
    }

    private void renderFilterCounts(GuiGraphics graphics) {
        if (menu.getCurrentCategory() != ISealGui.CAT_FILTER || menu.isBlacklist() || !menu.hasStacksizeLimiters()) {
            return;
        }
        int size = menu.getFilterSize();
        for (int i = 0; i < size; i++) {
            Slot slot = menu.getSlot(i);
            if (slot == null || !slot.isActive() || !slot.hasItem()) {
                continue;
            }
            int sz = menu.getFilterSlotSize(i);
            String text = sz == 0 ? "*" : String.valueOf(sz);
            int color = sz == 0 ? 0xFFAA00 : 0xFFFFFF;
            graphics.drawString(font, text,
                    leftPos + slot.x + 19 - 2 - font.width(text),
                    topPos + slot.y + 9,
                    color, true);
        }
    }

    private void renderTagTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.getCurrentCategory() != ISealGui.CAT_TAGS || menu.getSeal().getSeal() == null) {
            return;
        }
        hoverTraitTooltip(graphics, mouseX, mouseY, menu.getSeal().getSeal().getRequiredTags(), topPos + middleY - 8);
        hoverTraitTooltip(graphics, mouseX, mouseY, menu.getSeal().getSeal().getForbiddenTags(), topPos + middleY + 24);
    }

    private void hoverTraitTooltip(GuiGraphics graphics, int mouseX, int mouseY, EnumGolemTrait[] tags, int y) {
        if (tags == null) {
            return;
        }
        int startX = leftPos + middleX - (tags.length - 1) * 9 - 8;
        for (int i = 0; i < tags.length; i++) {
            int x = startX + i * 18;
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                graphics.renderComponentTooltip(font, List.of(tags[i].getLocalizedName(), tags[i].getLocalizedDescription()), mouseX, mouseY);
            }
        }
    }

    private void renderColorTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.getCurrentCategory() != ISealGui.CAT_PRIORITY) {
            return;
        }
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;
        if (mx >= middleX + 5 && mx <= middleX + 41 && my >= middleY + 3 && my <= middleY + 15) {
            Component text;
            int color = menu.getColor();
            if (color >= 1 && color <= 16) {
                DyeColor dye = DyeColor.byId(color - 1);
                text = Component.translatable("golem.prop.color", Component.translatable("color.minecraft." + dye.getName()));
            } else {
                text = Component.translatable("golem.prop.colorall");
            }
            graphics.renderTooltip(font, text, mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Seal GUI draws its own labels in renderBg.
    }

    @Override
    protected boolean checkHotbarKeyPressed(int keyCode, int scanCode) {
        return false;
    }
}
