package thaumcraft.common.lib.events;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Posts {@link PlayerEvent.ItemCraftedEvent} without a real crafting container.
 * Forge 1.20.1 rejects a null container, which previously crashed Salis Mundus
 * multiblock formation and several other Thaumcraft crafting paths.
 */
public final class CraftingEventHelper {

    private CraftingEventHelper() {
    }

    public static void fireItemCrafted(Player player, ItemStack crafted) {
        if (player == null) {
            return;
        }
        ItemStack result = crafted == null ? ItemStack.EMPTY : crafted;
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player, result, new SimpleContainer(1)));
    }
}
