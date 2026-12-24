package thaumcraft.common.golems.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;

import java.util.EnumSet;

/**
 * Follows the owning player, teleporting nearby if the path is blocked and the owner is far away.
 */
public class GolemFollowOwnerGoal extends Goal {

    private final EntityOwnedConstruct golem;
    private LivingEntity owner;
    private final double speedModifier;
    private final float startDistance;
    private final float stopDistance;
    private int timeToRecalcPath;
    private float oldWaterCost;

    public GolemFollowOwnerGoal(EntityOwnedConstruct golem, double speed, float startDist, float stopDist) {
        this.golem = golem;
        this.speedModifier = speed;
        this.startDistance = startDist;
        this.stopDistance = stopDist;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        if (!(golem.getNavigation() instanceof GroundPathNavigation)
                && !(golem.getNavigation() instanceof FlyingPathNavigation)) {
            throw new IllegalArgumentException("Unsupported mob type for GolemFollowOwnerGoal");
        }
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = golem.getOwner();
        if (owner == null || owner.isSpectator()) {
            return false;
        }
        if (golem.distanceToSqr(owner) < startDistance * startDistance) {
            return false;
        }
        this.owner = owner;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (owner == null || !owner.isAlive()) {
            return false;
        }
        return !golem.getNavigation().isDone() && golem.distanceToSqr(owner) > stopDistance * stopDistance;
    }

    @Override
    public void start() {
        timeToRecalcPath = 0;
        oldWaterCost = golem.getPathfindingMalus(BlockPathTypes.WATER);
        golem.setPathfindingMalus(BlockPathTypes.WATER, 0.0f);
    }

    @Override
    public void stop() {
        owner = null;
        golem.getNavigation().stop();
        golem.setPathfindingMalus(BlockPathTypes.WATER, oldWaterCost);
    }

    @Override
    public void tick() {
        golem.getLookControl().setLookAt(owner, 10.0f, golem.getMaxHeadXRot());
        if (--timeToRecalcPath <= 0) {
            timeToRecalcPath = 10;
            if (!golem.getNavigation().moveTo(owner, speedModifier)
                    && !golem.isLeashed()
                    && golem.distanceToSqr(owner) >= 144.0) {
                tryTeleportNearOwner();
            }
        }
    }

    private void tryTeleportNearOwner() {
        int i = owner.blockPosition().getX() - 2;
        int j = owner.blockPosition().getZ() - 2;
        int k = owner.blockPosition().getY();
        for (int l = 0; l <= 4; ++l) {
            for (int i2 = 0; i2 <= 4; ++i2) {
                if ((l < 1 || i2 < 1 || l > 3 || i2 > 3)
                        && canTeleportTo(new BlockPos(i + l, k, j + i2))) {
                    golem.moveTo(i + l + 0.5, k, j + i2 + 0.5, golem.getYRot(), golem.getXRot());
                    golem.getNavigation().stop();
                    return;
                }
            }
        }
    }

    private boolean canTeleportTo(BlockPos pos) {
        BlockState below = golem.level().getBlockState(pos.below());
        if (!below.isSolidRender(golem.level(), pos.below()) && !golem.getNavigation().canFloat()) {
            // Flyers can still teleport into open air beside the owner.
            if (!(golem.getNavigation() instanceof FlyingPathNavigation)) {
                return false;
            }
        }
        return isOpen(pos) && isOpen(pos.above());
    }

    private boolean isOpen(BlockPos pos) {
        BlockState state = golem.level().getBlockState(pos);
        return state.isAir() || !state.isCollisionShapeFullBlock(golem.level(), pos);
    }
}
