package thaumcraft.common.golems.ai;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;

import java.util.List;

/**
 * Finds entity-targeted seal tasks and paths the golem to the target entity.
 */
public class GolemGotoEntityGoal extends GolemGotoGoal {

    public GolemGotoEntityGoal(EntityThaumcraftGolem golem) {
        super(golem, Task.TYPE_ENTITY);
    }

    @Override
    public void tick() {
        super.tick();
        if (golem.getLookControl() != null && golem.getTask() != null && golem.getTask().getEntity() != null) {
            golem.getLookControl().setLookAt(
                    golem.getTask().getEntity(),
                    10.0f,
                    golem.getMaxHeadXRot());
        }
    }

    @Override
    protected void moveTo() {
        if (golem.getNavigation() != null && golem.getTask() != null && golem.getTask().getEntity() != null) {
            golem.getNavigation().moveTo(golem.getTask().getEntity(), golem.getGolemMoveSpeed());
        }
    }

    @Override
    protected boolean findDestination() {
        List<Task> list = TaskHandler.getEntityTasksSorted(golem.level().dimension(), golem.getUUID(), golem);

        for (Task task : list) {
            if (task.getEntity() == null || !task.getEntity().isAlive()) {
                continue;
            }

            if (areGolemTagsValidForTask(task)
                    && task.canGolemPerformTask(golem)
                    && golem.isWithinRestriction(task.getEntity().blockPosition())
                    && isValidDestination(golem.level(), task.getEntity().blockPosition())
                    && canEasilyReach(task.getEntity())) {

                golem.setTask(task);
                golem.getTask().setReserved(true);
                minDist = 3.5 + task.getEntity().getBbWidth() / 2.0f * (task.getEntity().getBbWidth() / 2.0f);
                golem.level().broadcastEntityEvent(golem, (byte) 5);
                return true;
            }
        }
        return false;
    }

    private boolean canEasilyReach(Entity entity) {
        if (golem.distanceToSqr(entity) < minDist) {
            return true;
        }

        Path path = golem.getNavigation().createPath(entity, 1);
        if (path == null) {
            return false;
        }

        Node endNode = path.getEndNode();
        if (endNode == null) {
            return false;
        }

        int dx = endNode.x - Mth.floor(entity.getX());
        int dz = endNode.z - Mth.floor(entity.getZ());
        return dx * dx + dz * dz < minDist;
    }
}
