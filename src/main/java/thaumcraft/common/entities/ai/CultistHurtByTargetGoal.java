package thaumcraft.common.entities.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.phys.AABB;
import thaumcraft.common.entities.monster.boss.EntityCultistLeader;
import thaumcraft.common.entities.monster.cult.EntityCultist;

/**
 * Cultists call nearby cultists and the cultist leader when hurt.
 * Port of 1.12 AICultistHurtByTarget.
 */
public class CultistHurtByTargetGoal extends HurtByTargetGoal {

    public CultistHurtByTargetGoal(PathfinderMob mob) {
        super(mob);
        this.setAlertOthers();
    }

    @Override
    protected void alertOthers() {
        double range = this.getFollowDistance();
        AABB box = this.mob.getBoundingBox().inflate(range, 10.0, range);
        LivingEntity revenge = this.mob.getLastHurtByMob();
        if (revenge == null) {
            return;
        }
        for (EntityCultist ally : this.mob.level().getEntitiesOfClass(EntityCultist.class, box)) {
            alert(ally, revenge);
        }
        for (EntityCultistLeader leader : this.mob.level().getEntitiesOfClass(EntityCultistLeader.class, box)) {
            alert(leader, revenge);
        }
    }

    private void alert(PathfinderMob ally, LivingEntity revenge) {
        if (ally != this.mob && ally.getTarget() == null && !ally.isAlliedTo(revenge)) {
            ally.setTarget(revenge);
        }
    }
}
