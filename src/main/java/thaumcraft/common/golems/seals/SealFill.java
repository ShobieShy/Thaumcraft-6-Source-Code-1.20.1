package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftInvHelper;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.InventoryUtils;

import java.util.Random;

/**
 * SealFill - Makes golems deposit matching carried items into an inventory or drop them at the seal.
 */
public class SealFill extends SealFiltered {

    private int delay;
    private int watchedTask = Integer.MIN_VALUE;
    protected ISealConfigToggles.SealToggle[] props;
    private final ResourceLocation icon;

    public SealFill() {
        delay = new Random(System.nanoTime()).nextInt(50);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_fill");
        props = new ISealConfigToggles.SealToggle[] {
            new ISealConfigToggles.SealToggle(true, "pmeta", "golem.prop.meta"),
            new ISealConfigToggles.SealToggle(true, "pnbt", "golem.prop.nbt"),
            new ISealConfigToggles.SealToggle(false, "pore", "golem.prop.ore"),
            new ISealConfigToggles.SealToggle(false, "pmod", "golem.prop.mod"),
            new ISealConfigToggles.SealToggle(false, "pexist", "golem.prop.exist")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:fill";
    }

    protected ThaumcraftInvHelper.InvFilter invFilter() {
        return SealItemMatching.invFilter(props[0].getValue(), props[1].getValue(), props[2].getValue(), props[3].getValue());
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay++ % 20 != 0) {
            return;
        }
        Task oldTask = TaskHandler.getTask(level.dimension(), watchedTask);
        if (oldTask == null || oldTask.isReserved() || oldTask.isSuspended() || oldTask.isCompleted()) {
            Task task = new Task(seal.getSealPos(), seal.getSealPos().pos);
            task.setPriority(seal.getPriority());
            TaskHandler.addTask(level.dimension(), task);
            watchedTask = task.getId();
        }
    }

    @Override
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
        ISealEntity sealEntity = SealHandler.getSealEntity(level.dimension(), task.getSealPos());
        if (sealEntity != null && !sealEntity.isStoppedByRedstone(level)) {
            Task nextTask = new Task(task.getSealPos(), task.getSealPos().pos);
            nextTask.setPriority(sealEntity.getPriority());
            TaskHandler.addTask(level.dimension(), nextTask);
            watchedTask = nextTask.getId();
        }
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        SealItemMatching.Match match = SealItemMatching.findFirstMatch(getInv(), getSizes(), isBlacklist(), golem.getCarrying(), invFilter());
        if (!match.isEmpty()) {
            IItemHandler handler = ThaumcraftInvHelper.getItemHandlerAt(level, task.getSealPos().pos, task.getSealPos().face);
            int limit = match.stack().getCount();
            if (hasStacksizeLimiters() && match.size() > 0) {
                int current = handler == null
                        ? InventoryUtils.countStackInWorld(golem.getGolemWorld(), task.getSealPos().pos, match.stack(), 1.5, invFilter())
                        : ThaumcraftInvHelper.countTotalItemsIn(handler, match.stack(), invFilter());
                limit = current < match.size() ? match.size() - current : 0;
            }
            if (limit > 0) {
                ItemStack toDrop = match.stack().copy();
                toDrop.setCount(limit);
                ItemStack dropped = golem.dropItem(toDrop);
                if (handler == null) {
                    ItemEntity itemEntity = new ItemEntity(level,
                            task.getSealPos().pos.getX() + 0.5 + task.getSealPos().face.getStepX(),
                            task.getSealPos().pos.getY() + 0.5 + task.getSealPos().face.getStepY(),
                            task.getSealPos().pos.getZ() + 0.5 + task.getSealPos().face.getStepZ(),
                            dropped);
                    itemEntity.setDeltaMovement(itemEntity.getDeltaMovement().multiply(0.2, 0.5, 0.2));
                    level.addFreshEntity(itemEntity);
                } else {
                    golem.holdItem(ItemHandlerHelper.insertItemStacked(handler, dropped, false));
                }
                ((Entity) golem).playSound(SoundEvents.ITEM_PICKUP, 0.125f,
                        ((level.random.nextFloat() - level.random.nextFloat()) * 0.7f + 1.0f));
                golem.addRankXp(1);
                golem.swingArm();
            }
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        SealItemMatching.Match match = SealItemMatching.findFirstMatch(getInv(), getSizes(), isBlacklist(), golem.getCarrying(), invFilter());
        if (match.isEmpty()) {
            return false;
        }
        IItemHandler handler = ThaumcraftInvHelper.getItemHandlerAt(golem.getGolemWorld(), task.getSealPos().pos, task.getSealPos().face);
        if (handler != null) {
            if (props[4].getValue() && ThaumcraftInvHelper.countTotalItemsIn(handler, match.stack(), invFilter()) <= 0) {
                return false;
            }
            if (ThaumcraftInvHelper.hasRoomForSome(golem.getGolemWorld(), task.getSealPos().pos, task.getSealPos().face, match.stack())) {
                if (!hasStacksizeLimiters() || match.size() <= 0) {
                    return true;
                }
                return ThaumcraftInvHelper.countTotalItemsIn(handler, match.stack(), invFilter()) < match.size();
            }
            return false;
        }
        return !hasStacksizeLimiters() || match.size() <= 0
                || InventoryUtils.countStackInWorld(golem.getGolemWorld(), task.getSealPos().pos, match.stack(), 1.5, invFilter()) < match.size();
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return !level.isEmptyBlock(pos);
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
    public void onTaskSuspension(Level level, Task task) {
    }

    @Override
    public void onRemoval(Level level, BlockPos pos, Direction side) {
    }

    @Override
    public boolean hasStacksizeLimiters() {
        return !isBlacklist();
    }
}
