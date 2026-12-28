package thaumcraft.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigFilter;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.menu.slot.GhostSlot;
import thaumcraft.init.ModMenuTypes;

/**
 * Seal configuration menu. Filter slots stay allocated for the life of the menu
 * and are hidden when the filter category is not selected, because 1.20.1 menus
 * cannot rebuild their slot list after construction.
 */
public class SealMenu extends AbstractContainerMenu {

    public static final int MAX_FILTER_SLOTS = 9;
    public static final int FILTER_SLOT_START = 0;
    public static final int PLAYER_INV_START = MAX_FILTER_SLOTS;

    private static final int DATA_PRIORITY = 0;
    private static final int DATA_AREA_X = 1;
    private static final int DATA_AREA_Y = 2;
    private static final int DATA_AREA_Z = 3;
    private static final int DATA_COLOR = 4;
    private static final int DATA_LOCKED = 5;
    private static final int DATA_REDSTONE = 6;
    private static final int DATA_BLACKLIST = 7;
    private static final int DATA_CATEGORY = 8;
    private static final int DATA_FILTER_SIZE = 9;
    private static final int DATA_STACK_LIMITERS = 10;
    private static final int DATA_SEAL_PRESENT = 11;
    private static final int DATA_FILTER_SIZE_START = 12;
    private static final int DATA_COUNT = DATA_FILTER_SIZE_START + MAX_FILTER_SLOTS;

    private ISealEntity seal;
    private final SealPos sealPos;
    private final Player player;
    private final ContainerData data;
    private final FilterContainer filterContainer;
    private int currentCategory;
    private int[] availableCategories;

    public SealMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, readSealFromBuffer(playerInventory.player, extraData));
    }

    public SealMenu(int containerId, Inventory playerInventory, ISealEntity seal) {
        super(ModMenuTypes.SEAL.get(), containerId);
        this.player = playerInventory.player;
        this.seal = seal != null ? seal : createDummySeal(playerInventory.player, new SealPos(playerInventory.player.blockPosition(), Direction.UP));
        this.sealPos = this.seal.getSealPos() != null
                ? this.seal.getSealPos()
                : new SealPos(playerInventory.player.blockPosition(), Direction.UP);

        this.data = new SimpleContainerData(DATA_COUNT);
        this.data.set(DATA_SEAL_PRESENT, 1);
        addDataSlots(this.data);

        resolveSeal();
        this.availableCategories = readCategories();
        this.currentCategory = availableCategories.length > 0 ? availableCategories[0] : ISealGui.CAT_PRIORITY;
        this.data.set(DATA_CATEGORY, currentCategory);

        this.filterContainer = new FilterContainer();
        addFilterSlots();
        addPlayerInventory(playerInventory);
        syncDataFromSeal();
    }

    private static ISealEntity readSealFromBuffer(Player player, FriendlyByteBuf buffer) {
        BlockPos pos = player.blockPosition();
        Direction face = Direction.UP;
        if (buffer != null && buffer.isReadable()) {
            pos = buffer.readBlockPos();
            if (buffer.isReadable()) {
                int ordinal = buffer.readByte();
                Direction[] directions = Direction.values();
                if (ordinal >= 0 && ordinal < directions.length) {
                    face = directions[ordinal];
                }
            }
        }

        SealPos sealPos = new SealPos(pos, face);
        ISealEntity found = SealHandler.getSealEntity(player.level().dimension(), sealPos);
        if (found != null) {
            return found;
        }

        Thaumcraft.LOGGER.debug("Seal not yet present for menu at {}, face {}", pos, face);
        return createDummySeal(player, sealPos);
    }

    private static ISealEntity createDummySeal(Player player, SealPos sealPos) {
        return new SealEntity(player.level(), sealPos, null);
    }

    private void resolveSeal() {
        ISealEntity found = SealHandler.getSealEntity(player.level().dimension(), sealPos);
        if (found != null) {
            this.seal = found;
            this.availableCategories = readCategories();
        }
    }

    private int[] readCategories() {
        if (seal.getSeal() instanceof ISealGui sealGui) {
            int[] categories = sealGui.getGuiCategories();
            if (categories != null && categories.length > 0) {
                return categories;
            }
        }
        return new int[] { ISealGui.CAT_PRIORITY };
    }

    private void addFilterSlots() {
        int filterSize = getFilterSize();
        int layoutSize = filterSize > 0 ? filterSize : MAX_FILTER_SLOTS;
        int sx = 16 + (layoutSize - 1) % 3 * 12;
        int sy = 16 + (layoutSize - 1) / 3 * 12;
        int middleX = 88;
        int middleY = 72;

        for (int i = 0; i < MAX_FILTER_SLOTS; i++) {
            int x;
            int y;
            if (i < layoutSize) {
                int col = i % 3;
                int row = i / 3;
                x = middleX + col * 24 - sx + 8;
                y = middleY + row * 24 - sy + 8;
            } else {
                x = -1000;
                y = -1000;
            }
            addSlot(new SealFilterSlot(filterContainer, i, x, y));
        }
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 150 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 208));
        }
    }

    private ISealConfigFilter getFilter() {
        return seal.getSeal() instanceof ISealConfigFilter filter ? filter : null;
    }

    private void syncDataFromSeal() {
        data.set(DATA_PRIORITY, seal.getPriority());
        BlockPos area = seal.getArea() != null ? seal.getArea() : new BlockPos(1, 1, 1);
        data.set(DATA_AREA_X, area.getX());
        data.set(DATA_AREA_Y, area.getY());
        data.set(DATA_AREA_Z, area.getZ());
        data.set(DATA_COLOR, seal.getColor());
        data.set(DATA_LOCKED, seal.isLocked() ? 1 : 0);
        data.set(DATA_REDSTONE, seal.isRedstoneSensitive() ? 1 : 0);
        data.set(DATA_CATEGORY, currentCategory);
        if (!player.level().isClientSide) {
            data.set(DATA_SEAL_PRESENT, SealHandler.getSealEntity(player.level().dimension(), sealPos) != null ? 1 : 0);
        }

        ISealConfigFilter filter = getFilter();
        if (filter != null) {
            data.set(DATA_BLACKLIST, filter.isBlacklist() ? 1 : 0);
            data.set(DATA_FILTER_SIZE, filter.getFilterSize());
            data.set(DATA_STACK_LIMITERS, filter.hasStacksizeLimiters() ? 1 : 0);
            for (int i = 0; i < MAX_FILTER_SLOTS; i++) {
                int size = i < filter.getFilterSize() ? filter.getFilterSlotSize(i) : 0;
                data.set(DATA_FILTER_SIZE_START + i, size);
            }
        } else {
            data.set(DATA_BLACKLIST, 0);
            data.set(DATA_FILTER_SIZE, 0);
            data.set(DATA_STACK_LIMITERS, 0);
            for (int i = 0; i < MAX_FILTER_SLOTS; i++) {
                data.set(DATA_FILTER_SIZE_START + i, 0);
            }
        }
    }

    private void applyDataToClientSeal() {
        if (!player.level().isClientSide) {
            return;
        }
        seal.setPriority((byte) data.get(DATA_PRIORITY));
        seal.setArea(new BlockPos(data.get(DATA_AREA_X), data.get(DATA_AREA_Y), data.get(DATA_AREA_Z)));
        seal.setColor((byte) data.get(DATA_COLOR));
        seal.setLocked(data.get(DATA_LOCKED) != 0);
        seal.setRedstoneSensitive(data.get(DATA_REDSTONE) != 0);
        currentCategory = data.get(DATA_CATEGORY);

        ISealConfigFilter filter = getFilter();
        if (filter != null) {
            filter.setBlacklist(data.get(DATA_BLACKLIST) != 0);
            for (int i = 0; i < filter.getFilterSize() && i < MAX_FILTER_SLOTS; i++) {
                filter.setFilterSlotSize(i, data.get(DATA_FILTER_SIZE_START + i));
            }
        }
    }

    @Override
    public void setData(int id, int value) {
        super.setData(id, value);
        applyDataToClientSeal();
    }

    @Override
    public boolean stillValid(Player player) {
        resolveSeal();
        BlockPos pos = sealPos.pos;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
            return false;
        }
        boolean present = SealHandler.getSealEntity(player.level().dimension(), sealPos) != null;
        if (!player.level().isClientSide) {
            return present;
        }
        return present || data.get(DATA_SEAL_PRESENT) != 0;
    }

    @Override
    public void broadcastChanges() {
        resolveSeal();
        if (!player.level().isClientSide) {
            syncDataFromSeal();
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        boolean handled = handleButton(buttonId);
        if (handled) {
            syncSeal();
            syncDataFromSeal();
        }
        return handled;
    }

    private boolean handleButton(int buttonId) {
        if (buttonId >= 0 && buttonId < availableCategories.length) {
            currentCategory = availableCategories[buttonId];
            return true;
        }

        if (currentCategory == ISealGui.CAT_TOGGLES && seal.getSeal() instanceof ISealConfigToggles toggles) {
            ISealConfigToggles.SealToggle[] sealToggles = toggles.getToggles();
            if (sealToggles != null) {
                if (buttonId >= 30 && buttonId < 30 + sealToggles.length) {
                    toggles.setToggle(buttonId - 30, true);
                    return true;
                }
                if (buttonId >= 60 && buttonId < 60 + sealToggles.length) {
                    toggles.setToggle(buttonId - 60, false);
                    return true;
                }
            }
        }

        if (buttonId == 25 || buttonId == 26) {
            if (isOwner(player)) {
                seal.setLocked(buttonId == 25);
            }
            return true;
        }
        if (buttonId == 27 || buttonId == 28) {
            if (isOwner(player)) {
                seal.setRedstoneSensitive(buttonId == 27);
            }
            return true;
        }

        ISealConfigFilter filter = getFilter();
        if (filter != null && (buttonId == 20 || buttonId == 21)) {
            filter.setBlacklist(buttonId == 20);
            return true;
        }

        if (buttonId == 80 && seal.getPriority() > -5) {
            seal.setPriority((byte) (seal.getPriority() - 1));
            return true;
        }
        if (buttonId == 81 && seal.getPriority() < 5) {
            seal.setPriority((byte) (seal.getPriority() + 1));
            return true;
        }
        if (buttonId == 82 && seal.getColor() > 0) {
            seal.setColor((byte) (seal.getColor() - 1));
            return true;
        }
        if (buttonId == 83 && seal.getColor() < 16) {
            seal.setColor((byte) (seal.getColor() + 1));
            return true;
        }

        if (seal.getSeal() instanceof ISealConfigArea) {
            BlockPos area = seal.getArea();
            switch (buttonId) {
                case 90 -> {
                    if (area.getY() > 1) {
                        seal.setArea(area.offset(0, -1, 0));
                    }
                    return true;
                }
                case 91 -> {
                    if (area.getY() < 8) {
                        seal.setArea(area.offset(0, 1, 0));
                    }
                    return true;
                }
                case 92 -> {
                    if (area.getX() > 1) {
                        seal.setArea(area.offset(-1, 0, 0));
                    }
                    return true;
                }
                case 93 -> {
                    if (area.getX() < 8) {
                        seal.setArea(area.offset(1, 0, 0));
                    }
                    return true;
                }
                case 94 -> {
                    if (area.getZ() > 1) {
                        seal.setArea(area.offset(0, 0, -1));
                    }
                    return true;
                }
                case 95 -> {
                    if (area.getZ() < 8) {
                        seal.setArea(area.offset(0, 0, 1));
                    }
                    return true;
                }
                default -> {
                }
            }
        }

        return false;
    }

    public boolean isOwner(Player player) {
        return player != null && seal.getOwner() != null && seal.getOwner().equals(player.getUUID().toString());
    }

    private void syncSeal() {
        if (player != null && !player.level().isClientSide) {
            seal.syncToClient(player.level());
            SealHandler.markChunkAsDirty(player.level().dimension(), sealPos.pos);
        }
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !(slot instanceof GhostSlot) && super.canDragTo(slot);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= FILTER_SLOT_START && slotId < PLAYER_INV_START) {
            Slot slot = slots.get(slotId);
            if (slot instanceof GhostSlot ghostSlot && ghostSlot.isActive()) {
                handleGhostSlotClick(ghostSlot, button, clickType, player);
                syncSeal();
                syncDataFromSeal();
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    private void handleGhostSlotClick(GhostSlot slot, int button, ClickType clickType, Player player) {
        ISealConfigFilter filter = getFilter();
        if (filter == null) {
            return;
        }

        int index = slot.getContainerSlot();
        if (index < 0 || index >= filter.getFilterSize()) {
            return;
        }

        ItemStack carried = getCarried();
        boolean limiters = filter.hasStacksizeLimiters();
        int step = clickType == ClickType.QUICK_MOVE ? 10 : 1;

        if (button == 1) {
            if (!limiters) {
                slot.clearGhost();
                filter.setFilterSlot(index, ItemStack.EMPTY);
                filter.setFilterSlotSize(index, 0);
            } else if (carried.isEmpty()) {
                if (slot.hasItem()) {
                    filter.setFilterSlotSize(index, filter.getFilterSlotSize(index) - step);
                    if (filter.getFilterSlotSize(index) < 0) {
                        slot.clearGhost();
                        filter.setFilterSlot(index, ItemStack.EMPTY);
                        filter.setFilterSlotSize(index, 0);
                    }
                }
            } else if (slot.hasItem() && ItemStack.isSameItemSameComponents(carried, slot.getItem())) {
                filter.setFilterSlotSize(index, filter.getFilterSlotSize(index) - carried.getCount());
                if (filter.getFilterSlotSize(index) < 0) {
                    slot.clearGhost();
                    filter.setFilterSlot(index, ItemStack.EMPTY);
                    filter.setFilterSlotSize(index, 0);
                }
            }
        } else if (carried.isEmpty()) {
            if (limiters && slot.hasItem()) {
                filter.setFilterSlotSize(index, filter.getFilterSlotSize(index) + step);
            } else if (!limiters && slot.hasItem()) {
                slot.clearGhost();
                filter.setFilterSlot(index, ItemStack.EMPTY);
                filter.setFilterSlotSize(index, 0);
            }
        } else {
            ItemStack copy = carried.copy();
            int carriedCount = copy.getCount();
            copy.setCount(1);
            if (!limiters) {
                filter.setFilterSlotSize(index, 0);
            } else if (slot.hasItem() && ItemStack.isSameItemSameComponents(copy, slot.getItem())) {
                filter.setFilterSlotSize(index, filter.getFilterSlotSize(index) + carriedCount);
            } else {
                filter.setFilterSlotSize(index, 0);
            }
            slot.setGhostItem(copy);
            filter.setFilterSlot(index, copy);
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        syncSeal();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public ISealEntity getSeal() {
        resolveSeal();
        return seal;
    }

    public SealPos getSealPos() {
        return sealPos;
    }

    public int getCurrentCategory() {
        return player.level().isClientSide ? data.get(DATA_CATEGORY) : currentCategory;
    }

    public int[] getAvailableCategories() {
        resolveSeal();
        return availableCategories;
    }

    public int getPriority() {
        return data.get(DATA_PRIORITY);
    }

    public BlockPos getArea() {
        return new BlockPos(data.get(DATA_AREA_X), data.get(DATA_AREA_Y), data.get(DATA_AREA_Z));
    }

    public int getColor() {
        return data.get(DATA_COLOR);
    }

    public boolean isLocked() {
        return data.get(DATA_LOCKED) != 0;
    }

    public boolean isRedstoneSensitive() {
        return data.get(DATA_REDSTONE) != 0;
    }

    public boolean isBlacklist() {
        return data.get(DATA_BLACKLIST) != 0;
    }

    public int getFilterSize() {
        int synced = data.get(DATA_FILTER_SIZE);
        if (synced > 0) {
            return synced;
        }
        ISealConfigFilter filter = getFilter();
        return filter != null ? filter.getFilterSize() : 0;
    }

    public boolean hasStacksizeLimiters() {
        return data.get(DATA_STACK_LIMITERS) != 0;
    }

    public int getFilterSlotSize(int index) {
        if (index < 0 || index >= MAX_FILTER_SLOTS) {
            return 0;
        }
        return data.get(DATA_FILTER_SIZE_START + index);
    }

    private class SealFilterSlot extends GhostSlot {
        SealFilterSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, 1);
        }

        @Override
        public boolean isActive() {
            return getCurrentCategory() == ISealGui.CAT_FILTER && getContainerSlot() < getFilterSize();
        }
    }

    /**
     * Live view of the seal filter inventory so ghost slot sync always matches the seal.
     */
    private class FilterContainer extends SimpleContainer {
        FilterContainer() {
            super(MAX_FILTER_SLOTS);
        }

        @Override
        public ItemStack getItem(int slot) {
            ISealConfigFilter filter = getFilter();
            if (filter != null && slot >= 0 && slot < filter.getFilterSize()) {
                ItemStack stack = filter.getFilterSlot(slot);
                return stack == null ? ItemStack.EMPTY : stack;
            }
            return super.getItem(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            ItemStack stored = stack == null ? ItemStack.EMPTY : stack.copy();
            if (!stored.isEmpty()) {
                stored.setCount(1);
            }
            super.setItem(slot, stored);
            ISealConfigFilter filter = getFilter();
            if (filter != null && slot >= 0 && slot < filter.getFilterSize()) {
                filter.setFilterSlot(slot, stored);
            }
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack previous = getItem(slot).copy();
            setItem(slot, ItemStack.EMPTY);
            return previous;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return removeItem(slot, 1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }
    }
}
