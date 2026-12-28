package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.menu.SealMenu;

import java.util.List;
import java.util.Random;

/**
 * SealButcher - Culls excess adult animals while leaving breeding pairs.
 */
public class SealButcher implements ISeal, ISealGui, ISealConfigArea {

    private int delay;
    private boolean wait;
    private final ResourceLocation icon;

    public SealButcher() {
        delay = new Random(System.nanoTime()).nextInt(200);
        wait = false;
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_butcher");
    }

    @Override
    public String getKey() {
        return "thaumcraft:butcher";
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay++ % 200 != 0 || wait) {
            return;
        }

        AABB area = GolemHelper.getBoundsForArea(seal);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, area);
        for (LivingEntity target : entities) {
            if (!isValidTarget(target)) {
                continue;
            }
            int count = 0;
            for (LivingEntity other : entities) {
                if (count >= 3) {
                    break;
                }
                if (other.getClass() == target.getClass()) {
                    count++;
                    isValidTarget(other);
                }
            }
            if (count > 2) {
                Task task = new Task(seal.getSealPos(), target);
                task.setPriority(seal.getPriority());
                task.setLifespan((short) 10);
                TaskHandler.addTask(level.dimension(), task);
                wait = true;
                break;
            }
        }
    }

    private boolean isValidTarget(LivingEntity target) {
        if (!(target instanceof Animal animal)) {
            return false;
        }
        if (target instanceof Enemy) {
            return false;
        }
        if (target instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;
        }
        if (target instanceof AbstractGolem) {
            return false;
        }
        return !animal.isBaby();
    }

    @Override
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
        if (task.getEntity() instanceof LivingEntity target && isValidTarget(target)) {
            if (golem instanceof Mob mob) {
                mob.setTarget(target);
            } else if (golem.getGolemEntity() instanceof Mob mob) {
                mob.setTarget(target);
            }
            golem.addRankXp(1);
        }
        task.setSuspended(true);
        wait = false;
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        task.setSuspended(true);
        wait = false;
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        return true;
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return !level.isEmptyBlock(pos);
    }

    @Override
    public ResourceLocation getSealIcon() {
        return icon;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] { 2, 0, 4 };
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.FIGHTER, EnumGolemTrait.SMART };
    }

    @Override
    public EnumGolemTrait[] getForbiddenTags() {
        return null;
    }

    @Override
    public void onTaskSuspension(Level level, Task task) {
        wait = false;
    }

    @Override
    public void readCustomNBT(CompoundTag nbt) {
    }

    @Override
    public void writeCustomNBT(CompoundTag nbt) {
    }

    @Override
    public void onRemoval(Level level, BlockPos pos, Direction side) {
        wait = false;
    }

    @Override
    public Object returnContainer(Level level, Player player, BlockPos pos, Direction side, ISealEntity seal) {
        return new SealMenu(0, player.getInventory(), seal);
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public Object returnGui(Level level, Player player, BlockPos pos, Direction side, ISealEntity seal) {
        return null;
    }
}
