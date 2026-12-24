package thaumcraft.api.casters;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import thaumcraft.api.aspects.Aspect;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for focus modifiers that split the spell into multiple targets.
 * Examples: Fork (multiple projectiles), Scatter (cone of targets)
 */
public abstract class FocusModSplit extends FocusMod {
    
    /** Child packages for each split path */
    private List<FocusPackage> splitPackages = new ArrayList<>();
    
    /**
     * Get the number of splits this modifier creates.
     */
    public abstract int getSplitCount();
    
    /**
     * Get the angle between split trajectories (in degrees).
     */
    public float getSplitAngle() {
        return 15.0f;
    }
    
    /**
     * Get the split packages (child focus packages for each trajectory).
     */
    public List<FocusPackage> getSplitPackages() {
        return splitPackages;
    }
    
    /**
     * Set the split packages.
     */
    public void setSplitPackages(List<FocusPackage> packages) {
        this.splitPackages = packages;
    }

    public void deserialize(CompoundTag nbt) {
        ListTag nodeList = nbt.getList("packages", Tag.TAG_COMPOUND);
        splitPackages.clear();
        for (int x = 0; x < nodeList.size(); x++) {
            CompoundTag nodeNbt = nodeList.getCompound(x);
            FocusPackage fp = new FocusPackage();
            fp.deserialize(nodeNbt);
            splitPackages.add(fp);
        }
    }

    public CompoundTag serialize() {
        CompoundTag nbt = new CompoundTag();
        ListTag nodeList = new ListTag();
        for (FocusPackage node : splitPackages) {
            nodeList.add(node.serialize());
        }
        nbt.put("packages", nodeList);
        return nbt;
    }

    @Override
    public float getPowerMultiplier() {
        return 0.75f;
    }
    
    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] { EnumSupplyType.TRAJECTORY };
    }
    
    @Override
    public Aspect getAspect() {
        return Aspect.ENTROPY; // Split modifiers typically use entropy
    }
}
