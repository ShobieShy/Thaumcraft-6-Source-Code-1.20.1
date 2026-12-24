package thaumcraft.common.golems.parts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.parts.GolemLeg;

import java.util.HashMap;
import java.util.Map;

/**
 * Roller legs: tracks wheel rotation for rendering and kicks up block particles while moving.
 */
public class GolemLegWheels implements GolemLeg.ILegFunction {

    public static final Map<Integer, Float> ani = new HashMap<>();

    @Override
    public void onUpdateTick(IGolemAPI golem) {
        LivingEntity entity = golem.getGolemEntity();
        if (entity == null || !golem.getGolemWorld().isClientSide) {
            return;
        }

        double dist = entity.distanceToSqr(entity.xo, entity.yo, entity.zo);
        dist = Math.sqrt(dist);

        float lastRot = ani.getOrDefault(entity.getId(), 0.0f);
        double dx = entity.getX() - entity.xo;
        double dy = entity.getY() - entity.yo;
        double dz = entity.getZ() - entity.zo;
        float dirTravel = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
        double dir = 360.0f - (entity.getYRot() - dirTravel);
        lastRot += (float) (dist / 1.571 * dir);
        if (lastRot > 360.0f) {
            lastRot -= 360.0f;
        }
        ani.put(entity.getId(), lastRot);

        if (entity.onGround() && !entity.isInWater() && dist > 0.25) {
            int i = Mth.floor(entity.getX());
            int j = Mth.floor(entity.getY() - 0.20000000298023224);
            int k = Mth.floor(entity.getZ());
            BlockPos blockPos = new BlockPos(i, j, k);
            BlockState state = entity.level().getBlockState(blockPos);
            if (state.getRenderShape() != RenderShape.INVISIBLE) {
                Vec3 motion = entity.getDeltaMovement();
                entity.level().addParticle(
                        new BlockParticleOption(ParticleTypes.BLOCK, state),
                        entity.getX() + (entity.level().random.nextFloat() - 0.5) * entity.getBbWidth(),
                        entity.getBoundingBox().minY + 0.1,
                        entity.getZ() + (entity.level().random.nextFloat() - 0.5) * entity.getBbWidth(),
                        -motion.x * 4.0,
                        1.5,
                        -motion.z * 4.0);
            }
        }
    }
}
