package thaumcraft.common.entities.ai;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import thaumcraft.common.entities.monster.EntityPech;

import java.util.EnumSet;
import java.util.List;

/**
 * Walk to nearby dropped items and pick them up.
 * Port of 1.12 AIPechItemEntityGoto.
 */
public class PechItemPickupGoal extends Goal {

    private final EntityPech pech;
    private ItemEntity targetEntity;
    private final float maxTargetDistance = 16.0f;
    private int count;
    private int failedPathFindingPenalty;

    public PechItemPickupGoal(EntityPech pech) {
        this.pech = pech;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        int remaining = this.count - 1;
        this.count = remaining;
        if (remaining > 0) {
            return false;
        }
        double range = Double.MAX_VALUE;
        AABB search = pech.getBoundingBox().inflate(maxTargetDistance, maxTargetDistance, maxTargetDistance);
        List<ItemEntity> items = pech.level().getEntitiesOfClass(ItemEntity.class, search);
        targetEntity = null;
        for (ItemEntity item : items) {
            if (!pech.canPickup(item.getItem())) {
                continue;
            }
            if (item.getPersistentData().getBoolean(EntityPech.PECH_DROP_TAG)) {
                continue;
            }
            double distance = item.distanceToSqr(pech);
            if (distance >= range || distance > maxTargetDistance * maxTargetDistance) {
                continue;
            }
            range = distance;
            targetEntity = item;
        }
        return targetEntity != null;
    }

    @Override
    public boolean canContinueToUse() {
        return targetEntity != null
                && targetEntity.isAlive()
                && !pech.getNavigation().isDone()
                && targetEntity.distanceToSqr(pech) < maxTargetDistance * maxTargetDistance;
    }

    @Override
    public void stop() {
        targetEntity = null;
    }

    @Override
    public void start() {
        double speed = pech.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.5;
        pech.getNavigation().moveTo(targetEntity, speed);
        count = 0;
    }

    @Override
    public void tick() {
        if (targetEntity == null) {
            return;
        }
        pech.getLookControl().setLookAt(targetEntity, 30.0f, 30.0f);
        if (pech.getSensing().hasLineOfSight(targetEntity) && --count <= 0) {
            count = failedPathFindingPenalty + 4 + pech.getRandom().nextInt(4);
            double speed = pech.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.5;
            pech.getNavigation().moveTo(targetEntity, speed);
            Path path = pech.getNavigation().getPath();
            if (path != null && path.getEndNode() != null) {
                var end = path.getEndNode();
                if (targetEntity.distanceToSqr(end.x, end.y, end.z) < 1.0) {
                    failedPathFindingPenalty = 0;
                } else {
                    failedPathFindingPenalty += 10;
                }
            } else {
                failedPathFindingPenalty += 10;
            }
        }
        double distance = pech.distanceToSqr(targetEntity.getX(), targetEntity.getBoundingBox().minY, targetEntity.getZ());
        if (distance <= 1.5) {
            count = 0;
            int amount = targetEntity.getItem().getCount();
            ItemStack leftover = pech.pickupItem(targetEntity.getItem());
            if (leftover != null && !leftover.isEmpty() && leftover.getCount() > 0) {
                targetEntity.setItem(leftover);
            } else {
                targetEntity.discard();
            }
            if (leftover == null || leftover.isEmpty() || leftover.getCount() != amount) {
                targetEntity.level().playSound(null, targetEntity.getX(), targetEntity.getY(), targetEntity.getZ(),
                        SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.2f,
                        ((targetEntity.level().random.nextFloat() - targetEntity.level().random.nextFloat()) * 0.7f + 1.0f) * 2.0f);
            }
        }
    }
}
