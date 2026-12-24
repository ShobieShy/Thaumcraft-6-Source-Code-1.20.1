package thaumcraft.common.entities.monster.mods;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.lib.utils.EntityUtils;

/**
 * Tainted Champion Modifier - Champion mobs infected with taint.
 *
 * Effects:
 * - Converts passive mobs into aggressive ones
 * - Pollutes aura on death
 * - Shows purple taint particles
 *
 * Type: 0 (Defensive - converts mob behavior)
 */
public class ChampionModTainted implements IChampionModifierEffect {

    @Override
    public float performEffect(LivingEntity champion, LivingEntity target, DamageSource source, float amount) {
        if (champion instanceof Mob mob && !champion.level().isClientSide) {
            resetAI(mob);
        }

        if (!champion.level().isClientSide && champion.getHealth() - amount <= 0) {
            AuraHelper.polluteAura(champion.level(), champion.blockPosition(), 5.0f, true);
        }

        return amount;
    }

    public static void resetAI(Mob mob) {
        if (mob.level().isClientSide) {
            return;
        }
        if (mob instanceof Monster) {
            ensureAttackDamage(mob);
            return;
        }
        if (mob.getPersistentData().getBoolean(EntityUtils.TAINTED_AI_KEY)) {
            ensureAttackDamage(mob);
            return;
        }
        if (!(mob instanceof PathfinderMob pathfinder)) {
            ensureAttackDamage(mob);
            return;
        }
        try {
            pathfinder.goalSelector.removeAllGoals(goal -> true);
            pathfinder.targetSelector.removeAllGoals(goal -> true);
            pathfinder.goalSelector.addGoal(0, new FloatGoal(pathfinder));
            pathfinder.goalSelector.addGoal(2, new MeleeAttackGoal(pathfinder, 1.2, false));
            pathfinder.goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(pathfinder, 1.0));
            pathfinder.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(pathfinder, 1.0));
            pathfinder.goalSelector.addGoal(8, new LookAtPlayerGoal(pathfinder, Player.class, 8.0f));
            pathfinder.goalSelector.addGoal(8, new RandomLookAroundGoal(pathfinder));
            pathfinder.targetSelector.addGoal(1, new HurtByTargetGoal(pathfinder));
            pathfinder.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(pathfinder, Player.class, true));
            pathfinder.getPersistentData().putBoolean(EntityUtils.TAINTED_AI_KEY, true);
        } catch (Exception ignored) {
        }
        ensureAttackDamage(mob);
    }

    private static void ensureAttackDamage(Mob mob) {
        AttributeInstance attackDamage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage != null && attackDamage.getBaseValue() <= 0) {
            attackDamage.setBaseValue(Math.max(2.0f, (mob.getBbHeight() + mob.getBbWidth()) * 2.0f));
        }
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void showFX(LivingEntity champion) {
        double w = champion.level().random.nextFloat() * champion.getBbWidth();
        double d = champion.level().random.nextFloat() * champion.getBbWidth();
        double h = champion.level().random.nextFloat() * champion.getBbHeight();

        champion.level().addParticle(ParticleTypes.WITCH,
                champion.getBoundingBox().minX + w,
                champion.getBoundingBox().minY + h,
                champion.getBoundingBox().minZ + d,
                0, -0.01, 0);
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void preRender(LivingEntity champion) {
        // Client tainted layer remains a renderer concern.
    }
}
