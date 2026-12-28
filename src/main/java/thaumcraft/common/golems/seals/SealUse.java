package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.GolemInteractionHelper;
import thaumcraft.common.golems.tasks.TaskHandler;

import java.util.Random;

/**
 * SealUse - Makes golems left-click or right-click the marked block.
 */
public class SealUse extends SealFiltered implements ISealConfigToggles {

    private int delay;
    private int watchedTask = Integer.MIN_VALUE;
    private final ResourceLocation icon;
    protected SealToggle[] props;

    public SealUse() {
        delay = new Random(System.nanoTime()).nextInt(49);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_use");
        props = new SealToggle[] {
            new SealToggle(true, "pmeta", "golem.prop.meta"),
            new SealToggle(true, "pnbt", "golem.prop.nbt"),
            new SealToggle(false, "pore", "golem.prop.ore"),
            new SealToggle(false, "pmod", "golem.prop.mod"),
            new SealToggle(false, "pleft", "golem.prop.left"),
            new SealToggle(false, "pempty", "golem.prop.empty"),
            new SealToggle(false, "pemptyhand", "golem.prop.emptyhand"),
            new SealToggle(false, "psneak", "golem.prop.sneak"),
            new SealToggle(false, "ppro", "golem.prop.provision.wl")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:use";
    }

    private thaumcraft.api.ThaumcraftInvHelper.InvFilter invFilter() {
        return SealItemMatching.invFilter(props[0].getValue(), props[1].getValue(), props[2].getValue(), props[3].getValue());
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay++ % 5 != 0) {
            return;
        }
        Task oldTask = TaskHandler.getTask(level.dimension(), watchedTask);
        if (oldTask == null || oldTask.isSuspended() || oldTask.isCompleted()) {
            if (props[5].getValue() != level.isEmptyBlock(seal.getSealPos().pos)) {
                return;
            }
            Task task = new Task(seal.getSealPos(), seal.getSealPos().pos);
            task.setPriority(seal.getPriority());
            TaskHandler.addTask(level.dimension(), task);
            watchedTask = task.getId();
        }
    }

    @Override
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        if (props[5].getValue() == level.isEmptyBlock(task.getPos())) {
            ItemStack clickStack = ItemStack.EMPTY;
            if (!golem.getCarrying().isEmpty()) {
                clickStack = golem.getCarrying().get(0);
            }
            if (!filter.get(0).isEmpty()) {
                clickStack = SealItemMatching.findFirstMatch(filter, filterSize, blacklist, golem.getCarrying(), invFilter()).stack();
            }
            if (!clickStack.isEmpty() || props[6].getValue()) {
                ItemStack used = ItemStack.EMPTY;
                if (!clickStack.isEmpty()) {
                    used = clickStack.copy();
                    golem.dropItem(clickStack.copy());
                }
                GolemInteractionHelper.golemClick(level, golem, task.getPos(), task.getSealPos().face,
                        props[6].getValue() ? ItemStack.EMPTY : used, props[7].getValue(), !props[4].getValue());
            }
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        if (!props[6].getValue()) {
            boolean found = !SealItemMatching.findFirstMatch(filter, filterSize, blacklist, golem.getCarrying(), invFilter()).isEmpty();
            if (!found && props[8].getValue() && !blacklist && getInv().get(0) != null && !getInv().get(0).isEmpty()) {
                ISealEntity sealEntity = SealHandler.getSealEntity(golem.getGolemWorld().dimension(), task.getSealPos());
                if (sealEntity != null) {
                    ItemStack requested = getInv().get(0).copy();
                    GolemHelper.requestProvisioning(golem.getGolemWorld(), sealEntity, requested);
                }
            }
            return found;
        }
        return true;
    }

    @Override
    public void onTaskSuspension(Level level, Task task) {
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return true;
    }

    @Override
    public ResourceLocation getSealIcon() {
        return icon;
    }

    @Override
    public void onRemoval(Level level, BlockPos pos, Direction side) {
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] { 1, 3, 0, 4 };
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.DEFT, EnumGolemTrait.SMART };
    }

    @Override
    public EnumGolemTrait[] getForbiddenTags() {
        return null;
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
