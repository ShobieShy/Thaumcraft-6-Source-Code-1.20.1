package thaumcraft.common.golems.parts;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.common.entities.projectile.EntityGolemDart;
import thaumcraft.common.golems.ai.GolemRangedAttackGoal;

/**
 * Dart launcher arms: ranged attack that fires {@link EntityGolemDart}.
 */
public class GolemArmDart implements GolemArm.IArmFunction {

    @Override
    public void onMeleeAttack(IGolemAPI golem, Entity target) {
    }

    @Override
    public void onRangedAttack(IGolemAPI golem, LivingEntity target, float distanceFactor) {
        LivingEntity shooter = golem.getGolemEntity();
        if (shooter == null || target == null || golem.getGolemWorld().isClientSide) {
            return;
        }

        EntityGolemDart dart = new EntityGolemDart(golem.getGolemWorld(), shooter);
        double attackDamage = 0.0;
        if (shooter.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            attackDamage = shooter.getAttributeValue(Attributes.ATTACK_DAMAGE);
        }
        float damage = (float) attackDamage / 3.0f;
        dart.setBaseDamage(damage + distanceFactor + golem.getGolemWorld().random.nextGaussian() * 0.25);

        double dx = target.getX() - shooter.getX();
        double dy = target.getBoundingBox().minY + target.getEyeHeight() + distanceFactor * distanceFactor - dart.getY();
        double dz = target.getZ() - shooter.getZ();
        dart.shoot(dx, dy, dz, 1.6f, 3.0f);
        golem.getGolemWorld().addFreshEntity(dart);

        float pitch = 1.0f / (golem.getGolemWorld().random.nextFloat() * 0.4f + 0.8f);
        golem.getGolemWorld().playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 1.0f, pitch);
    }

    @Override
    public <T extends Mob & RangedAttackMob> RangedAttackGoal getRangedAttackAI(T mob) {
        return new GolemRangedAttackGoal(mob, 1.0, 20, 25, 16.0f);
    }

    @Override
    public void onUpdateTick(IGolemAPI golem) {
    }
}
