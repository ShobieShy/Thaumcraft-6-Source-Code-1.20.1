package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.init.ModBlockEntities;

/**
 * Filtered tube - only allows one aspect type to pass through.
 * The filter is set by applying a phial or crystal essence.
 */
public class TileTubeFilter extends TileTube implements IAspectContainer {

    public Aspect aspectFilter = null;

    public TileTubeFilter(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public TileTubeFilter(BlockPos pos, BlockState state) {
        this(ModBlockEntities.TUBE_FILTER.get(), pos, state);
    }

    // ==================== NBT ====================

    @Override
    protected void writeSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeSyncNBT(tag, registries);
        if (aspectFilter != null) {
            tag.putString("AspectFilter", aspectFilter.getTag());
        }
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.readSyncNBT(tag, registries);
        aspectFilter = Aspect.getAspect(tag.getString("AspectFilter"));
    }

    // ==================== Suction Override ====================

    @Override
    protected void calculateSuction(Aspect filter, boolean restrict, boolean directional) {
        super.calculateSuction(aspectFilter, restrict, directional);
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, Direction face) {
        if (aspectFilter != null && aspect != aspectFilter) {
            return 0;
        }
        return super.addEssentia(aspect, amount, face);
    }

    @Override
    public Aspect getSuctionType(Direction face) {
        return aspectFilter != null ? aspectFilter : super.getSuctionType(face);
    }

    // ==================== IAspectContainer ====================
    // The container interface is used for setting the filter via phials

    @Override
    public AspectList getAspects() {
        if (aspectFilter != null) {
            return new AspectList().add(aspectFilter, -1);
        }
        return null;
    }

    @Override
    public void setAspects(AspectList aspects) {
        // Not used
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return false;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        return 0;
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amount) {
        return false;
    }

    @Override
    public boolean takeFromContainer(AspectList list) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return false;
    }

    @Override
    public boolean doesContainerContain(AspectList list) {
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return 0;
    }

    // ==================== Filter Management ====================

    public void setFilter(Aspect aspect) {
        this.aspectFilter = aspect;
        markDirtyAndSync();
    }

    public Aspect getFilter() {
        return aspectFilter;
    }

    public void clearFilter() {
        this.aspectFilter = null;
        markDirtyAndSync();
    }
}
