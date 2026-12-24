package thaumcraft.common.entities.monster.mods;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Warded Champion Modifier - regenerates absorption hearts.
 * Type: 0 (Defensive)
 */
public class ChampionModWarded implements IChampionModifierEffect {

    @Override
    public float performEffect(LivingEntity champion, LivingEntity target, DamageSource source, float amount) {
        if (champion.invulnerableTime <= 0 && champion.tickCount % 25 == 0) {
            var health = champion.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                int bh = (int) health.getBaseValue() / 2;
                if (champion.getAbsorptionAmount() < bh) {
                    champion.setAbsorptionAmount(champion.getAbsorptionAmount() + 1.0f);
                }
            }
        }
        return amount;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void showFX(LivingEntity champion) {
        if (champion.level().random.nextBoolean()) {
            return;
        }
        double w = champion.level().random.nextFloat() * champion.getBbWidth();
        double d = champion.level().random.nextFloat() * champion.getBbWidth();
        double h = champion.level().random.nextFloat() * champion.getBbHeight();
        champion.level().addParticle(ParticleTypes.ENCHANT,
                champion.getBoundingBox().minX + w,
                champion.getBoundingBox().minY + h,
                champion.getBoundingBox().minZ + d,
                0, 0.1, 0);
    }
}
