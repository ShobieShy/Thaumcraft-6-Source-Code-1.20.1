package thaumcraft.common.golems.seals;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.util.FakePlayer;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.GolemInteractionHelper;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.CropUtils;
import thaumcraft.common.menu.SealMenu;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Random;

/**
 * SealHarvest - Makes golems harvest grown crops, optionally replanting them.
 */
public class SealHarvest implements ISeal, ISealGui, ISealConfigArea, ISealConfigToggles {

    private int delay;
    private int count = 0;
    private final HashMap<Long, ReplantInfo> replantTasks = new HashMap<>();
    private final ResourceLocation icon;
    protected SealToggle[] props;

    public SealHarvest() {
        delay = new Random(System.nanoTime()).nextInt(33);
        icon = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "items/seals/seal_harvest");
        props = new SealToggle[] {
            new SealToggle(true, "prep", "golem.prop.replant"),
            new SealToggle(false, "ppro", "golem.prop.provision")
        };
    }

    @Override
    public String getKey() {
        return "thaumcraft:harvest";
    }

    @Override
    public void tickSeal(Level level, ISealEntity seal) {
        if (delay % 100 == 0) {
            AABB area = GolemHelper.getBoundsForArea(seal);
            Iterator<Long> iterator = replantTasks.keySet().iterator();
            while (iterator.hasNext()) {
                long key = iterator.next();
                BlockPos pos = BlockPos.of(key);
                if (!area.contains(Vec3.atCenterOf(pos))) {
                    ReplantInfo info = replantTasks.get(key);
                    if (info != null) {
                        Task task = TaskHandler.getTask(level.dimension(), info.taskId);
                        if (task != null) {
                            task.setSuspended(true);
                        }
                    }
                    iterator.remove();
                }
            }
        }

        if (delay++ % 5 != 0) {
            return;
        }

        BlockPos pos = GolemHelper.getPosInArea(seal, count++);
        if (CropUtils.isGrownCrop(level, pos)) {
            Task task = new Task(seal.getSealPos(), pos);
            task.setPriority(seal.getPriority());
            TaskHandler.addTask(level.dimension(), task);
        } else if (props[0].getValue() && replantTasks.containsKey(pos.asLong()) && level.isEmptyBlock(pos)) {
            ReplantInfo info = replantTasks.get(pos.asLong());
            Task existing = TaskHandler.getTask(level.dimension(), info.taskId);
            if (existing == null) {
                Task replantTask = new Task(seal.getSealPos(), info.pos);
                replantTask.setPriority(seal.getPriority());
                TaskHandler.addTask(level.dimension(), replantTask);
                info.taskId = replantTask.getId();
            }
        }
    }

    @Override
    public boolean onTaskCompletion(Level level, IGolemAPI golem, Task task) {
        if (CropUtils.isGrownCrop(level, task.getPos())) {
            FakePlayer fakePlayer = SealFakePlayers.get(level, golem);
            Direction face = Direction.getNearest(
                    golem.getGolemEntity().getX() - (task.getPos().getX() + 0.5),
                    golem.getGolemEntity().getY() - (task.getPos().getY() + 0.5),
                    golem.getGolemEntity().getZ() - (task.getPos().getZ() + 0.5));
            BlockState state = level.getBlockState(task.getPos());

            if (CropUtils.isClickableCrop(level, task.getPos())) {
                GolemInteractionHelper.golemClick(level, golem, task.getPos(), face, ItemStack.EMPTY, false, true);
                golem.addRankXp(1);
                golem.swingArm();
            } else {
                GolemInteractionHelper.golemClick(level, golem, task.getPos(), task.getSealPos().face, ItemStack.EMPTY, false, true);
                if (CropUtils.isGrownCrop(level, task.getPos()) && fakePlayer != null) {
                    BlockUtils.harvestBlock(level, fakePlayer, task.getPos(), true, false, 0, true);
                    golem.addRankXp(1);
                    golem.swingArm();
                    if (props[0].getValue()) {
                        queueReplant(level, task, state);
                    }
                }
            }
        } else if (replantTasks.containsKey(task.getPos().asLong())) {
            ReplantInfo info = replantTasks.get(task.getPos().asLong());
            if (info.taskId == task.getId() && level.isEmptyBlock(task.getPos()) && golem.isCarrying(info.seed)) {
                tryReplant(level, golem, task, info);
            }
        }

        task.setSuspended(true);
        return true;
    }

    private void queueReplant(Level level, Task task, BlockState harvestedState) {
        ItemStack seed = ThaumcraftApi.getSeed(harvestedState.getBlock());
        if (seed == null || seed.isEmpty()) {
            seed = fallbackSeed(harvestedState);
        }
        if (seed == null || seed.isEmpty()) {
            return;
        }

        BlockState soil = level.getBlockState(task.getPos().below());
        Direction plantFace = null;
        if (canPlantOn(level, task.getPos(), seed, soil)) {
            plantFace = Direction.DOWN;
        } else if (!(seed.getItem() instanceof net.minecraft.world.level.ItemLike) && harvestedState.hasProperty(HorizontalDirectionalBlock.FACING)) {
            plantFace = harvestedState.getValue(HorizontalDirectionalBlock.FACING);
        } else if (!(seed.getItem() instanceof net.minecraft.world.level.ItemLike) && harvestedState.hasProperty(DirectionalBlock.FACING)) {
            plantFace = harvestedState.getValue(DirectionalBlock.FACING);
        } else if (!(seed.getItem() instanceof net.minecraft.world.level.ItemLike) && harvestedState.hasProperty(BlockStateProperties.FACING)) {
            plantFace = harvestedState.getValue(BlockStateProperties.FACING);
        } else if (!(seed.getItem() instanceof net.minecraft.world.level.ItemLike) && harvestedState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            plantFace = harvestedState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }

        if (plantFace != null) {
            Task replantTask = new Task(task.getSealPos(), task.getPos());
            replantTask.setPriority(task.getPriority());
            replantTask.setLifespan((short) 300);
            replantTasks.put(replantTask.getPos().asLong(),
                    new ReplantInfo(replantTask.getPos(), plantFace, replantTask.getId(), seed.copy(), soil.getBlock() instanceof FarmBlock));
            TaskHandler.addTask(level.dimension(), replantTask);
        }
    }

    private void tryReplant(Level level, IGolemAPI golem, Task task, ReplantInfo info) {
        FakePlayer fakePlayer = SealFakePlayers.get(level, golem);
        if (fakePlayer == null) {
            return;
        }

        BlockPos soilPos = task.getPos().below();
        BlockState soil = level.getBlockState(soilPos);
        if ((soil.is(Blocks.DIRT) || soil.is(Blocks.GRASS_BLOCK)) && info.farmland) {
            fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_HOE));
            Items.DIAMOND_HOE.useOn(new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(soilPos), Direction.UP, soilPos, false)));
        }

        ItemStack seed = info.seed.copy();
        seed.setCount(1);
        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, seed.copy());
        BlockPos clickPos = task.getPos().relative(info.face);
        InteractionResult result = seed.useOn(new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(clickPos), info.face.getOpposite(), clickPos, false)));
        if (result.consumesAction()) {
            level.levelEvent(2001, task.getPos(), Block.getId(level.getBlockState(task.getPos())));
            golem.dropItem(seed);
            golem.addRankXp(1);
            golem.swingArm();
            replantTasks.remove(task.getPos().asLong());
        }
    }

    private static ItemStack fallbackSeed(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) {
            ItemStack clone = new ItemStack(crop.asItem());
            if (!clone.isEmpty()) {
                return clone;
            }
        }
        if (block instanceof BushBlock) {
            ItemStack stack = new ItemStack(block.asItem());
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean canPlantOn(Level level, BlockPos plantPos, ItemStack seed, BlockState soil) {
        if (seed.getItem() instanceof BlockItem blockItem) {
            BlockState plantState = blockItem.getBlock().defaultBlockState();
            return plantState.canSurvive(level, plantPos);
        }
        Block plantBlock = Block.byItem(seed.getItem());
        if (plantBlock != Blocks.AIR) {
            return soil.getBlock().canSustainPlant(soil, level, plantPos.below(), Direction.UP, plantBlock.defaultBlockState()).isTrue();
        }
        return soil.is(Blocks.FARMLAND) || soil.is(Blocks.DIRT) || soil.is(Blocks.GRASS_BLOCK) || soil.is(Blocks.SOUL_SAND);
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        if (replantTasks.containsKey(task.getPos().asLong())) {
            ReplantInfo info = replantTasks.get(task.getPos().asLong());
            if (info.taskId == task.getId()) {
                boolean carrying = golem.isCarrying(info.seed);
                if (!carrying && props[1].getValue()) {
                    ISealEntity sealEntity = SealHandler.getSealEntity(golem.getGolemWorld().dimension(), task.getSealPos());
                    if (sealEntity != null) {
                        GolemHelper.requestProvisioning(golem.getGolemWorld(), sealEntity, info.seed);
                    }
                }
                return carrying;
            }
        }
        return true;
    }

    @Override
    public void onTaskStarted(Level level, IGolemAPI golem, Task task) {
    }

    @Override
    public void onTaskSuspension(Level level, Task task) {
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
    public Object returnContainer(Level level, Player player, BlockPos pos, Direction side, ISealEntity seal) {
        return new SealMenu(0, player.getInventory(), seal);
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public Object returnGui(Level level, Player player, BlockPos pos, Direction side, ISealEntity seal) {
        return null;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] { 2, 3, 0, 4 };
    }

    @Override
    public EnumGolemTrait[] getRequiredTags() {
        return new EnumGolemTrait[] { EnumGolemTrait.DEFT, EnumGolemTrait.SMART };
    }

    @Override
    public EnumGolemTrait[] getForbiddenTags() {
        return null;
    }

    @Override
    public void readCustomNBT(CompoundTag nbt) {
        ListTag list = nbt.getList("replant", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            long loc = tag.getLong("taskloc");
            byte face = tag.getByte("taskface");
            boolean farmland = tag.getBoolean("farmland");
            ItemStack seed = ItemStackData.loadStack(tag, ItemStackData.fallbackRegistries());
            Direction direction = Direction.values()[Math.floorMod(face, Direction.values().length)];
            replantTasks.put(loc, new ReplantInfo(BlockPos.of(loc), direction, 0, seed, farmland));
        }
    }

    @Override
    public void writeCustomNBT(CompoundTag nbt) {
        if (props[0].getValue()) {
            ListTag list = new ListTag();
            for (ReplantInfo info : replantTasks.values()) {
                CompoundTag tag = new CompoundTag();
                tag.putLong("taskloc", info.pos.asLong());
                tag.putByte("taskface", (byte) info.face.ordinal());
                tag.putBoolean("farmland", info.farmland);
                tag.merge(ItemStackData.saveStack(info.seed, ItemStackData.fallbackRegistries()));
                list.add(tag);
            }
            nbt.put("replant", list);
        }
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

    private static class ReplantInfo {
        Direction face;
        BlockPos pos;
        int taskId;
        ItemStack seed;
        boolean farmland;

        ReplantInfo(BlockPos pos, Direction face, int taskId, ItemStack seed, boolean farmland) {
            this.pos = pos;
            this.face = face;
            this.taskId = taskId;
            this.seed = seed;
            this.farmland = farmland;
        }
    }
}
