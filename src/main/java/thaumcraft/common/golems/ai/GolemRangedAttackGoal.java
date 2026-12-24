package thaumcraft.common.golems.ai;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;

import java.util.EnumSet;

/**
 * Dart-arm ranged attack goal. Matches original golem firing cadence:
 * 20-25 tick interval and a 16 block attack radius.
 */
public class GolemRangedAttackGoal extends RangedAttackGoal {

    private final Mob mob;
    private final RangedAttackMob rangedAttackMob;
    private int attackTime = -1;
    private final double moveSpeed;
    private int seeTime;
    private final int attackIntervalMin;
    private final int maxAttackTime;
    private final float attackRadius;
    private final float maxAttackDistance;

    public GolemRangedAttackGoal(RangedAttackMob attacker, double movespeed, int attackIntervalMin,
                                 int maxAttackTime, float maxAttackDistance) {
        super(attacker, movespeed, attackIntervalMin, maxAttackTime, maxAttackDistance);
        if (!(attacker instanceof Mob mobAttacker)) {
            throw new IllegalArgumentException("GolemRangedAttackGoal requires Mob implements RangedAttackMob");
        }
        this.rangedAttackMob = attacker;
        this.mob = mobAttacker;
        this.moveSpeed = movespeed;
        this.attackIntervalMin = attackIntervalMin;
        this.maxAttackTime = maxAttackTime;
        this.attackRadius = maxAttackDistance;
        this.maxAttackDistance = maxAttackDistance * maxAttackDistance;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() || !mob.getNavigation().isDone();
    }

    @Override
    public void stop() {
        seeTime = 0;
        attackTime = -1;
        mob.setAggressive(false);
    }

    @Override
    public void start() {
        mob.setAggressive(true);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }

        double distSq = mob.distanceToSqr(target.getX(), target.getBoundingBox().minY, target.getZ());
        boolean canSee = mob.getSensing().hasLineOfSight(target);
        if (canSee) {
            ++seeTime;
        } else {
            seeTime = 0;
        }

        if (distSq <= maxAttackDistance && seeTime >= 20) {
            mob.getNavigation().stop();
        } else {
            mob.getNavigation().moveTo(target, moveSpeed);
        }

        mob.getLookControl().setLookAt(target, 10.0f, 30.0f);

        if (--attackTime == 0) {
            if (distSq > maxAttackDistance || !canSee) {
                return;
            }
            float f = Mth.sqrt((float) distSq) / attackRadius;
            float clamped = Mth.clamp(f, 0.1f, 1.0f);
            rangedAttackMob.performRangedAttack(target, clamped);
            attackTime = Mth.floor(f * (maxAttackTime - attackIntervalMin) + attackIntervalMin);
        } else if (attackTime < 0) {
            float f = Mth.sqrt((float) distSq) / attackRadius;
            attackTime = Mth.floor(f * (maxAttackTime - attackIntervalMin) + attackIntervalMin);
        }
    }
}
