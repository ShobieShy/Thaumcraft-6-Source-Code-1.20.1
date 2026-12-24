package thaumcraft.common.golems.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;

import java.util.EnumSet;

/**
 * Makes a following golem attack whatever last hurt its owner.
 */
public class GolemOwnerHurtByTargetGoal extends TargetGoal {

    private final EntityOwnedConstruct ownedEntity;
    private LivingEntity ownerAttacker;
    private int timestamp;

    public GolemOwnerHurtByTargetGoal(EntityOwnedConstruct entity) {
        super(entity, false);
        this.ownedEntity = entity;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (!ownedEntity.isOwned()) {
            return false;
        }

        LivingEntity owner = ownedEntity.getOwner();
        if (owner == null) {
            return false;
        }

        ownerAttacker = owner.getLastHurtByMob();
        int lastHurtTime = owner.getLastHurtByMobTimestamp();
        return lastHurtTime != timestamp && canAttack(ownerAttacker, TargetingConditions.DEFAULT);
    }

    @Override
    public void start() {
        mob.setTarget(ownerAttacker);

        LivingEntity owner = ownedEntity.getOwner();
        if (owner != null) {
            timestamp = owner.getLastHurtByMobTimestamp();
        }

        super.start();
    }
}
