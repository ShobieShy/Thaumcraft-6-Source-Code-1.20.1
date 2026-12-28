package thaumcraft.common.golems.seals;

import net.minecraft.resources.ResourceLocation;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;

/**
 * Advanced breaker seal with a 9-slot filter and silk-touch harvesting.
 */
public class SealBreakerAdvanced extends SealBreaker {

    private final ResourceLocation iconAdvanced;
    protected SealToggle[] propsAdvanced;

    public SealBreakerAdvanced() {
        super();
        iconAdvanced = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_breaker_advanced");
        propsAdvanced = new SealToggle[] {
            new SealToggle(true, "pmeta", "golem.prop.meta"),
            new SealToggle(false, "psilk", "golem.prop.silk")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:breaker_advanced";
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
    public SealToggle[] getToggles() {
        return propsAdvanced;
    }

    @Override
    public void setToggle(int index, boolean value) {
        if (index >= 0 && index < propsAdvanced.length) {
            propsAdvanced[index].setValue(value);
        }
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.BREAKER, EnumGolemTrait.SMART };
    }

    public boolean isSilkTouch() {
        return propsAdvanced[1].getValue();
    }
}
