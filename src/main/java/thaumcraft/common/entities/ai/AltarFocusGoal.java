package thaumcraft.common.entities.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import thaumcraft.common.entities.monster.cult.EntityCultistCleric;
import thaumcraft.init.ModBlocks;

import java.util.EnumSet;

/**
 * Keep ritualist clerics focused on their altar until they wander too far
 * or the altar block is gone. Port of 1.12 AIAltarFocus.
 */
public class AltarFocusGoal extends Goal {

    private final EntityCultistCleric entity;

    public AltarFocusGoal(EntityCultistCleric cleric) {
        this.entity = cleric;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return entity.isRitualist() && entity.getHomePos() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return entity.isRitualist() && entity.getHomePos() != null;
    }

    @Override
    public void tick() {
        if (entity.getHomePos() != null && entity.tickCount % 40 == 0) {
            boolean tooFar = entity.getHomePos().distToCenterSqr(entity.getX(), entity.getY(), entity.getZ()) > 16.0;
            boolean altarGone = !isAltarBlock();
            if (tooFar || altarGone) {
                entity.setRitualist(false);
            }
        }
    }

    private boolean isAltarBlock() {
        var state = entity.level().getBlockState(entity.getHomePos());
        // 1.12 used BlocksTC.eldritch. The flattened altar block is not registered yet,
        // so accept eldritch stone / pedestal stand-ins used by Outer Lands structures.
        return state.is(ModBlocks.ELDRITCH_STONE_TILE.get())
                || state.is(ModBlocks.PEDESTAL_ELDRITCH.get())
                || state.is(ModBlocks.ELDRITCH_PILLAR.get());
    }
}
