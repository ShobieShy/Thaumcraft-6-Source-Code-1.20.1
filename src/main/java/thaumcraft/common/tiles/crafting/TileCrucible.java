package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.blocks.misc.BlockNitor;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.lib.crafting.CrucibleRecipeType;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.common.tiles.devices.TileBellows;
import thaumcraft.init.ModBlockEntities;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Crucible tile entity - melts items into their aspects and performs crucible crafting.
 * Requires heat from below (lava, fire, nitor, magma block).
 * Can accept water via fluid handlers.
 */
public class TileCrucible extends TileThaumcraft implements IAspectContainer {

    public static final int MAX_ASPECTS = 500;
    public static final int TANK_CAPACITY = 1000;
    private static final Direction[] BELLOWS_DIRS = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);

    public short heat = 0;
    public AspectList aspects = new AspectList();

    private final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        public boolean isFluidValid(FluidStack stack) {
            return stack.getFluid() == Fluids.WATER;
        }

        @Override
        protected void onContentsChanged() {
            markDirtyAndSync();
        }
    };
    private final LazyOptional<IFluidHandler> fluidHandler = LazyOptional.of(() -> tank);

    private int bellows = -1;
    private long tickCounter = 0;
    private int collisionDelay = 0;

    public TileCrucible(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRUCIBLE.get(), pos, state);
    }

    // ==================== NBT ====================

    @Override
    protected void writeSyncNBT(CompoundTag tag) {
        super.writeSyncNBT(tag);
        tag.putShort("Heat", heat);
        tank.writeToNBT(tag);
        aspects.writeToNBT(tag);
    }

    @Override
    protected void readSyncNBT(CompoundTag tag) {
        super.readSyncNBT(tag);
        heat = tag.getShort("Heat");
        tank.readFromNBT(tag);
        aspects.readFromNBT(tag);
    }

    // ==================== Tick ====================

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileCrucible tile) {
        tile.tickCounter++;
        int prevHeat = tile.heat;

        if (tile.bellows < 0 || tile.tickCounter % 100 == 0) {
            tile.bellows = TileBellows.getBellows(level, pos, BELLOWS_DIRS);
        }

        // Check for heat source below
        if (tile.tank.getFluidAmount() > 0) {
            BlockState below = level.getBlockState(pos.below());
            if (tile.isHeatSource(below)) {
                if (tile.heat < 200) {
                    int heatGain = 1 + Math.max(0, tile.bellows);
                    tile.heat = (short) Math.min(200, tile.heat + heatGain);
                    if (prevHeat < 151 && tile.heat >= 151) {
                        tile.markDirtyAndSync();
                    }
                }
            } else if (tile.heat > 0) {
                tile.heat--;
                if (tile.heat == 149) {
                    tile.markDirtyAndSync();
                }
            }
        } else if (tile.heat > 0) {
            tile.heat--;
        }

        // Spill excess aspects as flux
        if (tile.aspects.visSize() > MAX_ASPECTS) {
            tile.spillRandom();
        }

        // Periodically spill aspects even under limit
        if (tile.tickCounter >= 100) {
            tile.spillRandom();
            tile.tickCounter = 0;
        }
    }

    private boolean isHeatSource(BlockState state) {
        // Check for lava, fire, magma block, or nitor
        return state.is(Blocks.LAVA) ||
               state.is(Blocks.FIRE) ||
               state.is(Blocks.SOUL_FIRE) ||
               state.is(Blocks.MAGMA_BLOCK) ||
               state.getBlock() instanceof BlockNitor;
    }

    public boolean canDamageEntities() {
        collisionDelay++;
        if (collisionDelay < 10) {
            return false;
        }
        collisionDelay = 0;
        return isHeated() && tank.getFluidAmount() > 0;
    }

    // ==================== Smelting ====================

    /**
     * Attempt to smelt an item dropped into the crucible.
     */
    public void attemptSmelt(ItemEntity itemEntity) {
        if (level == null || level.isClientSide) return;
        if (heat < 151 || tank.getFluidAmount() <= 0) return;

        ItemStack stack = itemEntity.getItem();
        Player player = resolveThrowingPlayer(itemEntity);
        ItemStack result = attemptSmelt(stack, player);
        if (result == null || result.isEmpty()) {
            itemEntity.discard();
        } else {
            itemEntity.setItem(result);
        }
    }

    /**
     * Attempt to smelt an item stack.
     * Returns remaining items, or null if fully consumed.
     */
    public ItemStack attemptSmelt(ItemStack item, String username) {
        return attemptSmelt(item, resolvePlayerByName(username));
    }

    public ItemStack attemptSmelt(ItemStack item, @Nullable Player player) {
        if (level == null || item == null || item.isEmpty()) return item;

        boolean itemChanged = false;
        boolean craftDone = false;
        int remaining = item.getCount();

        for (int i = 0; i < item.getCount(); i++) {
            ItemStack sample = item.copy();
            sample.setCount(1);

            CrucibleRecipeType recipe = ThaumcraftCraftingManager.findMatchingCrucibleRecipe(aspects, sample, player, level);

            if (recipe != null && tank.getFluidAmount() > 0) {
                aspects = recipe.removeMatchingAspects(aspects);
                tank.drain(50, IFluidHandler.FluidAction.EXECUTE);

                ItemStack crafted = recipe.assemble(null, level.registryAccess());
                ejectItem(crafted);

                remaining--;
                itemChanged = true;
                craftDone = true;
                tickCounter = -250;
            } else {
                AspectList itemAspects = getItemAspects(sample);
                if (itemAspects != null && itemAspects.size() > 0) {
                    for (Aspect aspect : itemAspects.getAspects()) {
                        aspects.add(aspect, itemAspects.getAmount(aspect));
                    }
                    remaining--;
                    itemChanged = true;
                    tickCounter = -150;

                    level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                            SoundSource.BLOCKS, 0.2f, 1.0f + level.random.nextFloat() * 0.4f);
                } else {
                    break;
                }
            }
        }

        if (craftDone) {
            level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.BLOCKS, 0.5f, 1.0f);
        }

        if (itemChanged) {
            markDirtyAndSync();
        }

        if (remaining <= 0) {
            return null;
        }

        ItemStack result = item.copy();
        result.setCount(remaining);
        return result;
    }

    private void ejectItem(ItemStack items) {
        if (level == null || items.isEmpty()) {
            return;
        }
        boolean first = true;
        ItemStack remaining = items.copy();
        do {
            ItemStack spitout = remaining.copy();
            if (spitout.getCount() > spitout.getMaxStackSize()) {
                spitout.setCount(spitout.getMaxStackSize());
            }
            remaining.shrink(spitout.getCount());
            EntitySpecialItem entity = new EntitySpecialItem(level,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.71, worldPosition.getZ() + 0.5, spitout);
            entity.setDeltaMovement(
                    first ? 0.0 : (level.random.nextFloat() - level.random.nextFloat()) * 0.01f,
                    0.075,
                    first ? 0.0 : (level.random.nextFloat() - level.random.nextFloat()) * 0.01f
            );
            level.addFreshEntity(entity);
            first = false;
        } while (remaining.getCount() > 0);
    }

    @Nullable
    private Player resolveThrowingPlayer(ItemEntity itemEntity) {
        Entity owner = itemEntity.getOwner();
        if (owner instanceof Player player) {
            return player;
        }

        UUID ownerId = readEntityUuid(itemEntity, "Owner");
        if (ownerId == null) {
            ownerId = readEntityUuid(itemEntity, "Thrower");
        }
        if (ownerId != null) {
            Player byUuid = findPlayer(ownerId);
            if (byUuid != null) {
                return byUuid;
            }
        }

        CompoundTag data = itemEntity.getPersistentData();
        if (data.contains("thrower")) {
            String thrower = data.getString("thrower");
            Player byName = resolvePlayerByName(thrower);
            if (byName != null) {
                return byName;
            }
            try {
                return findPlayer(UUID.fromString(thrower));
            } catch (IllegalArgumentException ignored) {
                // thrower was a player name, already handled
            }
        }
        return null;
    }

    @Nullable
    private UUID readEntityUuid(ItemEntity itemEntity, String key) {
        CompoundTag tag = new CompoundTag();
        itemEntity.saveWithoutId(tag);
        if (tag.hasUUID(key)) {
            return tag.getUUID(key);
        }
        return null;
    }

    @Nullable
    private Player findPlayer(UUID uuid) {
        if (level == null) {
            return null;
        }
        Player player = level.getPlayerByUUID(uuid);
        if (player != null) {
            return player;
        }
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getServer().getPlayerList().getPlayer(uuid);
        }
        return null;
    }

    @Nullable
    private Player resolvePlayerByName(@Nullable String username) {
        if (level == null || username == null || username.isEmpty()) {
            return null;
        }
        if (level instanceof ServerLevel serverLevel) {
            Player byProfile = serverLevel.getServer().getPlayerList().getPlayerByName(username);
            if (byProfile != null) {
                return byProfile;
            }
        }
        for (Player player : level.players()) {
            if (player.getGameProfile().getName().equals(username) || player.getName().getString().equals(username)) {
                return player;
            }
        }
        return null;
    }

    /**
     * Get aspects from an item using the crafting manager.
     */
    private AspectList getItemAspects(ItemStack item) {
        return ThaumcraftCraftingManager.getObjectTags(item);
    }

    /**
     * Spill a random aspect from the crucible as flux.
     */
    public void spillRandom() {
        if (level == null || aspects.size() <= 0) return;

        Aspect[] aspectArray = aspects.getAspects();
        if (aspectArray.length > 0) {
            Aspect toSpill = aspectArray[level.random.nextInt(aspectArray.length)];
            aspects.remove(toSpill, 1);

            // Flux pollutes more than regular aspects
            float pollution = (toSpill == Aspect.FLUX) ? 1.0f : 0.25f;
            AuraHelper.polluteAura(level, worldPosition, pollution, true);
        }
        markDirtyAndSync();
    }

    /**
     * Dump all contents of the crucible as flux.
     */
    public void spillAll() {
        if (level == null) return;

        int total = aspects.visSize();
        if (tank.getFluidAmount() > 0 || total > 0) {
            tank.drain(TANK_CAPACITY, IFluidHandler.FluidAction.EXECUTE);
            AuraHelper.polluteAura(level, worldPosition, total * 0.25f, true);

            int flux = aspects.getAmount(Aspect.FLUX);
            if (flux > 0) {
                AuraHelper.polluteAura(level, worldPosition, flux * 0.75f, false);
            }

            aspects = new AspectList();
            markDirtyAndSync();
        }
    }

    // ==================== IAspectContainer ====================

    @Override
    public AspectList getAspects() {
        return aspects;
    }

    @Override
    public void setAspects(AspectList aspects) {
        // Crucible doesn't allow direct setting
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        return 0; // Cannot add directly
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amount) {
        return false; // Cannot take directly
    }

    @Override
    public boolean takeFromContainer(AspectList list) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return aspects.getAmount(tag) >= amount;
    }

    @Override
    public boolean doesContainerContain(AspectList list) {
        for (Aspect a : list.getAspects()) {
            if (aspects.getAmount(a) >= list.getAmount(a)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return aspects.getAmount(tag);
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    // ==================== Fluid Handling ====================

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return fluidHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidHandler.invalidate();
    }

    public FluidTank getTank() {
        return tank;
    }

    public float getFluidHeight() {
        float base = 0.3f + 0.5f * (tank.getFluidAmount() / (float) TANK_CAPACITY);
        float extra = aspects.visSize() / (float) MAX_ASPECTS * (1.0f - base);
        float total = base + extra;
        return Math.min(total, 0.9999f);
    }

    // ==================== Rendering ====================

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 1, worldPosition.getZ() + 1);
    }

    public boolean isHeated() {
        return heat >= 151;
    }
}
