package thaumcraft.common.golems.seals;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;

import java.util.ArrayList;

/**
 * Advanced empty seal with a 9-slot filter, cycle, and leave-one options.
 */
public class SealEmptyAdvanced extends SealEmpty implements ISealConfigToggles {

    private final ResourceLocation iconAdvanced;

    public SealEmptyAdvanced() {
        super();
        iconAdvanced = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_empty_advanced");
    }

    @Override
    public String getKey() {
        return "thaumcraft:empty_advanced";
    }

    @Override
    public int getFilterSize() {
        return 9;
    }

    @Override
    public ResourceLocation getSealIcon() {
        return iconAdvanced;
    }

    @Override
    public NonNullList<ItemStack> getInv(int cycleIndex) {
        if (props[4].getValue() && !isBlacklist()) {
            ArrayList<ItemStack> filled = new ArrayList<>();
            for (ItemStack stack : super.getInv()) {
                if (stack != null && !stack.isEmpty()) {
                    filled.add(stack);
                }
            }
            if (!filled.isEmpty()) {
                int index = Math.abs(cycleIndex % filled.size());
                return NonNullList.withSize(1, filled.get(index));
            }
        }
        return super.getInv();
    }

    @Override
    public SealToggle[] getToggles() {
        return props;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] { 1, 3, 0, 4 };
    }

    @Override
    public void setToggle(int index, boolean value) {
        if (index >= 0 && index < props.length) {
            props[index].setValue(value);
        }
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.SMART };
    }
}
