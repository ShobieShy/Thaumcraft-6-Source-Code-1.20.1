package thaumcraft.common.menu.slot;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * GhostSlot - A filter/display slot that never moves items into the player inventory.
 *
 * Used for:
 * - Item filters in seal configuration
 * - Logistics request display
 * - Any template slot where the stack is only a visual representation
 *
 * Items are copied in (not moved) and cannot be taken out.
 */
public class GhostSlot extends Slot {

    private final int maxStackSize;
    private boolean slotActive = true;

    public GhostSlot(Container container, int slot, int x, int y) {
        this(container, slot, x, y, Integer.MAX_VALUE);
    }

    public GhostSlot(Container container, int slot, int x, int y, int maxStackSize) {
        super(container, slot, x, y);
        this.maxStackSize = maxStackSize;
    }

    public void setSlotActive(boolean active) {
        this.slotActive = active;
    }

    @Override
    public boolean isActive() {
        return slotActive;
    }

    @Override
    public int getMaxStackSize() {
        return maxStackSize;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        // Ghost contents are assigned by the menu, never by moving player items.
        return false;
    }

    @Override
    public ItemStack remove(int amount) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean allowModification(Player player) {
        return false;
    }

    /**
     * Set the ghost item directly (copy, never consume the source stack).
     */
    public void setGhostItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            set(ItemStack.EMPTY);
            return;
        }
        ItemStack copy = stack.copy();
        if (copy.getCount() > maxStackSize) {
            copy.setCount(maxStackSize);
        }
        set(copy);
    }

    /**
     * Clear the ghost slot.
     */
    public void clearGhost() {
        set(ItemStack.EMPTY);
    }
}
