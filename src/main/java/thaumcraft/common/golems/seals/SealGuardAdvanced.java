package thaumcraft.common.golems.seals;

import net.minecraft.resources.ResourceLocation;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;

/**
 * SealGuardAdvanced - Advanced version of the Guard seal.
 *
 * Extends the basic guard seal with:
 * - Target selection toggles
 * - Requires FIGHTER and SMART traits
 *
 * Ported from 1.12.2.
 */
public class SealGuardAdvanced extends SealGuard implements ISealConfigToggles {

    private final ResourceLocation iconAdvanced;

    public SealGuardAdvanced() {
        super();
        iconAdvanced = new ResourceLocation(Thaumcraft.MODID, "items/seals/seal_guard_advanced");
    }

    @Override
    public String getKey() {
        return "thaumcraft:guard_advanced";
    }

    @Override
    public ResourceLocation getSealIcon() {
        return iconAdvanced;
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
    public int[] getGuiCategories() {
        return new int[] { 2, 3, 0, 4 };
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.FIGHTER, EnumGolemTrait.SMART };
    }
}
