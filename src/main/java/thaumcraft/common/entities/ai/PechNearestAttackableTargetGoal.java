package thaumcraft.common.entities.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import thaumcraft.common.entities.monster.EntityPech;

/**
 * Only hunt players while the Pech is angry.
 * Port of 1.12 AINearestAttackableTargetPech.
 */
public class PechNearestAttackableTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {

    public PechNearestAttackableTargetGoal(EntityPech pech, Class<T> targetClass, boolean mustSee) {
        super(pech, targetClass, mustSee);
    }

    @Override
    public boolean canUse() {
        if (mob instanceof EntityPech pech && pech.getAnger() == 0) {
            return false;
        }
        return super.canUse();
    }
}
