package thaumcraft.client.gui.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.client.gui.widgets.ImageButton;
import thaumcraft.client.gui.widgets.PlusMinusButton;
import thaumcraft.client.gui.widgets.SliderWidget;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.misc.PacketLogisticsRequestToServer;
import thaumcraft.common.lib.network.misc.PacketMiscStringToServer;
import thaumcraft.common.menu.LogisticsMenu;
import thaumcraft.init.ModSounds;

/**
 * Logistics request screen: 9x9 ghost grid, search, amount, and request packets.
 */
@OnlyIn(Dist.CLIENT)
public class LogisticsScreen extends AbstractContainerScreen<LogisticsMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_logistics.png");
    private static final ResourceLocation BASE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_base.png");

    private int selectedSlot = -1;
    private ItemStack selectedStack = ItemStack.EMPTY;
    private int lastScrollPos = 0;
    private int stackSize = 1;
    private int lastStackSize = 1;
    private long lastUpdateTime = 0;
    private int lastSliderMax = Integer.MIN_VALUE;

    private EditBox searchField;
    private SliderWidget scrollbar;
    private SliderWidget countbar;
    private PlusMinusButton decreaseButton;
    private PlusMinusButton increaseButton;
    private ImageButton requestButton;

    public LogisticsScreen(LogisticsMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 215;
        this.imageHeight = 215;
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("▲"), b -> scroll(-1))
                .bounds(leftPos + 195, topPos + 16, 10, 10).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("▼"), b -> scroll(1))
                .bounds(leftPos + 195, topPos + 180, 10, 10).build());

        decreaseButton = new PlusMinusButton(leftPos + 13, topPos + 195, true, b -> adjustStackSize(-1));
        increaseButton = new PlusMinusButton(leftPos + 57, topPos + 195, false, b -> adjustStackSize(1));
        addRenderableWidget(decreaseButton);
        addRenderableWidget(increaseButton);

        requestButton = new ImageButton(leftPos + 136, topPos + 206, 40, 13,
                "tc.logistics.request", null, BASE_TEXTURE, 37, 82, 40, 13,
                b -> requestItems());
        addRenderableWidget(requestButton);

        rebuildScrollbars();

        searchField = new EditBox(font, leftPos + 143, topPos + 196, 55, font.lineHeight, Component.translatable("tc.logistics.search"));
        searchField.setMaxLength(10);
        searchField.setBordered(true);
        searchField.setVisible(true);
        searchField.setTextColor(0xFFFFFF);
        searchField.setResponder(this::onSearchTextChanged);
        addRenderableWidget(searchField);

        updateControlVisibility();
    }

    private void rebuildScrollbars() {
        if (scrollbar != null) {
            removeWidget(scrollbar);
        }
        if (countbar != null) {
            removeWidget(countbar);
        }
        int maxScroll = Math.max(0, menu.getEnd());
        lastSliderMax = maxScroll;
        scrollbar = new SliderWidget(leftPos + 196, topPos + 28, 8, 149, 0, Math.max(1, maxScroll), menu.getStart(), true,
                value -> {
                    int target = Math.round(value);
                    if (target != lastScrollPos) {
                        lastScrollPos = target;
                        sendButton(100 + target);
                    }
                });
        addRenderableWidget(scrollbar);

        int maxCount = selectedStack.isEmpty() ? 64 : Math.max(1, selectedStack.getCount());
        countbar = new SliderWidget(leftPos + 24, topPos + 196, 32, 8, 1, maxCount, stackSize, false,
                value -> {
                    int size = Math.max(1, Math.round(value));
                    if (size != lastStackSize) {
                        lastStackSize = size;
                        stackSize = size;
                    }
                });
        addRenderableWidget(countbar);
        updateControlVisibility();
    }

    private void updateControlVisibility() {
        boolean hasSelection = selectedSlot >= 0 && !selectedStack.isEmpty();
        if (decreaseButton != null) {
            decreaseButton.visible = hasSelection;
        }
        if (increaseButton != null) {
            increaseButton.visible = hasSelection;
        }
        if (requestButton != null) {
            requestButton.visible = hasSelection;
        }
        if (countbar != null) {
            countbar.visible = hasSelection;
        }
    }

    private void adjustStackSize(int scrollY) {
        if (selectedSlot < 0 || selectedStack.isEmpty()) {
            return;
        }
        stackSize = Mth.clamp(stackSize + scrollY, 1, selectedStack.getCount());
        lastStackSize = stackSize;
        if (countbar != null) {
            countbar.setSliderValue(stackSize, false);
        }
    }

    private void scroll(int direction) {
        sendButton(direction > 0 ? 0 : 1);
    }

    private void sendButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void onSearchTextChanged(String text) {
        PacketHandler.sendToServer(new PacketMiscStringToServer(0, text));
    }

    private void requestItems() {
        if (selectedSlot < 0 || selectedStack.isEmpty()) {
            return;
        }
        ItemStack request = selectedStack.copy();
        request.setCount(1);
        PacketHandler.sendToServer(new PacketLogisticsRequestToServer(
                menu.getTargetPos(),
                menu.getTargetSide(),
                request,
                stackSize
        ));
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CLACK.get(), 1.0f));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (searchField != null) {
            searchField.tick();
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime > lastUpdateTime) {
            lastUpdateTime = currentTime + 1000L;
            sendButton(22);
        }

        int serverStart = menu.getStart();
        if (serverStart != lastScrollPos) {
            lastScrollPos = serverStart;
            if (scrollbar != null) {
                scrollbar.setSliderValue(serverStart, false);
            }
        }

        if (menu.getEnd() != lastSliderMax) {
            rebuildScrollbars();
        }

        validateSelection();
        updateControlVisibility();
    }

    private void validateSelection() {
        if (selectedSlot < 0) {
            return;
        }
        Slot slot = selectedSlot < menu.slots.size() ? menu.getSlot(selectedSlot) : null;
        if (slot == null || !slot.hasItem()) {
            selectedSlot = -1;
            selectedStack = ItemStack.EMPTY;
            return;
        }
        if (!ItemStack.isSameItemSameComponents(selectedStack, slot.getItem())) {
            selectedSlot = -1;
            for (int i = 0; i < LogisticsMenu.DISPLAY_SLOTS; i++) {
                Slot candidate = menu.getSlot(i);
                if (candidate != null && ItemStack.isSameItemSameComponents(selectedStack, candidate.getItem())) {
                    selectedSlot = i;
                    selectedStack = candidate.getItem().copy();
                    break;
                }
            }
            if (selectedSlot < 0) {
                selectedStack = ItemStack.EMPTY;
            }
        } else {
            selectedStack = slot.getItem().copy();
            stackSize = Mth.clamp(stackSize, 1, Math.max(1, selectedStack.getCount()));
        }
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
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (selectedSlot >= 0 && selectedSlot < LogisticsMenu.DISPLAY_SLOTS) {
            int selX = selectedSlot % 9;
            int selY = selectedSlot / 9;
            graphics.blit(TEXTURE, leftPos + 17 + selX * 19, topPos + 17 + selY * 19, 222, 46, 20, 20);
        }

        if (selectedSlot >= 0 && !selectedStack.isEmpty()) {
            String sizeText = String.valueOf(stackSize);
            graphics.drawString(font, sizeText, leftPos + 83 - font.width(sizeText) / 2, topPos + 196, 0x333333, false);
        }

        if (searchField != null && !searchField.isFocused() && searchField.getValue().isEmpty()) {
            graphics.drawString(font, Component.translatable("tc.logistics.search"),
                    leftPos + 146, topPos + 197, 0x222222, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Logistics GUI has no inventory labels.
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Slot slot = findSlot(mouseX, mouseY);
        if (slot != null && slot.index < LogisticsMenu.DISPLAY_SLOTS && slot.hasItem()) {
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CLACK.get(), 0.66f));
            }
            selectedSlot = slot.index;
            selectedStack = slot.getItem().copy();
            stackSize = 1;
            lastStackSize = 1;
            rebuildScrollbars();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private Slot findSlot(double mouseX, double mouseY) {
        for (int i = 0; i < LogisticsMenu.DISPLAY_SLOTS; i++) {
            Slot slot = menu.getSlot(i);
            if (isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                return slot;
            }
        }
        return null;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY < 0) {
            scroll(1);
        } else if (scrollY > 0) {
            scroll(-1);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchField != null && searchField.isFocused()) {
            if (searchField.keyPressed(keyCode, scanCode, modifiers) || searchField.canConsumeInput()) {
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected boolean checkHotbarKeyPressed(int keyCode, int scanCode) {
        return searchField != null && searchField.isFocused() ? false : super.checkHotbarKeyPressed(keyCode, scanCode);
    }
}
