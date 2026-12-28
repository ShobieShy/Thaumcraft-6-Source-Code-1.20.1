package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftInvHelper;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.InventoryUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * SealPickup - Makes golems pick up dropped items in an area.
 */
public class SealPickup extends SealFiltered implements ISealConfigArea {

    private int delay;
    private final HashMap<Integer, Integer> itemEntities = new HashMap<>();
    private final ResourceLocation icon;
    protected ISealConfigToggles.SealToggle[] props;

    public SealPickup() {
        delay = new Random(System.nanoTime()).nextInt(100);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_pickup");
        props = new ISealConfigToggles.SealToggle[] {
            new ISealConfigToggles.SealToggle(true, "pmeta", "golem.prop.meta"),
            new ISealConfigToggles.SealToggle(true, "pnbt", "golem.prop.nbt"),
            new ISealConfigToggles.SealToggle(false, "pore", "golem.prop.ore"),
            new ISealConfigToggles.SealToggle(false, "pmod", "golem.prop.mod")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:pickup";
    }

    protected ThaumcraftInvHelper.InvFilter invFilter() {
        return SealItemMatching.invFilter(props[0].getValue(), props[1].getValue(), props[2].getValue(), props[3].getValue());
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay++ % 5 != 0) {
            return;
        }

        AABB area = GolemHelper.getBoundsForArea(seal);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, area);
        for (ItemEntity itemEntity : items) {
            if (itemEntity != null
                    && itemEntity.onGround()
                    && !itemEntity.hasPickUpDelay()
                    && !itemEntity.getItem().isEmpty()
                    && !itemEntities.containsValue(itemEntity.getId())) {
                if (InventoryUtils.matchesFilters(filter, isBlacklist(), itemEntity.getItem(), invFilter())) {
                    Task task = new Task(seal.getSealPos(), itemEntity);
                    task.setPriority(seal.getPriority());
                    itemEntities.put(task.getId(), itemEntity.getId());
                    TaskHandler.addTask(level.dimension(), task);
                    break;
                }
            }
        }

        if (delay % 100 == 0) {
            Iterator<Integer> iterator = itemEntities.values().iterator();
            while (iterator.hasNext()) {
                Entity entity = level.getEntity(iterator.next());
                if (entity == null || !entity.isAlive()) {
                    try {
                        iterator.remove();
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        ItemEntity itemEntity = getItemEntity(level, task);
        if (itemEntity != null && !itemEntity.getItem().isEmpty()
                && InventoryUtils.matchesFilters(filter, isBlacklist(), itemEntity.getItem(), invFilter())) {
            ItemStack remaining = golem.holdItem(itemEntity.getItem());
            if (!remaining.isEmpty() && remaining.getCount() > 0) {
                itemEntity.setItem(remaining);
            } else {
                itemEntity.discard();
            }
            ((Entity) golem).playSound(SoundEvents.ITEM_PICKUP, 0.125f,
                    ((level.random.nextFloat() - level.random.nextFloat()) * 0.7f + 1.0f) * 2.0f);
            golem.swingArm();
        }

        task.setSuspended(true);
        itemEntities.remove(task.getId());

        ArrayList<Task> localTasks = TaskHandler.getEntityTasksSorted(level.dimension(), null, (Entity) golem);
        for (Task ticket : localTasks) {
            if (itemEntities.containsKey(ticket.getId())
                    && ticket.canGolemPerformTask(golem)
                    && ticket.getEntity() != null
                    && golem instanceof EntityThaumcraftGolem tcGolem
                    && tcGolem.isWithinRestriction(ticket.getEntity().blockPosition())) {
                tcGolem.setTask(ticket);
                tcGolem.getTask().setReserved(true);
                level.broadcastEntityEvent((Entity) golem, (byte) 5);
                break;
            }
        }

        return true;
    }

    protected ItemEntity getItemEntity(Level level, Task task) {
        Integer entityId = itemEntities.get(task.getId());
        if (entityId != null) {
            Entity entity = level.getEntity(entityId);
            if (entity instanceof ItemEntity itemEntity) {
                return itemEntity;
            }
        }
        if (task.getEntity() instanceof ItemEntity itemEntity) {
            return itemEntity;
        }
        return null;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        ItemEntity itemEntity = getItemEntity(golem.getGolemWorld(), task);
        if (itemEntity == null || itemEntity.getItem().isEmpty()) {
            return false;
        }
        if (!itemEntity.isAlive()) {
            task.setSuspended(true);
            return false;
        }
        return golem.canCarry(itemEntity.getItem(), true);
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
        return new int[] { 2, 1, 0, 4 };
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
        itemEntities.remove(task.getId());
    }

    @Override
    public void onRemoval(Level level, BlockPos pos, Direction side) {
    }
}
