package thaumcraft.common.lib.utils;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

import java.util.ArrayList;
import java.util.List;

public final class CraftingInputs {
    private CraftingInputs() {
    }

    public static CraftingInput of(CraftingContainer container) {
        List<ItemStack> items = new ArrayList<>(container.getContainerSize());
        for (int i = 0; i < container.getContainerSize(); i++) {
            items.add(container.getItem(i));
        }
        int width = container.getWidth();
        int height = container.getHeight();
        if (width <= 0 || height <= 0) {
            width = Math.max(1, container.getContainerSize());
            height = 1;
        }
        return CraftingInput.of(width, height, items);
    }
}
