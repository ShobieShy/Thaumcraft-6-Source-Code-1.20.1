package thaumcraft.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.common.golems.GolemProperties;
import thaumcraft.common.menu.slot.OutputSlot;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModMenuTypes;

/**
 * Golem Builder menu. Part selection is driven by {@link TileGolemBuilder}'s
 * public cycle/craft API. Cost and selected part IDs are synced with ContainerData.
 *
 * Button IDs match the original GUI:
 * 0/1 head, 2/3 material, 4/5 arms, 6/7 legs, 8/9 addon, 99 craft.
 */
public class GolemBuilderMenu extends AbstractContainerMenu {

    private static final int DATA_COST = 0;
    private static final int DATA_MAX_COST = 1;
    private static final int DATA_MATERIAL = 2;
    private static final int DATA_HEAD = 3;
    private static final int DATA_ARMS = 4;
    private static final int DATA_LEGS = 5;
    private static final int DATA_ADDON = 6;
    private static final int DATA_COUNT = 7;

    private final TileGolemBuilder blockEntity;
    private final ContainerLevelAccess access;
    private final ContainerData data;

    public GolemBuilderMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, extraData));
    }

    public GolemBuilderMenu(int containerId, Inventory playerInventory, TileGolemBuilder blockEntity) {
        super(ModMenuTypes.GOLEM_BUILDER.get(), containerId);
        this.blockEntity = blockEntity;
        Level level = blockEntity.getLevel() != null ? blockEntity.getLevel() : playerInventory.player.level();
        this.access = ContainerLevelAccess.create(level, blockEntity.getBlockPos());

        this.data = new SimpleContainerData(DATA_COUNT);
        addDataSlots(this.data);

        addSlot(new OutputSlot(blockEntity, 0, 160, 104));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 24 + col * 18, 142 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 24 + col * 18, 200));
        }

        syncDataFromTile();
    }

    private static TileGolemBuilder getBlockEntity(Inventory playerInventory, FriendlyByteBuf extraData) {
        BlockPos pos = extraData.readBlockPos();
        Level level = playerInventory.player.level();
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof TileGolemBuilder tileGolemBuilder) {
            return tileGolemBuilder;
        }
        return new TileGolemBuilder(pos, ModBlocks.GOLEM_BUILDER.get().defaultBlockState());
    }

    private void syncDataFromTile() {
        data.set(DATA_COST, blockEntity.cost);
        data.set(DATA_MAX_COST, blockEntity.maxCost);
        data.set(DATA_MATERIAL, blockEntity.getSelectedMaterial());
        data.set(DATA_HEAD, blockEntity.getSelectedHead());
        data.set(DATA_ARMS, blockEntity.getSelectedArms());
        data.set(DATA_LEGS, blockEntity.getSelectedLegs());
        data.set(DATA_ADDON, blockEntity.getSelectedAddon());
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.GOLEM_BUILDER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(slotIndex);

        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            result = stackInSlot.copy();

            if (slotIndex == 0) {
                if (!moveItemStackTo(stackInSlot, 1, 37, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stackInSlot, result);
            } else {
                return ItemStack.EMPTY;
            }

            if (stackInSlot.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stackInSlot.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stackInSlot);
        }

        return result;
    }

    @Override
    public void broadcastChanges() {
        if (blockEntity.getLevel() != null && !blockEntity.getLevel().isClientSide) {
            syncDataFromTile();
        }
        super.broadcastChanges();
    }

    public TileGolemBuilder getBlockEntity() {
        return blockEntity;
    }

    public int getCost() {
        return data.get(DATA_COST);
    }

    public int getMaxCost() {
        return data.get(DATA_MAX_COST);
    }

    public float getCraftingProgress() {
        int maxCost = getMaxCost();
        if (maxCost <= 0) {
            return 0.0f;
        }
        return 1.0f - (float) getCost() / maxCost;
    }

    public int getSelectedMaterial() {
        return data.get(DATA_MATERIAL);
    }

    public int getSelectedHead() {
        return data.get(DATA_HEAD);
    }

    public int getSelectedArms() {
        return data.get(DATA_ARMS);
    }

    public int getSelectedLegs() {
        return data.get(DATA_LEGS);
    }

    public int getSelectedAddon() {
        return data.get(DATA_ADDON);
    }

    public IGolemProperties getCurrentGolemProperties() {
        GolemProperties props = new GolemProperties();
        GolemMaterial mat = GolemMaterial.getById(getSelectedMaterial());
        GolemHead head = GolemHead.getById(getSelectedHead());
        GolemArm arms = GolemArm.getById(getSelectedArms());
        GolemLeg legs = GolemLeg.getById(getSelectedLegs());
        GolemAddon addon = GolemAddon.getById(getSelectedAddon());

        if (mat != null) {
            props.setMaterial(mat);
        }
        if (head != null) {
            props.setHead(head);
        }
        if (arms != null) {
            props.setArms(arms);
        }
        if (legs != null) {
            props.setLegs(legs);
        }
        if (addon != null) {
            props.setAddon(addon);
        }
        return props;
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (blockEntity.cost > 0 && buttonId != 99) {
            return true;
        }

        switch (buttonId) {
            case 0 -> blockEntity.cycleHead(-1);
            case 1 -> blockEntity.cycleHead(1);
            case 2 -> blockEntity.cycleMaterial(-1);
            case 3 -> blockEntity.cycleMaterial(1);
            case 4 -> blockEntity.cycleArms(-1);
            case 5 -> blockEntity.cycleArms(1);
            case 6 -> blockEntity.cycleLegs(-1);
            case 7 -> blockEntity.cycleLegs(1);
            case 8 -> blockEntity.cycleAddon(-1);
            case 9 -> blockEntity.cycleAddon(1);
            case 99 -> blockEntity.tryCraft(player);
            default -> {
                return false;
            }
        }

        syncDataFromTile();
        return true;
    }
}
