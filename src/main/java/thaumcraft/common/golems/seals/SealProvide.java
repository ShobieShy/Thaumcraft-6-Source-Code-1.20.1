package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftInvHelper;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.ProvisionRequest;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.InventoryUtils;

import java.util.Arrays;
import java.util.Iterator;
import java.util.ListIterator;
import java.util.Random;

/**
 * SealProvide - Fulfills provision requests by extracting items and delivering them.
 */
public class SealProvide extends SealFiltered implements ISealConfigToggles {

    private int delay;
    private final ResourceLocation icon;
    protected SealToggle[] props;

    public SealProvide() {
        delay = new Random(System.nanoTime()).nextInt(88);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_provider");
        props = new SealToggle[] {
            new SealToggle(true, "pmeta", "golem.prop.meta"),
            new SealToggle(true, "pnbt", "golem.prop.nbt"),
            new SealToggle(false, "pore", "golem.prop.ore"),
            new SealToggle(false, "pmod", "golem.prop.mod"),
            new SealToggle(false, "psing", "golem.prop.single"),
            new SealToggle(false, "pleave", "golem.prop.leave")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:provider";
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
        var dim = level.dimension();
        if (delay % 100 == 0 && GolemHelper.provisionRequests.containsKey(dim)) {
            Iterator<ProvisionRequest> iterator = GolemHelper.provisionRequests.get(dim).iterator();
            while (iterator.hasNext()) {
                ProvisionRequest request = iterator.next();
                if (request.isInvalid()
                        || request.getLinkedTask() == null
                        || request.getLinkedTask().isSuspended()
                        || request.getLinkedTask().isCompleted()
                        || request.getTimeout() < System.currentTimeMillis()) {
                    iterator.remove();
                }
            }
        }

        if (delay++ % 20 != 0) {
            return;
        }

        IItemHandler handler = ThaumcraftInvHelper.getItemHandlerAt(level, seal.getSealPos().pos, seal.getSealPos().face);
        if (handler == null || !GolemHelper.provisionRequests.containsKey(dim)) {
            return;
        }

        ListIterator<ProvisionRequest> iterator = GolemHelper.provisionRequests.get(dim).listIterator();
        while (iterator.hasNext()) {
            ProvisionRequest request = iterator.next();
            if (request.isInvalid()) {
                iterator.remove();
                continue;
            }
            if (request.getLinkedTask() != null) {
                continue;
            }
            boolean inRange = (request.getSeal() != null && request.getSeal().getSealPos().pos.distSqr(seal.getSealPos().pos) < 4096.0)
                    || (request.getEntity() != null && seal.getSealPos().pos.distToCenterSqr(request.getEntity().getX(), request.getEntity().getY(), request.getEntity().getZ()) < 4096.0)
                    || (request.getPos() != null && seal.getSealPos().pos.distSqr(request.getPos()) < 4096.0);
            if (!inRange) {
                continue;
            }
            if (matchesFilters(request.getStack())
                    && ThaumcraftInvHelper.countTotalItemsIn(handler, request.getStack(), ThaumcraftInvHelper.InvFilter.STRICT) > (props[5].getValue() ? 1 : 0)) {
                Task task = new Task(seal.getSealPos(), seal.getSealPos().pos);
                task.setPriority(request.getSeal() != null ? request.getSeal().getPriority() : (byte) 5);
                task.setLifespan((short) (request.getSeal() != null ? 10 : 31000));
                TaskHandler.addTask(level.dimension(), task);
                request.setLinkedTask(task);
                task.setLinkedProvision(request);
                break;
            }
        }
    }

    public boolean matchesFilters(ItemStack stack) {
        return InventoryUtils.matchesFilters(getInv(), blacklist, stack, invFilter());
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        ProvisionRequest request = task.getLinkedProvision();
        if (request != null) {
            if (task.getData() == 0) {
                IItemHandler handler = ThaumcraftInvHelper.getItemHandlerAt(level, task.getSealPos().pos, task.getSealPos().face);
                if (handler != null) {
                    ItemStack stack = ItemStack.EMPTY;
                    try {
                        stack = request.getStack().copy();
                    } catch (Exception ignored) {
                    }
                    if (!stack.isEmpty() && props[4].getValue()) {
                        stack.setCount(1);
                    }
                    if (!stack.isEmpty() && props[5].getValue()) {
                        int available = ThaumcraftInvHelper.countTotalItemsIn(handler, stack, ThaumcraftInvHelper.InvFilter.STRICT);
                        if (available <= stack.getCount()) {
                            stack.setCount(Math.max(0, available - 1));
                        }
                    }
                    if (!stack.isEmpty()) {
                        int limit = golem.canCarryAmount(stack);
                        if (limit > 0) {
                            ItemStack extracted = InventoryUtils.removeStackFrom(handler, InventoryUtils.copyLimitedStack(stack, limit),
                                    ThaumcraftInvHelper.InvFilter.STRICT, false);
                            ItemStack leftover = golem.holdItem(extracted);
                            if (!leftover.isEmpty()) {
                                InventoryUtils.ejectStackAt(level, task.getSealPos().pos.relative(task.getSealPos().face),
                                        task.getSealPos().face.getOpposite(), leftover);
                            }
                            ((Entity) golem).playSound(SoundEvents.ITEM_PICKUP, 0.125f,
                                    ((level.random.nextFloat() - level.random.nextFloat()) * 0.7f + 1.0f) * 2.0f);
                            golem.addRankXp(1);
                            golem.swingArm();
                            if (request.getEntity() != null || request.getPos() != null) {
                                Task delivery = request.getEntity() != null
                                        ? new Task(task.getSealPos(), request.getEntity())
                                        : new Task(task.getSealPos(), request.getPos());
                                delivery.setPriority(task.getPriority());
                                delivery.setData(request.getEntity() != null ? 1 : 2);
                                delivery.setLifespan((short) 31000);
                                TaskHandler.addTask(level.dimension(), delivery);
                                request.setLinkedTask(delivery);
                                delivery.setLinkedProvision(request);
                            }
                        }
                    }
                }
            } else {
                ItemStack requested = request.getStack();
                ItemStack dropped = golem.dropItem(requested);
                if (dropped.getCount() < requested.getCount()) {
                    ItemStack missing = requested.copy();
                    missing.setCount(requested.getCount() - dropped.getCount());
                    if (task.getData() == 1) {
                        GolemHelper.requestProvisioning(level, request.getEntity(), missing);
                    } else {
                        GolemHelper.requestProvisioning(level, request.getPos(), request.getSide(), missing);
                    }
                }
                if (task.getData() == 1) {
                    InventoryUtils.dropItemAtEntity(level, dropped, request.getEntity());
                } else {
                    ItemStack leftover = InventoryUtils.ejectStackAt(level, request.getPos().relative(request.getSide()),
                            request.getSide().getOpposite(), dropped, true);
                    if (!leftover.isEmpty()) {
                        golem.holdItem(leftover);
                    }
                }
                ((Entity) golem).playSound(SoundEvents.ITEM_PICKUP, 0.125f,
                        ((level.random.nextFloat() - level.random.nextFloat()) * 0.7f + 1.0f));
                golem.swingArm();
                request.setInvalid(true);
            }
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        ProvisionRequest request = task.getLinkedProvision();
        boolean inRange = request != null && golem instanceof EntityThaumcraftGolem tcGolem && (
                (request.getSeal() != null && tcGolem.isWithinRestriction(request.getSeal().getSealPos().pos))
                        || (request.getEntity() != null && tcGolem.isWithinRestriction(request.getEntity().blockPosition()))
                        || (request.getPos() != null && tcGolem.isWithinRestriction(request.getPos())));
        if (task.getData() == 0) {
            return inRange && areGolemTagsValidForTask(request.getSeal(), golem)
                    && request.getStack() != null
                    && !golem.isCarrying(request.getStack())
                    && golem.canCarry(request.getStack(), true);
        }
        return inRange && request != null && areGolemTagsValidForTask(request.getSeal(), golem)
                && request.getStack() != null
                && golem.isCarrying(request.getStack());
    }

    private boolean areGolemTagsValidForTask(ISealEntity sealEntity, IGolemAPI golem) {
        if (sealEntity == null) {
            return true;
        }
        if (sealEntity.isLocked() && golem.getGolemEntity() instanceof EntityOwnedConstruct owned) {
            if (owned.getOwnerUUID() == null || !owned.getOwnerUUID().toString().equals(sealEntity.getOwner())) {
                return false;
            }
        }
        if (sealEntity.getSeal().getRequiredTags() != null
                && !golem.getProperties().getTraits().containsAll(Arrays.asList(sealEntity.getSeal().getRequiredTags()))) {
            return false;
        }
        if (sealEntity.getSeal().getForbiddenTags() != null) {
            for (EnumGolemTrait trait : sealEntity.getSeal().getForbiddenTags()) {
                if (golem.getProperties().getTraits().contains(trait)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
    }

    @Override
    public void onTaskSuspension(Level level, Task task) {
        if (task.getLinkedProvision() != null) {
            task.getLinkedProvision().setLinkedTask(null);
        }
        task.setLinkedProvision(null);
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
    public void onRemoval(Level level, BlockPos pos, Direction side) {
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
