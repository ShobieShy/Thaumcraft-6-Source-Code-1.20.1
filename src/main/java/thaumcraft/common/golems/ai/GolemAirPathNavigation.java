package thaumcraft.common.golems.ai;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.Level;

/**
 * Flying navigation for levitator golems.
 */
public class GolemAirPathNavigation extends FlyingPathNavigation {

    public GolemAirPathNavigation(Mob mob, Level level) {
        super(mob, level);
        this.setCanOpenDoors(false);
        this.setCanFloat(true);
        this.setCanPassDoors(true);
    }

    @Override
    public boolean isStableDestination(net.minecraft.core.BlockPos pos) {
        return true;
    }
}
