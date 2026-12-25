package thaumcraft.common.golems.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;

import java.util.EnumSet;

/**
 * Makes a following golem attack whatever its owner last attacked.
 */
public class GolemOwnerHurtTargetGoal extends TargetGoal {

    private final EntityOwnedConstruct ownedEntity;
    private LivingEntity ownerLastHurt;
    private int timestamp;

    public GolemOwnerHurtTargetGoal(EntityOwnedConstruct entity) {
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

        ownerLastHurt = owner.getLastHurtMob();
        int lastHurtTime = owner.getLastHurtMobTimestamp();
        return lastHurtTime != timestamp && canAttack(ownerLastHurt, TargetingConditions.DEFAULT);
    }

    @Override
    public void start() {
        mob.setTarget(ownerLastHurt);

        LivingEntity owner = ownedEntity.getOwner();
        if (owner != null) {
            timestamp = owner.getLastHurtMobTimestamp();
        }

        super.start();
    }
}
