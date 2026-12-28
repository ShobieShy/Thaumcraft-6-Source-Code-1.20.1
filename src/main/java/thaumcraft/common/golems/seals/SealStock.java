package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftInvHelper;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;

import java.util.Random;

/**
 * SealStock - Requests items to keep an inventory stocked.
 * Tag matching replaces the 1.12 ore dictionary.
 */
public class SealStock extends SealFiltered implements ISealConfigToggles {

    private int delay;
    private final ResourceLocation icon;
    protected SealToggle[] props;

    public SealStock() {
        delay = new Random(System.nanoTime()).nextInt(50);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_stock");
        props = new SealToggle[] {
            new SealToggle(true, "pmeta", "golem.prop.meta"),
            new SealToggle(true, "pnbt", "golem.prop.nbt"),
            new SealToggle(false, "pore", "golem.prop.ore"),
            new SealToggle(false, "pmod", "golem.prop.mod")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:stock";
    }

    @Override
    public int getFilterSize() {
        return 9;
    }

    private ThaumcraftInvHelper.InvFilter invFilter() {
        return SealItemMatching.invFilter(props[0].getValue(), props[1].getValue(), props[2].getValue(), props[3].getValue());
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay++ % 20 != 0) {
            return;
        }

        IItemHandler handler = ThaumcraftInvHelper.getItemHandlerAt(level, seal.getSealPos().pos, seal.getSealPos().face);
        if (handler == null) {
            return;
        }

        for (int slot = 0; slot < 9; slot++) {
            ItemStack filterStack = getFilterSlot(slot);
            if (filterStack.isEmpty()) {
                continue;
            }
            int current = ThaumcraftInvHelper.countTotalItemsIn(handler, filterStack, invFilter());
            if (current < getFilterSlotSize(slot)) {
                ItemStack request = filterStack.copy();
                request.setCount(Math.min(request.getMaxStackSize(), getFilterSlotSize(slot) - current));
                request = ThaumcraftInvHelper.hasRoomFor(level, seal.getSealPos().pos, seal.getSealPos().face, request);
                if (!request.isEmpty()) {
                    GolemHelper.requestProvisioning(level, seal.getSealPos().pos, seal.getSealPos().face, request);
                }
            }
        }
    }

    @Override
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        return false;
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return ThaumcraftInvHelper.getItemHandlerAt(level, pos, side) != null;
    }

    @Override
    public ResourceLocation getSealIcon() {
        return icon;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] { 1, 3, 0, 4 };
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return null;
    }

    @Override
    public EnumGolemTrait[] getForbiddenTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.CLUMSY };
    }

    @Override
    public void onTaskSuspension(Level level, Task task) {
    }

    @Override
    public void onRemoval(Level level, BlockPos pos, Direction side) {
    }

    @Override
    public boolean hasStacksizeLimiters() {
        return true;
    }

    @Override
    public boolean isBlacklist() {
        return false;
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
}
