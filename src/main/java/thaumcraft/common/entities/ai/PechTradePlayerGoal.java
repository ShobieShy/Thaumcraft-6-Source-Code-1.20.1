package thaumcraft.common.entities.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import thaumcraft.common.entities.monster.EntityPech;

import java.util.EnumSet;

/**
 * Stand still while a tamed Pech is trading with a player.
 * Port of 1.12 AIPechTradePlayer.
 */
public class PechTradePlayerGoal extends Goal {

    private final EntityPech pech;

    public PechTradePlayerGoal(EntityPech pech) {
        this.pech = pech;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return pech.isAlive()
                && !pech.isInWater()
                && pech.isTamed()
                && pech.onGround()
                && !pech.hurtMarked
                && pech.trading;
    }

    @Override
    public void start() {
        pech.getNavigation().stop();
    }

    @Override
    public void stop() {
        pech.trading = false;
    }
}
