package thaumcraft.common.entities.monster.mods;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.init.ModSounds;

/**
 * Infested Champion Modifier - bursts taint crawlers when struck.
 * Type: 2 (Physical)
 */
public class ChampionModInfested implements IChampionModifierEffect {

    @Override
    public float performEffect(LivingEntity champion, LivingEntity target, DamageSource source, float amount) {
        if (champion.level().random.nextFloat() < 0.4f && !champion.level().isClientSide) {
            EntityTaintCrawler crawler = new EntityTaintCrawler(champion.level());
            crawler.moveTo(champion.getX(), champion.getY() + champion.getBbHeight() / 2.0f, champion.getZ(),
                    champion.level().random.nextFloat() * 360.0f, 0.0f);
            champion.level().addFreshEntity(crawler);
            champion.playSound(ModSounds.GORE.get(), 0.5f, 1.0f);
        }
        return amount;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void showFX(LivingEntity champion) {
        if (champion.level().random.nextBoolean()) {
            champion.level().addParticle(ParticleTypes.ITEM_SLIME,
                    champion.getX(), champion.getY(), champion.getZ(), 0, 0, 0);
        }
    }
}
