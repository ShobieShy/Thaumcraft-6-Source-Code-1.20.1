package thaumcraft.api.crafting;

import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * Interface for the arcane workbench inventory.
 * Used as the container type for IArcaneRecipe.
 */
public interface IArcaneWorkbench extends Container, RecipeInput {
    @Override
    default int size() {
        return getContainerSize();
    }

    @Override
    default boolean isEmpty() {
        for (int i = 0; i < getContainerSize(); i++) {
            if (!getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }
    // Marker interface for arcane workbench containers
}
