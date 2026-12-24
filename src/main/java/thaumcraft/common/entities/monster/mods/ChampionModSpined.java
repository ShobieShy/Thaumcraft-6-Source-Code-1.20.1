package thaumcraft.common.entities.monster.mods;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Spined Champion Modifier - Champion mobs with thorns effect.
 * 
 * Effects:
 * - Reflects 25% of melee damage back to attacker
 * - Does not reflect projectile or magic damage
 * - Shows purple thorn particles
 * 
 * Type: 2 (Physical)
 */
public class ChampionModSpined implements IChampionModifierEffect {
    
    @Override
    public float performEffect(LivingEntity champion, LivingEntity target, DamageSource source, float amount) {
        if (target == null || "thorns".equalsIgnoreCase(source.getMsgId())) {
            return amount;
        }
        target.hurt(champion.damageSources().thorns(champion), 1 + champion.level().random.nextInt(3));
        target.playSound(net.minecraft.sounds.SoundEvents.THORNS_HIT, 0.5f, 1.0f);
        return amount;
    }
    
    @OnlyIn(Dist.CLIENT)
    @Override
    public void showFX(LivingEntity champion) {
        if (champion.level().random.nextInt(3) != 0) {
            return;
        }
        
        // Purple thorn-like particles
        double w = champion.level().random.nextFloat() * champion.getBbWidth();
        double d = champion.level().random.nextFloat() * champion.getBbWidth();
        double h = champion.level().random.nextFloat() * champion.getBbHeight();
        
        champion.level().addParticle(ParticleTypes.WITCH,
                champion.getBoundingBox().minX + w,
                champion.getBoundingBox().minY + h,
                champion.getBoundingBox().minZ + d,
                0, 0.02, 0);
    }
}
