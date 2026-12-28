package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.capabilities.Capabilities;
import thaumcraft.common.lib.utils.LazyOptional;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

import javax.annotation.Nonnull;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.menu.SmelterMenu;
import thaumcraft.common.tiles.TileThaumcraftInventory;
import thaumcraft.common.tiles.devices.TileBellows;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

import javax.annotation.Nullable;

/**
 * Alchemical smelter tile entity - breaks down items into their component aspects.
 * Burns fuel to smelt items, then pushes aspects up to alembics.
 * 
 * Has 3 tiers: Basic (80% efficiency), Thaumium (90%), Void (95%)
 */
public class TileSmelter extends TileThaumcraftInventory implements Container, WorldlyContainer, MenuProvider {

    // Slot indices
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    
    // Slots for hopper access
    private static final int[] SLOTS_BOTTOM = { SLOT_FUEL };
    private static final int[] SLOTS_TOP = {};
    private static final int[] SLOTS_SIDES = { SLOT_INPUT };

    // Aspect storage
    public AspectList aspects = new AspectList();
    public int vis = 0;
    private int maxVis = 256;
    
    // Smelting state
    public int smeltTime = 100;
    public int furnaceBurnTime = 0;
    public int currentItemBurnTime = 0;
    public int furnaceCookTime = 0;
    private boolean speedBoost = false;
    
    // Neighbor cache
    private int bellows = -1;
    private int count = 0;
    
    // Smelter type: 0 = basic, 1 = thaumium, 2 = void
    private int smelterType = 0;

    private final LazyOptional<? extends IItemHandler>[] itemHandlers =
            new net.neoforged.neoforge.items.wrapper.SidedInvWrapper[] {
            new SidedInvWrapper(this, Direction.DOWN),
            new SidedInvWrapper(this, Direction.UP),
            new SidedInvWrapper(this, Direction.NORTH),
            new SidedInvWrapper(this, Direction.SOUTH),
            new SidedInvWrapper(this, Direction.WEST),
            new SidedInvWrapper(this, Direction.EAST)
    };

    public TileSmelter(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 2);
    }

    public TileSmelter(BlockPos pos, BlockState state) {
        this(ModBlockEntities.SMELTER.get(), pos, state);
        if (state.is(ModBlocks.SMELTER_THAUMIUM.get())) {
            this.smelterType = 1;
        } else if (state.is(ModBlocks.SMELTER_VOID.get())) {
            this.smelterType = 2;
        }
    }

    // ==================== NBT ====================

    @Override
    protected void writeSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeSyncNBT(tag, registries);
        tag.putShort("BurnTime", (short) furnaceBurnTime);
        tag.putShort("CookTime", (short) furnaceCookTime);
        tag.putShort("SmeltTime", (short) smeltTime);
        tag.putInt("Vis", vis);
        tag.putInt("CurrentBurn", currentItemBurnTime);
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.readSyncNBT(tag, registries);
        furnaceBurnTime = tag.getShort("BurnTime");
        if (tag.contains("CookTime")) {
            furnaceCookTime = tag.getShort("CookTime");
        }
        if (tag.contains("SmeltTime")) {
            smeltTime = tag.getShort("SmeltTime");
        }
        if (tag.contains("Vis")) {
            vis = tag.getInt("Vis");
        }
        if (tag.contains("CurrentBurn")) {
            currentItemBurnTime = tag.getInt("CurrentBurn");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("SpeedBoost", speedBoost);
        tag.putShort("CookTime", (short) furnaceCookTime);
        aspects.writeToNBT(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        speedBoost = tag.getBoolean("SpeedBoost");
        furnaceCookTime = tag.getShort("CookTime");
        aspects.readFromNBT(tag);
        vis = aspects.visSize();
        
        // Recalculate current burn time
        ItemStack fuel = getItem(SLOT_FUEL);
        if (!fuel.isEmpty()) {
            currentItemBurnTime = fuel.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING);
        }
    }

    // ==================== Tick ====================

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileSmelter tile) {
        boolean wasBurning = tile.furnaceBurnTime > 0;
        boolean changed = false;
        
        tile.count++;
        
        // Decrease burn time
        if (tile.furnaceBurnTime > 0) {
            tile.furnaceBurnTime--;
        }

        // Check bellows on first tick
        if (tile.bellows < 0) {
            tile.checkNeighbours();
        }

        int speed = tile.getSpeed();
        if (tile.speedBoost) {
            speed = Math.max(1, (int) (speed * 0.8f));
        }

        // Push aspects to alembics
        if (speed > 0 && tile.count % speed == 0 && tile.aspects.size() > 0) {
            for (Aspect aspect : tile.aspects.getAspects()) {
                if (tile.aspects.getAmount(aspect) > 0) {
                    if (TileAlembic.processAlembics(level, pos, aspect)) {
                        tile.takeFromContainer(aspect, 1);
                        break;
                    }
                }
            }
            Direction facing = tile.getFacing();
            for (Direction face : Direction.Plane.HORIZONTAL) {
                if (facing == face) {
                    continue;
                }
                BlockState aux = level.getBlockState(pos.relative(face));
                if (aux.is(ModBlocks.SMELTER_AUX.get())
                        && aux.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                        && aux.getValue(BlockStateProperties.HORIZONTAL_FACING) == face.getOpposite()) {
                    for (Aspect aspect : tile.aspects.getAspects()) {
                        if (tile.aspects.getAmount(aspect) > 0
                                && TileAlembic.processAlembics(level, pos.relative(face), aspect)) {
                            tile.takeFromContainer(aspect, 1);
                            break;
                        }
                    }
                }
            }
        }

        // Try to start burning if we have fuel and can smelt
        if (tile.furnaceBurnTime == 0 && tile.canSmelt()) {
            ItemStack fuel = tile.getItem(SLOT_FUEL);
            int burnTime = fuel.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING);
            
            if (burnTime > 0) {
                tile.furnaceBurnTime = burnTime;
                tile.currentItemBurnTime = burnTime;
                changed = true;
                tile.speedBoost = false;
                
                if (fuel.is(ModItems.ALUMENTUM.get())) {
                    tile.speedBoost = true;
                }
                
                // Consume fuel
                if (!fuel.isEmpty()) {
                    ItemStack containerItem = fuel.getCraftingRemainingItem();
                    fuel.shrink(1);
                    if (fuel.isEmpty()) {
                        tile.setItem(SLOT_FUEL, containerItem);
                    }
                }
                
                setFurnaceState(level, pos, state, true);
            } else {
                setFurnaceState(level, pos, state, false);
            }
        } else if (tile.furnaceBurnTime == 0) {
            setFurnaceState(level, pos, state, false);
        }

        // Original cooks while the furnace is lit and the input can be smelted
        if (isEnabled(state) && tile.canSmelt()) {
            tile.furnaceCookTime++;
            if (tile.furnaceCookTime >= tile.smeltTime) {
                tile.furnaceCookTime = 0;
                tile.smeltItem();
                changed = true;
            }
        } else {
            tile.furnaceCookTime = 0;
        }

        // Sync if burn state changed
        if (wasBurning != (tile.furnaceBurnTime > 0)) {
            changed = true;
        }

        if (changed) {
            tile.setChanged();
        }
    }

    private boolean canSmelt() {
        ItemStack input = getItem(SLOT_INPUT);
        if (input.isEmpty()) {
            return false;
        }

        AspectList itemAspects = getItemAspects(input);
        if (itemAspects == null || itemAspects.size() == 0) {
            return false;
        }

        int itemVis = itemAspects.visSize();
        if (itemVis > maxVis - vis) {
            return false;
        }

        // Calculate smelt time based on item complexity and bellows
        smeltTime = (int) (itemVis * 2 * (1.0f - 0.125f * bellows));
        return true;
    }

    private void smeltItem() {
        if (!canSmelt()) return;

        ItemStack input = getItem(SLOT_INPUT);
        AspectList itemAspects = getItemAspects(input);
        
        int flux = 0;
        float efficiency = getEfficiency();
        
        // Add aspects to internal storage, with efficiency loss
        for (Aspect aspect : itemAspects.getAspects()) {
            int amount = itemAspects.getAmount(aspect);
            for (int i = 0; i < amount; i++) {
                // Flux has worse efficiency
                float effectiveEfficiency = (aspect == Aspect.FLUX) ? efficiency * 0.66f : efficiency;
                if (level.random.nextFloat() > effectiveEfficiency) {
                    flux++;
                } else {
                    aspects.add(aspect, 1);
                }
            }
        }

        // Vent flux through adjacent vents; leftover becomes aura pollution
        if (flux > 0) {
            int leftover = 0;
            Direction facing = getFacing();
            for (int c = 0; c < flux; c++) {
                boolean vented = false;
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    if (facing == face) {
                        continue;
                    }
                    BlockState vent = level.getBlockState(worldPosition.relative(face));
                    if (vent.is(ModBlocks.SMELTER_VENT.get())
                            && vent.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                            && vent.getValue(BlockStateProperties.HORIZONTAL_FACING) == face.getOpposite()
                            && level.random.nextFloat() < 0.333f) {
                        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, face.getOpposite().ordinal());
                        vented = true;
                        break;
                    }
                }
                if (!vented) {
                    leftover++;
                }
            }
            if (leftover > 0) {
                AuraHelper.polluteAura(level, worldPosition, leftover, true);
            }
        }

        vis = aspects.visSize();
        
        // Consume input
        input.shrink(1);
        if (input.isEmpty()) {
            setItem(SLOT_INPUT, ItemStack.EMPTY);
        }
    }

    /**
     * Get aspects from an item.
     */
    private AspectList getItemAspects(ItemStack stack) {
        return ThaumcraftCraftingManager.getObjectTags(stack);
    }

    public boolean takeFromContainer(Aspect tag, int amount) {
        if (aspects != null && aspects.getAmount(tag) >= amount) {
            aspects.remove(tag, amount);
            vis = aspects.visSize();
            setChanged();
            return true;
        }
        return false;
    }

    // ==================== State Helpers ====================

    private static void setFurnaceState(Level level, BlockPos pos, BlockState state, boolean lit) {
        if (state.hasProperty(BlockStateProperties.LIT)) {
            boolean currentlyLit = state.getValue(BlockStateProperties.LIT);
            if (currentlyLit != lit) {
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), 3);
            }
        }
    }

    private static boolean isEnabled(BlockState state) {
        if (state.hasProperty(BlockStateProperties.ENABLED)) {
            return state.getValue(BlockStateProperties.ENABLED);
        }
        // If it's lit, it's enabled
        if (state.hasProperty(BlockStateProperties.LIT)) {
            return state.getValue(BlockStateProperties.LIT);
        }
        return true;
    }

    private Direction getFacing() {
        BlockState state = getBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        return Direction.NORTH;
    }

    public void checkNeighbours() {
        Direction facing = getFacing();
        Direction[] checkDirs;
        
        switch (facing) {
            case NORTH -> checkDirs = new Direction[]{ Direction.SOUTH, Direction.EAST, Direction.WEST };
            case SOUTH -> checkDirs = new Direction[]{ Direction.NORTH, Direction.EAST, Direction.WEST };
            case EAST -> checkDirs = new Direction[]{ Direction.SOUTH, Direction.NORTH, Direction.WEST };
            case WEST -> checkDirs = new Direction[]{ Direction.SOUTH, Direction.EAST, Direction.NORTH };
            default -> checkDirs = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);
        }
        
        bellows = TileBellows.getBellows(level, worldPosition, checkDirs);
    }

    private float getEfficiency() {
        return switch (getSmelterType()) {
            case 1 -> 0.9f;  // Thaumium
            case 2 -> 0.95f; // Void
            default -> 0.8f; // Basic
        };
    }

    private int getSpeed() {
        // Original: 20 - (thaumium ? 10 : 5) => basic 15, thaumium 10, void 15
        return 20 - (getSmelterType() == 1 ? 10 : 5);
    }

    private int getSmelterType() {
        BlockState state = getBlockState();
        if (state.is(ModBlocks.SMELTER_THAUMIUM.get())) {
            return 1;
        }
        if (state.is(ModBlocks.SMELTER_VOID.get())) {
            return 2;
        }
        return smelterType;
    }

    public void setSmelterType(int type) {
        this.smelterType = Math.max(0, Math.min(2, type));
    }

    // ==================== Container ====================

    @Override
    public int getContainerSize() {
        return 2;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    public static boolean isItemFuel(ItemStack stack) {
        return stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING) > 0;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_INPUT) {
            // Only accept items that have aspects
            AspectList aspects = getItemAspects(stack);
            return aspects != null && aspects.size() > 0;
        }
        return slot == SLOT_FUEL && isItemFuel(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction face) {
        return switch (face) {
            case DOWN -> SLOTS_BOTTOM;
            case UP -> SLOTS_TOP;
            default -> SLOTS_SIDES;
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
        return face != Direction.UP && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
        // Only allow extracting buckets from fuel slot
        return face != Direction.UP || slot != SLOT_FUEL || stack.getItem() == Items.BUCKET;
    }

    public net.neoforged.neoforge.items.IItemHandler getItemHandler(net.minecraft.core.Direction side) {
        if (remove) return null;
        if (side == null) return itemHandlers[0].orElse(null);
        return itemHandlers[side.ordinal()].orElse(null);
    }



    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == 1) {
            return true;
        }
        return super.triggerEvent(id, type);
    }

    // ==================== GUI Helpers ====================

    public int getCookProgressScaled(int scale) {
        if (smeltTime <= 0) smeltTime = 1;
        return furnaceCookTime * scale / smeltTime;
    }

    public int getVisScaled(int scale) {
        return vis * scale / maxVis;
    }

    public int getBurnTimeRemainingScaled(int scale) {
        if (currentItemBurnTime == 0) currentItemBurnTime = 200;
        return furnaceBurnTime * scale / currentItemBurnTime;
    }

    public boolean isBurning() {
        return furnaceBurnTime > 0;
    }

    // ==================== MenuProvider ====================

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.thaumcraft.smelter");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SmelterMenu(containerId, playerInventory, this);
    }
}
