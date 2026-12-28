package thaumcraft.common.menu;

import thaumcraft.common.lib.utils.ItemStackData;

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
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.golems.seals.SealProvide;
import thaumcraft.common.menu.slot.GhostSlot;
import thaumcraft.init.ModMenuTypes;

import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Logistics request menu. Displays a 9x9 ghost grid of items available from
 * nearby owned SealProvide seals. Ghost slots never transfer items to the player.
 */
public class LogisticsMenu extends AbstractContainerMenu {

    public static final int DISPLAY_SLOTS = 81;

    private final Level level;
    private final Player player;
    private final BlockPos targetPos;
    private final Direction targetSide;
    private final Container displayContainer;
    private final ContainerData data;

    private TreeMap<String, ItemStack> items = new TreeMap<>();
    private int start = 0;
    private int end = 0;
    private int lastStart = 0;
    private int lastTotal = 0;
    private String searchText = "";

    private static final int DATA_START = 0;
    private static final int DATA_END = 1;

    public LogisticsMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory,
                extraData != null && extraData.isReadable() ? extraData.readBlockPos() : playerInventory.player.blockPosition(),
                extraData != null && extraData.isReadable() ? readSide(extraData) : Direction.UP);
    }

    public LogisticsMenu(int containerId, Inventory playerInventory, BlockPos pos, Direction side) {
        super(ModMenuTypes.LOGISTICS.get(), containerId);
        this.level = playerInventory.player.level();
        this.player = playerInventory.player;
        this.targetPos = pos;
        this.targetSide = side;

        this.displayContainer = new SimpleContainer(DISPLAY_SLOTS) {
            @Override
            public int getMaxStackSize() {
                return Integer.MAX_VALUE;
            }

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return false;
            }
        };

        this.data = new SimpleContainerData(2);
        addDataSlots(data);

        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = row * 9 + col;
                addSlot(new GhostSlot(displayContainer, slotIndex, 19 + col * 19, 19 + row * 19, Integer.MAX_VALUE));
            }
        }

        if (!level.isClientSide) {
            refreshItemList(true);
        }
    }

    private static Direction readSide(FriendlyByteBuf extraData) {
        int ordinal = extraData.readByte();
        Direction[] directions = Direction.values();
        if (ordinal >= 0 && ordinal < directions.length) {
            return directions[ordinal];
        }
        return Direction.UP;
    }

    public void refreshItemList(boolean full) {
        if (level.isClientSide) {
            return;
        }

        int newTotal = lastTotal;
        TreeMap<String, ItemStack> tempItems = new TreeMap<>();

        if (full) {
            newTotal = 0;
            CopyOnWriteArrayList<SealEntity> seals = SealHandler.getSealsInRange(level, player.blockPosition(), 32);

            for (SealEntity seal : seals) {
                if (!(seal.getSeal() instanceof SealProvide sealProvide)) {
                    continue;
                }
                if (seal.getOwner() == null || !seal.getOwner().equals(player.getUUID().toString())) {
                    continue;
                }

                IItemHandler handler = getItemHandler(level, seal.getSealPos().pos, seal.getSealPos().face);
                if (handler == null) {
                    continue;
                }

                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    ItemStack stack = handler.getStackInSlot(slot).copy();
                    if (stack.isEmpty()) {
                        continue;
                    }
                    if (!sealProvide.matchesFilters(stack)) {
                        continue;
                    }
                    if (!searchText.isEmpty()
                            && !stack.getHoverName().getString().toLowerCase().contains(searchText.toLowerCase())) {
                        continue;
                    }

                    String key = stack.getHoverName().getString()
                            + "_" + stack.getDamageValue()
                            + "_" + (ItemStackData.hasTag(stack) ? ItemStackData.getTag(stack).hashCode() : 0);

                    if (tempItems.containsKey(key)) {
                        ItemStack existing = tempItems.get(key);
                        existing.grow(stack.getCount());
                    } else {
                        tempItems.put(key, stack);
                    }
                    newTotal += stack.getCount();
                }
            }
        }

        if (lastTotal != newTotal || start != lastStart || full) {
            lastTotal = newTotal;
            if (full) {
                items = tempItems;
            }

            for (int i = 0; i < displayContainer.getContainerSize(); i++) {
                displayContainer.setItem(i, ItemStack.EMPTY);
            }

            int itemIndex = 0;
            int displayIndex = 0;
            for (String key : items.keySet()) {
                itemIndex++;
                if (itemIndex <= start * 9) {
                    continue;
                }
                displayContainer.setItem(displayIndex, items.get(key).copy());
                displayIndex++;
                if (displayIndex >= displayContainer.getContainerSize()) {
                    break;
                }
            }

            end = Math.max(0, items.size() / 9 - 8);
            if (start > end) {
                start = end;
            }
        }
    }

    private IItemHandler getItemHandler(Level level, BlockPos pos, Direction face) {
        var blockEntity = level.getBlockEntity(pos);
        if (blockEntity != null) {
            var cap = thaumcraft.common.lib.utils.CapabilityLookup.itemHandler(blockEntity, face);
            if (cap != null) {
                return cap;
            }
        }
        return null;
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        switch (buttonId) {
            case 0 -> {
                if (start < end) {
                    start++;
                    refreshItemList(false);
                }
                return true;
            }
            case 1 -> {
                if (start > 0) {
                    start--;
                    refreshItemList(false);
                }
                return true;
            }
            case 22 -> {
                refreshItemList(true);
                return true;
            }
            default -> {
                if (buttonId >= 100) {
                    int targetScroll = buttonId - 100;
                    if (targetScroll >= 0 && targetScroll <= end) {
                        start = targetScroll;
                        refreshItemList(false);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void broadcastChanges() {
        if (!level.isClientSide) {
            data.set(DATA_START, start);
            data.set(DATA_END, end);
            lastStart = start;
        }
        super.broadcastChanges();
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        // Ghost display slots never pick up, place, swap, or throw items.
        if (slotId >= 0 && slotId < DISPLAY_SLOTS) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5) <= 64.0;
    }

    public void setSearchText(String text) {
        this.searchText = text != null ? text : "";
        this.start = 0;
        refreshItemList(true);
    }

    public int getStart() {
        return data.get(DATA_START);
    }

    public int getEnd() {
        return data.get(DATA_END);
    }

    public Level getLevel() {
        return level;
    }

    public Player getPlayer() {
        return player;
    }

    public BlockPos getTargetPos() {
        return targetPos;
    }

    public Direction getTargetSide() {
        return targetSide;
    }
}
