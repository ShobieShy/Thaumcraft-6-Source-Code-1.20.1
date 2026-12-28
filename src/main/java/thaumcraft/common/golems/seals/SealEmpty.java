package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftInvHelper;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.InventoryUtils;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Random;

/**
 * SealEmpty - Makes golems extract matching items from an inventory.
 */
public class SealEmpty extends SealFiltered {

    private int delay;
    private int filterInc = 0;
    private final HashMap<Integer, ItemStack> cache = new HashMap<>();
    private final ResourceLocation icon;
    protected ISealConfigToggles.SealToggle[] props;

    public SealEmpty() {
        delay = new Random(System.nanoTime()).nextInt(30);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_empty");
        props = new ISealConfigToggles.SealToggle[] {
            new ISealConfigToggles.SealToggle(true, "pmeta", "golem.prop.meta"),
            new ISealConfigToggles.SealToggle(true, "pnbt", "golem.prop.nbt"),
            new ISealConfigToggles.SealToggle(false, "pore", "golem.prop.ore"),
            new ISealConfigToggles.SealToggle(false, "pmod", "golem.prop.mod"),
            new ISealConfigToggles.SealToggle(false, "pcycle", "golem.prop.cycle"),
            new ISealConfigToggles.SealToggle(false, "pleave", "golem.prop.leave")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:empty";
    }

    protected ThaumcraftInvHelper.InvFilter invFilter() {
        return SealItemMatching.invFilter(props[0].getValue(), props[1].getValue(), props[2].getValue(), props[3].getValue());
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay % 100 == 0) {
            Iterator<Integer> iterator = cache.keySet().iterator();
            while (iterator.hasNext()) {
                Task task = TaskHandler.getTask(level.dimension(), iterator.next());
                if (task == null) {
                    iterator.remove();
                }
            }
        }

        if (delay++ % 20 != 0) {
            return;
        }

        IItemHandler handler = ThaumcraftInvHelper.getItemHandlerAt(level, seal.getSealPos().pos, seal.getSealPos().face);
        if (handler == null) {
            return;
        }
        ItemStack stack = InventoryUtils.findFirstMatchFromFilter(
                getInv(filterInc), isBlacklist(), handler, seal.getSealPos().face, invFilter(), props[5].getValue());
        if (stack != null && !stack.isEmpty()) {
            Task task = new Task(seal.getSealPos(), seal.getSealPos().pos);
            task.setPriority(seal.getPriority());
            task.setLifespan((short) 5);
            TaskHandler.addTask(level.dimension(), task);
            cache.put(task.getId(), stack);
        }
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        ItemStack stack = cache.get(task.getId());
        IItemHandler handler = ThaumcraftInvHelper.getItemHandlerAt(level, task.getSealPos().pos, task.getSealPos().face);
        int available = stack == null || stack.isEmpty() ? 0
                : ThaumcraftInvHelper.countTotalItemsIn(handler, stack, invFilter());
        if (stack != null && !stack.isEmpty() && props[5].getValue() && available <= stack.getCount()) {
            stack = stack.copy();
            stack.setCount(Math.max(0, available - 1));
        }
        if (stack != null && !stack.isEmpty()) {
            int limit = golem.canCarryAmount(stack);
            if (limit > 0) {
                ItemStack extracted = InventoryUtils.removeStackFrom(level, task.getSealPos().pos, task.getSealPos().face,
                        InventoryUtils.copyLimitedStack(stack, limit), invFilter(), false);
                ItemStack leftover = golem.holdItem(extracted);
                if (!leftover.isEmpty()) {
                    InventoryUtils.ejectStackAt(level, task.getSealPos().pos.relative(task.getSealPos().face),
                            task.getSealPos().face.getOpposite(), leftover);
                }
                ((Entity) golem).playSound(SoundEvents.ITEM_PICKUP, 0.125f,
                        ((level.random.nextFloat() - level.random.nextFloat()) * 0.7f + 1.0f) * 2.0f);
                golem.swingArm();
            }
        }
        cache.remove(task.getId());
        filterInc++;
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        ItemStack stack = cache.get(task.getId());
        return stack != null && !stack.isEmpty() && golem.canCarry(stack, true);
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return ThaumcraftInvHelper.getItemHandlerAt(level, pos, side) != null;
    }

    public NonNullList<ItemStack> getInv(int cycleIndex) {
        return super.getInv();
    }

    @Override
    public ResourceLocation getSealIcon() {
        return icon;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] { 1, 0, 4 };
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
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
    }

    @Override
    public void onTaskSuspension(Level level, Task task) {
        cache.remove(task.getId());
    }

    @Override
    public void onRemoval(Level level, BlockPos pos, Direction side) {
    }
}
