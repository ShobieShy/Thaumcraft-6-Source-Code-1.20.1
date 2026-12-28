package thaumcraft.common.lib.crafting;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModRecipeSerializers;

import java.util.HashSet;
import java.util.Set;

/**
 * Survival Salis Mundus recipe: bowl + flint + redstone + 3 vis crystals of distinct aspects.
 * Bowl and flint are returned, matching original TC6 {@code RecipeMagicDust}.
 */
public class RecipeMagicDust extends CustomRecipe {

    public static final SimpleCraftingRecipeSerializer<RecipeMagicDust> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(RecipeMagicDust::new);

    public RecipeMagicDust(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        boolean bowl = false;
        boolean flint = false;
        boolean redstone = false;
        Set<String> crystals = new HashSet<>();

        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }

            if (stack.is(Items.BOWL)) {
                if (bowl) {
                    return false;
                }
                bowl = true;
            } else if (stack.is(Items.FLINT)) {
                if (flint) {
                    return false;
                }
                flint = true;
            } else if (stack.is(Items.REDSTONE)) {
                if (redstone) {
                    return false;
                }
                redstone = true;
            } else {
                Aspect aspect = ThaumcraftApiHelper.getCrystalAspect(stack);
                if (aspect == null || crystals.size() >= 3 || !crystals.add(aspect.getTag())) {
                    return false;
                }
            }
        }

        return bowl && flint && redstone && crystals.size() == 3;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        return new ItemStack(ModItems.SALIS_MUNDUS.get());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 6;
    }

    @Override
    public ItemStack getResultItem(net.minecraft.core.HolderLookup.Provider registryAccess) {
        return new ItemStack(ModItems.SALIS_MUNDUS.get());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < remaining.size(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && (stack.is(Items.BOWL) || stack.is(Items.FLINT))) {
                remaining.set(i, stack.copyWithCount(1));
            } else if (stack.hasCraftingRemainingItem()) {
                remaining.set(i, stack.getCraftingRemainingItem());
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SALIS_MUNDUS.get();
    }
}
