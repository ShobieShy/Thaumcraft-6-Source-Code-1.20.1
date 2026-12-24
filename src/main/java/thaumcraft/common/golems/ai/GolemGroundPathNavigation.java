package thaumcraft.common.golems.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;

/**
 * Ground navigation that snaps destinations out of air columns and solid blocks,
 * matching original golem path targeting.
 */
public class GolemGroundPathNavigation extends GroundPathNavigation {

    public GolemGroundPathNavigation(Mob mob, Level level) {
        super(mob, level);
        this.setCanOpenDoors(true);
        this.setCanPassDoors(true);
    }

    @Override
    public Path createPath(BlockPos pos, int accuracy) {
        return super.createPath(adjustDestination(pos), accuracy);
    }

    @Override
    public Path createPath(double x, double y, double z, int accuracy) {
        return createPath(BlockPos.containing(x, y, z), accuracy);
    }

    private BlockPos adjustDestination(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            BlockPos cursor = pos.below();
            while (cursor.getY() > level.getMinBuildHeight() && level.getBlockState(cursor).isAir()) {
                cursor = cursor.below();
            }
            if (cursor.getY() > level.getMinBuildHeight()) {
                return cursor.above();
            }
            cursor = pos;
            while (cursor.getY() < level.getMaxBuildHeight() && level.getBlockState(cursor).isAir()) {
                cursor = cursor.above();
            }
            return cursor;
        }
        if (state.blocksMotion()) {
            BlockPos cursor = pos.above();
            while (cursor.getY() < level.getMaxBuildHeight() && level.getBlockState(cursor).blocksMotion()) {
                cursor = cursor.above();
            }
            return cursor;
        }
        return pos;
    }
}
