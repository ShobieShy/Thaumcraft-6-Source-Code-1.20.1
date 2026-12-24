package thaumcraft.common.golems.parts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.parts.GolemLeg;

/**
 * Levitator legs: client-side exhaust particles while flying or hovering.
 */
public class GolemLegLevitator implements GolemLeg.ILegFunction {

    @Override
    public void onUpdateTick(IGolemAPI golem) {
        LivingEntity entity = golem.getGolemEntity();
        if (entity == null || !golem.getGolemWorld().isClientSide) {
            return;
        }
        if (!entity.onGround() || entity.tickCount % 5 == 0) {
            entity.level().addParticle(
                    ParticleTypes.CLOUD,
                    entity.getX(),
                    entity.getY() + 0.1,
                    entity.getZ(),
                    entity.level().random.nextGaussian() / 100.0,
                    -0.1,
                    entity.level().random.nextGaussian() / 100.0);
        }
    }
}
