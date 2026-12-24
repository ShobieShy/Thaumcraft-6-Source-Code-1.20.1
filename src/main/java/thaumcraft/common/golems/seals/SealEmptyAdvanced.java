package thaumcraft.common.golems.seals;

import net.minecraft.resources.ResourceLocation;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;

/**
 * SealEmptyAdvanced - Advanced version of the Empty seal.
 *
 * Extends the basic empty seal with:
 * - 9-slot filter (vs 1-slot)
 * - Requires SMART trait
 *
 * Ported from 1.12.2.
 */
public class SealEmptyAdvanced extends SealEmpty implements ISealConfigToggles {

    private final ResourceLocation iconAdvanced;

    public SealEmptyAdvanced() {
        super();
        iconAdvanced = new ResourceLocation(Thaumcraft.MODID, "items/seals/seal_empty_advanced");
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
    public int[] getGuiCategories() {
        return new int[] { 1, 3, 0, 4 };
    }

    @Override
    public SealToggle[] getToggles() {
        return props;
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
