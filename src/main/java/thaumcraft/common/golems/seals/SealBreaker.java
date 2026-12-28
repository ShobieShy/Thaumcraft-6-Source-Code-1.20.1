package thaumcraft.common.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.BlockUtils;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Random;

/**
 * SealBreaker - Makes golems break matching blocks in an area.
 */
public class SealBreaker extends SealFiltered implements ISealConfigArea, ISealConfigToggles {

    private int delay;
    private final HashMap<Integer, Long> cache = new HashMap<>();
    private final ResourceLocation icon;
    protected SealToggle[] props;

    public SealBreaker() {
        delay = new Random(System.nanoTime()).nextInt(42);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_breaker");
        props = new SealToggle[] {
            new SealToggle(true, "pmeta", "golem.prop.meta")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:breaker";
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay % 100 == 0) {
            Iterator<Integer> iterator = cache.keySet().iterator();
            while (iterator.hasNext()) {
                Task task = TaskHandler.getTask(level.dimension(), iterator.next());
                if (task == null) {
                    iterator.remove();
                }
            }
        }

        delay++;
        BlockPos pos = GolemHelper.getPosInArea(seal, delay);
        if (!cache.containsValue(pos.asLong()) && isValidBlock(level, pos)) {
            Task task = new Task(seal.getSealPos(), pos);
            task.setPriority(seal.getPriority());
            task.setData((int) (level.getBlockState(pos).getDestroySpeed(level, pos) * 10.0f));
            TaskHandler.addTask(level.dimension(), task);
            cache.put(task.getId(), pos.asLong());
        }
    }

    protected boolean isValidBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (level.isEmptyBlock(pos) || state.getDestroySpeed(level, pos) < 0.0f) {
            return false;
        }

        ItemStack blockStack = new ItemStack(state.getBlock().asItem());
        if (blockStack.isEmpty()) {
            blockStack = new ItemStack(state.getBlock());
        }

        boolean matchMeta = props[0].getValue();
        var invFilter = SealItemMatching.invFilter(matchMeta, false, true, false);
        for (ItemStack filterStack : getInv()) {
            if (filterStack == null || filterStack.isEmpty()) {
                continue;
            }
            boolean matches = SealItemMatching.matches(blockStack, filterStack, invFilter);
            if (isBlacklist()) {
                if (matches) {
                    return false;
                }
            } else if (!matches) {
                // Original whitelist required every occupied filter slot to match.
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        BlockState state = level.getBlockState(task.getPos());
        if (cache.containsKey(task.getId()) && isValidBlock(level, task.getPos())) {
            FakePlayer fakePlayer = SealFakePlayers.get(level, golem);
            golem.swingArm();
            boolean silk = getToggles().length > 1 && getToggles()[1].getValue();
            int breakSpeed = silk ? 7 : 21;
            if (task.getData() > breakSpeed) {
                float hardness = state.getDestroySpeed(level, task.getPos()) * 10.0f;
                task.setLifespan((short) Math.max(task.getLifespan(), 10));
                task.setData(task.getData() - breakSpeed);
                int progress = hardness <= 0 ? 9 : (int) (9.0f * (1.0f - task.getData() / hardness));
                level.playSound(null, task.getPos(), state.getSoundType().getHitSound(), SoundSource.BLOCKS,
                        (state.getSoundType().getVolume() + 0.7f) / 8.0f,
                        state.getSoundType().getPitch() * 0.5f);
                level.destroyBlockProgress(golem.getGolemEntity().getId(), task.getPos(), progress);
                return false;
            }
            level.destroyBlockProgress(golem.getGolemEntity().getId(), task.getPos(), -1);
            if (fakePlayer != null) {
                BlockUtils.harvestBlock(level, fakePlayer, task.getPos(), true, silk, 0, true);
            } else {
                level.destroyBlock(task.getPos(), true);
            }
            golem.addRankXp(1);
            cache.remove(task.getId());
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        if (cache.containsKey(task.getId()) && isValidBlock(golem.getGolemWorld(), task.getPos())) {
            return true;
        }
        task.setSuspended(true);
        if (golem.getGolemEntity() != null) {
            golem.getGolemWorld().destroyBlockProgress(golem.getGolemEntity().getId(), task.getPos(), -1);
        }
        return false;
    }

    @Override
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
    }

    @Override
    public void onTaskSuspension(Level level, Task task) {
        cache.remove(task.getId());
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
    public void onRemoval(Level level, BlockPos pos, Direction side) {
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] { 2, 1, 3, 0, 4 };
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.BREAKER };
    }

    @Override
    public EnumGolemTrait[] getForbiddenTags() {
        return null;
    }

    @Override
    public SealToggle[] getToggles() {
        return props;
    }

    @Override
    public void setToggle(int index, boolean value) {
        if (index >= 0 && index < props.length) {
            props[index].setValue(value);
        }
    }
}
