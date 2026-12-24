package thaumcraft.common.items.baubles;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Common bauble contract used by Thaumcraft jewelry.
 * <p>
 * Item classes implement this interface instead of Curios {@code ICurioItem} so they
 * remain loadable when Curios is absent. The core stream wires Curios by registering
 * {@link BaubleCurios} implementations, which call {@link #onWornTick} every tick
 * while the stack is equipped.
 */
public interface IBaubleItem {

    /**
     * Curios slot identifier this bauble belongs in.
     * Matches original Baubles types: {@code necklace} (amulet), {@code ring},
     * {@code charm}, {@code head}.
     */
    String getBaubleSlot();

    /**
     * Called every tick while the bauble is worn (Curios) or, as a fallback,
     * while it is in the player's inventory.
     */
    default void onWornTick(ItemStack stack, LivingEntity entity) {
    }
}
