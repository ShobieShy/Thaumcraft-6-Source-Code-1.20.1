package thaumcraft.common.items.baubles;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.lib.compat.CuriosCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/**
 * Inventory and Curios scanning helpers for bauble items.
 * Curios access goes through {@link CuriosCompat} so this class never loads Curios types.
 */
public final class BaubleHelper {

    private BaubleHelper() {
    }

    /**
     * True if the player has a matching item in Curios, inventory, offhand, or armor.
     */
    public static boolean isEquippedOrCarried(Player player, Predicate<ItemStack> predicate) {
        return findFirst(player, predicate) != null;
    }

    public static boolean isEquippedOrCarried(Player player, Item item) {
        return isEquippedOrCarried(player, stack -> !stack.isEmpty() && stack.getItem() == item);
    }

    public static boolean isEquippedOrCarried(Player player, Class<? extends Item> itemClass) {
        return isEquippedOrCarried(player, stack -> !stack.isEmpty() && itemClass.isInstance(stack.getItem()));
    }

    /**
     * Find the first matching stack. Search order: Curios, main inventory, offhand, armor.
     * Returns the live stack reference so callers can shrink or mutate it.
     */
    public static ItemStack findFirst(Player player, Predicate<ItemStack> predicate) {
        if (player == null) {
            return null;
        }

        AtomicReference<ItemStack> found = new AtomicReference<>();
        CuriosCompat.forEachCuriosItem(player, stack -> {
            if (found.get() == null && predicate.test(stack)) {
                found.set(stack);
            }
        });
        if (found.get() != null) {
            return found.get();
        }

        for (ItemStack stack : player.getInventory().items) {
            if (predicate.test(stack)) {
                return stack;
            }
        }

        ItemStack offhand = player.getOffhandItem();
        if (predicate.test(offhand)) {
            return offhand;
        }

        for (ItemStack stack : player.getInventory().armor) {
            if (predicate.test(stack)) {
                return stack;
            }
        }

        return null;
    }

    /**
     * Collect live matching stacks from Curios, inventory, offhand, and armor.
     */
    public static List<ItemStack> findAll(Player player, Predicate<ItemStack> predicate) {
        List<ItemStack> result = new ArrayList<>();
        if (player == null) {
            return result;
        }

        CuriosCompat.forEachCuriosItem(player, stack -> {
            if (predicate.test(stack)) {
                result.add(stack);
            }
        });
        for (ItemStack stack : player.getInventory().items) {
            if (predicate.test(stack)) {
                result.add(stack);
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (predicate.test(offhand)) {
            result.add(offhand);
        }
        for (ItemStack stack : player.getInventory().armor) {
            if (predicate.test(stack)) {
                result.add(stack);
            }
        }
        return result;
    }

    /**
     * True if this stack is the first matching instance found on the player.
     * Used so inventory fallback ticks do not double-apply when several copies are carried.
     */
    public static boolean isFirstMatch(Player player, ItemStack stack, Predicate<ItemStack> predicate) {
        ItemStack first = findFirst(player, predicate);
        return first == stack;
    }

    /**
     * True if any Curios slot currently holds a stack matching the predicate.
     */
    public static boolean hasCuriosMatch(Player player, Predicate<ItemStack> predicate) {
        AtomicBoolean found = new AtomicBoolean(false);
        CuriosCompat.forEachCuriosItem(player, stack -> {
            if (predicate.test(stack)) {
                found.set(true);
            }
        });
        return found.get();
    }
}
