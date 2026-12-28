package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.capabilities.Capabilities;
import thaumcraft.common.lib.utils.LazyOptional;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.blocks.crafting.BlockThaumatorium;
import thaumcraft.common.blocks.devices.BlockBrainBox;
import thaumcraft.common.blocks.misc.BlockNitor;
import thaumcraft.common.lib.crafting.CrucibleRecipeType;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.menu.ThaumatoriumMenu;
import thaumcraft.common.tiles.TileThaumcraftInventory;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModRecipeTypes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;

/**
 * Automated crucible crafter. Players queue recipes in the GUI; the machine
 * crafts a queued recipe only when the catalyst in the input slot matches.
 *
 * Heat is required two blocks down (below the supporting crucible). Brain boxes
 * facing the machine raise the queue size by 2 each. Redstone pauses crafting.
 * Essentia is pulled only for the currently needed aspect.
 */
public class TileThaumatorium extends TileThaumcraftInventory implements IAspectSource, IEssentiaTransport, WorldlyContainer, MenuProvider {

    public static final int INPUT_SLOT = 0;
    private static final int[] SLOTS = { INPUT_SLOT };

    public AspectList essentia = new AspectList();
    public ArrayList<Integer> recipeHash = new ArrayList<>();
    public ArrayList<AspectList> recipeEssentia = new ArrayList<>();
    public ArrayList<String> recipePlayer = new ArrayList<>();
    public int currentCraft = -1;
    public int maxRecipes = 1;
    public Aspect currentSuction = null;
    public ArrayList<CrucibleRecipeType> recipes = new ArrayList<>();

    private int venting = 0;
    private int counter = 0;
    private boolean heated = false;
    @Nullable
    private CrucibleRecipeType currentRecipe = null;

    private final LazyOptional<? extends net.neoforged.neoforge.items.IItemHandler>[] itemHandlers =
            new net.neoforged.neoforge.items.wrapper.SidedInvWrapper[] {
            new SidedInvWrapper(this, Direction.DOWN),
            new SidedInvWrapper(this, Direction.UP),
            new SidedInvWrapper(this, Direction.NORTH),
            new SidedInvWrapper(this, Direction.SOUTH),
            new SidedInvWrapper(this, Direction.WEST),
            new SidedInvWrapper(this, Direction.EAST)
    };

    public TileThaumatorium(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 1);
    }

    public TileThaumatorium(BlockPos pos, BlockState state) {
        this(ModBlockEntities.THAUMATORIUM.get(), pos, state);
    }

    /**
     * Stable recipe identity shared by client and server. Original TC6 used
     * CrucibleRecipe.hash; 1.20 recipes are identified by ResourceLocation.
     */
    public static int hashOf(CrucibleRecipeType recipe) {
        return recipe.getId().hashCode();
    }

    @Nullable
    public static CrucibleRecipeType findRecipeByHash(@Nullable Level level, int hash) {
        if (level == null) {
            return null;
        }
        for (var holder : level.getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType<thaumcraft.common.lib.crafting.CrucibleRecipeType>) (net.minecraft.world.item.crafting.RecipeType<?>) ModRecipeTypes.CRUCIBLE.get())) {
            var recipe = holder.value();
            if (recipe instanceof CrucibleRecipeType crucible && hashOf(crucible) == hash) {
                return crucible;
            }
        }
        return null;
    }

    // ==================== NBT ====================

    @Override
    protected void writeSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeSyncNBT(tag, registries);
        essentia.writeToNBT(tag);
        tag.putByte("maxrec", (byte) maxRecipes);
        int[] hashes = new int[recipeHash.size()];
        for (int i = 0; i < recipeHash.size(); i++) {
            hashes[i] = recipeHash.get(i);
        }
        tag.putIntArray("recipes", hashes);
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.readSyncNBT(tag, registries);
        essentia = new AspectList();
        essentia.readFromNBT(tag);
        maxRecipes = tag.contains("maxrec") ? tag.getByte("maxrec") : 1;
        recipeEssentia = new ArrayList<>();
        recipeHash = new ArrayList<>();
        recipePlayer = new ArrayList<>();
        int[] hashes = tag.getIntArray("recipes");
        for (int hash : hashes) {
            CrucibleRecipeType recipe = findRecipeByHash(level, hash);
            recipeHash.add(hash);
            recipePlayer.add("");
            recipeEssentia.add(recipe != null ? recipe.getAspects().copy() : new AspectList());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag players = new ListTag();
        for (String name : recipePlayer) {
            players.add(StringTag.valueOf(name == null ? "" : name));
        }
        tag.put("OutputPlayer", players);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("OutputPlayer", Tag.TAG_LIST)) {
            ListTag players = tag.getList("OutputPlayer", Tag.TAG_STRING);
            for (int i = 0; i < players.size() && i < recipePlayer.size(); i++) {
                recipePlayer.set(i, players.getString(i));
            }
        }
    }

    // ==================== Tick ====================

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileThaumatorium tile) {
        if (tile.counter == 0 || tile.counter % 40 == 0) {
            tile.heated = tile.checkHeat();
            tile.getUpgrades();
        }
        tile.counter++;

        if (tile.heated && !tile.gettingPower() && tile.counter % 5 == 0
                && tile.recipeHash != null && !tile.recipeHash.isEmpty()) {
            if (tile.getItem(INPUT_SLOT).isEmpty()) {
                tile.currentSuction = null;
                return;
            }
            if (tile.currentCraft < 0 || tile.currentCraft >= tile.recipeHash.size()
                    || tile.currentRecipe == null
                    || !tile.currentRecipe.catalystMatches(tile.getItem(INPUT_SLOT))) {
                tile.currentCraft = -1;
                tile.currentRecipe = null;
                for (int a = 0; a < tile.recipeHash.size(); a++) {
                    CrucibleRecipeType recipe = findRecipeByHash(level, tile.recipeHash.get(a));
                    if (recipe != null && recipe.catalystMatches(tile.getItem(INPUT_SLOT))) {
                        tile.currentCraft = a;
                        tile.currentRecipe = recipe;
                        if (a < tile.recipeEssentia.size()) {
                            tile.recipeEssentia.set(a, recipe.getAspects().copy());
                        }
                        break;
                    }
                }
            }
            if (tile.currentCraft < 0 || tile.currentCraft >= tile.recipeHash.size() || tile.currentRecipe == null) {
                tile.currentSuction = null;
                return;
            }
            boolean done = true;
            tile.currentSuction = null;
            AspectList needed = tile.currentCraft < tile.recipeEssentia.size()
                    ? tile.recipeEssentia.get(tile.currentCraft)
                    : tile.currentRecipe.getAspects();
            for (Aspect aspect : needed.getAspectsSortedByName()) {
                if (tile.essentia.getAmount(aspect) < needed.getAmount(aspect)) {
                    tile.currentSuction = aspect;
                    done = false;
                    break;
                }
            }
            if (done) {
                tile.completeRecipe();
            } else if (tile.currentSuction != null) {
                tile.fill();
            }
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileThaumatorium tile) {
        if (tile.venting > 0) {
            tile.venting--;
            Direction facing = tile.getFacing();
            float fx = 0.1f - level.random.nextFloat() * 0.2f;
            float fz = 0.1f - level.random.nextFloat() * 0.2f;
            float fy = 0.1f - level.random.nextFloat() * 0.2f;
            float fx2 = 0.1f - level.random.nextFloat() * 0.2f;
            float fz2 = 0.1f - level.random.nextFloat() * 0.2f;
            float fy2 = 0.1f - level.random.nextFloat() * 0.2f;
            // Vanilla particles only: common tiles must not load client FX classes.
            level.addParticle(ParticleTypes.SMOKE,
                    pos.getX() + 0.5f + fx + facing.getStepX() / 2.0f,
                    pos.getY() + 0.5f + fy,
                    pos.getZ() + 0.5f + fz + facing.getStepZ() / 2.0f,
                    facing.getStepX() / 4.0f + fx2,
                    fy2,
                    facing.getStepZ() / 4.0f + fz2);
        }
    }

    boolean checkHeat() {
        if (level == null) {
            return false;
        }
        BlockState heat = level.getBlockState(worldPosition.below(2));
        return heat.getFluidState().is(Fluids.LAVA)
                || heat.getFluidState().is(Fluids.FLOWING_LAVA)
                || heat.is(Blocks.LAVA)
                || heat.is(Blocks.FIRE)
                || heat.is(Blocks.SOUL_FIRE)
                || heat.is(Blocks.MAGMA_BLOCK)
                || heat.getBlock() instanceof BlockNitor;
    }

    public ItemStack getCurrentOutputRecipe() {
        if (currentCraft >= 0 && recipeHash != null && currentCraft < recipeHash.size()) {
            CrucibleRecipeType recipe = findRecipeByHash(level, recipeHash.get(currentCraft));
            if (recipe != null) {
                return recipe.getResultItem();
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Output of a queued recipe at the given index, used by the renderer to
     * cycle displayed results.
     */
    public ItemStack getQueuedOutput(int index) {
        if (recipeHash == null || index < 0 || index >= recipeHash.size()) {
            return ItemStack.EMPTY;
        }
        CrucibleRecipeType recipe = findRecipeByHash(level, recipeHash.get(index));
        return recipe != null ? recipe.getResultItem() : ItemStack.EMPTY;
    }

    private void completeRecipe() {
        if (level == null || currentRecipe == null || currentCraft < 0 || currentCraft >= recipeHash.size()) {
            return;
        }
        if (!currentRecipe.matchesCrucible(essentia, getItem(INPUT_SLOT))) {
            return;
        }
        ItemStack consumed = removeItem(INPUT_SLOT, 1);
        if (consumed.isEmpty()) {
            return;
        }

        essentia = new AspectList();
        ItemStack dropped = currentRecipe.getResultItem();
        if (currentCraft < recipePlayer.size()) {
            String name = recipePlayer.get(currentCraft);
            if (name != null && !name.isEmpty() && level.getServer() != null) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayerByName(name);
                if (player != null) {
                    NeoForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player, dropped.copy(), this));
                }
            }
        }
        InventoryUtils.ejectStackAt(level, worldPosition, getFacing(), dropped);
        level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                0.25f, 2.6f + (level.random.nextFloat() - level.random.nextFloat()) * 0.8f);
        level.blockEvent(worldPosition, getBlockState().getBlock(), 0, 0);
        currentCraft = -1;
        currentRecipe = null;
        currentSuction = null;
        markDirtyAndSync();
    }

    void fill() {
        if (level == null || currentSuction == null) {
            return;
        }
        Direction facing = getFacing();
        for (int y = 0; y <= 1; y++) {
            for (Direction dir : Direction.values()) {
                if (dir == facing || dir == Direction.DOWN) {
                    continue;
                }
                if (y == 0 && dir == Direction.UP) {
                    continue;
                }
                BlockEntity te = ThaumcraftApiHelper.getConnectableTile(level, worldPosition.above(y), dir);
                if (te instanceof IEssentiaTransport ic) {
                    Direction opposite = dir.getOpposite();
                    if (ic.getEssentiaAmount(opposite) > 0
                            && ic.getSuctionAmount(opposite) < getSuctionAmount(null)
                            && getSuctionAmount(null) >= ic.getMinimumSuction()) {
                        int ess = ic.takeEssentia(currentSuction, 1, opposite);
                        if (ess > 0) {
                            addToContainer(currentSuction, ess);
                            return;
                        }
                    }
                }
            }
        }
    }

    public boolean gettingPower() {
        if (level == null) {
            return false;
        }
        return level.hasNeighborSignal(worldPosition)
                || level.hasNeighborSignal(worldPosition.below())
                || level.hasNeighborSignal(worldPosition.above());
    }

    public void getUpgrades() {
        if (level == null) {
            return;
        }
        Direction facing = getFacing();
        int mr = 1;
        for (int yy = 0; yy <= 1; yy++) {
            for (Direction dir : Direction.values()) {
                if (dir == Direction.DOWN || dir == facing) {
                    continue;
                }
                BlockPos bp = worldPosition.offset(dir.getStepX(), yy + dir.getStepY(), dir.getStepZ());
                BlockState bs = level.getBlockState(bp);
                if (bs.is(ModBlocks.BRAIN_BOX.get())
                        && bs.hasProperty(BlockBrainBox.FACING)
                        && bs.getValue(BlockBrainBox.FACING) == dir.getOpposite()) {
                    mr += 2;
                }
            }
        }
        if (mr != maxRecipes) {
            maxRecipes = mr;
            while (recipeHash.size() > maxRecipes) {
                int last = recipeHash.size() - 1;
                recipeHash.remove(last);
                if (last < recipeEssentia.size()) {
                    recipeEssentia.remove(last);
                }
                if (last < recipePlayer.size()) {
                    recipePlayer.remove(last);
                }
            }
            currentCraft = -1;
            currentRecipe = null;
            markDirtyAndSync();
        }
    }

    public boolean stillValid(Player player) {
        if (level == null || player == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    public Direction getFacing() {
        BlockState state = getBlockState();
        if (state.hasProperty(BlockThaumatorium.FACING)) {
            return state.getValue(BlockThaumatorium.FACING);
        }
        return Direction.NORTH;
    }

    /**
     * Rebuild the list of recipes shown in the GUI for this player.
     * Includes recipes whose catalyst matches the input and whose research is
     * known, plus any already-queued recipes.
     */
    public void updateRecipes(Player player) {
        recipes.clear();
        if (level == null || player == null) {
            return;
        }
        ItemStack catalyst = getItem(INPUT_SLOT);
        if (catalyst.isEmpty()) {
            return;
        }
        ArrayList<CrucibleRecipeType> recipesTemp = new ArrayList<>();
        for (var holder : level.getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType<thaumcraft.common.lib.crafting.CrucibleRecipeType>) (net.minecraft.world.item.crafting.RecipeType<?>) ModRecipeTypes.CRUCIBLE.get())) {
            var raw = holder.value();
            if (!(raw instanceof CrucibleRecipeType creps)) {
                continue;
            }
            boolean known = creps.getResearch() == null || creps.getResearch().isEmpty()
                    || ThaumcraftCapabilities.knowsResearchStrict(player, creps.getResearch());
            if (known && creps.catalystMatches(catalyst)) {
                recipesTemp.add(creps);
            } else if (recipeHash != null && recipeHash.contains(hashOf(creps))) {
                recipesTemp.add(creps);
            }
        }
        recipesTemp.sort(Comparator.comparing(r -> r.getResultItem().getHoverName().getString()));
        recipes = recipesTemp;
    }

    /**
     * Queued hashes that are not in the currently displayed recipe list come
     * first, then the displayed recipes. Matches GuiThaumatorium paging.
     */
    public ArrayList<Integer> generateRecipeHashlist() {
        ArrayList<Integer> hashList = new ArrayList<>();
        outer:
        for (int hash : recipeHash) {
            for (CrucibleRecipeType cr : recipes) {
                if (hashOf(cr) == hash) {
                    continue outer;
                }
            }
            hashList.add(hash);
        }
        for (CrucibleRecipeType cr : recipes) {
            hashList.add(hashOf(cr));
        }
        return hashList;
    }

    /**
     * Toggle queue membership for a recipe hash. Used by the selection packet.
     */
    public boolean toggleRecipe(Player player, int hash) {
        if (level == null || player == null) {
            return false;
        }
        for (int i = 0; i < recipeHash.size(); i++) {
            if (recipeHash.get(i) == hash) {
                recipeHash.remove(i);
                if (i < recipeEssentia.size()) {
                    recipeEssentia.remove(i);
                }
                if (i < recipePlayer.size()) {
                    recipePlayer.remove(i);
                }
                currentCraft = -1;
                currentRecipe = null;
                currentSuction = null;
                markDirtyAndSync();
                return true;
            }
        }
        if (recipeHash.size() >= maxRecipes) {
            return false;
        }
        updateRecipes(player);
        CrucibleRecipeType selected = null;
        for (CrucibleRecipeType cr : recipes) {
            if (hashOf(cr) == hash) {
                selected = cr;
                break;
            }
        }
        if (selected == null) {
            selected = findRecipeByHash(level, hash);
            if (selected == null || !selected.catalystMatches(getItem(INPUT_SLOT))) {
                return false;
            }
            String research = selected.getResearch();
            if (research != null && !research.isEmpty()
                    && !ThaumcraftCapabilities.knowsResearchStrict(player, research)) {
                return false;
            }
        }
        recipeEssentia.add(selected.getAspects().copy());
        recipePlayer.add(player.getGameProfile().getName());
        recipeHash.add(hashOf(selected));
        markDirtyAndSync();
        return true;
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id >= 0) {
            if (level != null && level.isClientSide) {
                venting = 7;
            }
            return true;
        }
        return super.triggerEvent(id, type);
    }

    // ==================== IAspectSource ====================

    @Override
    public AspectList getAspects() {
        return essentia;
    }

    @Override
    public void setAspects(AspectList aspects) {
        this.essentia = aspects;
    }

    @Override
    public int addToContainer(Aspect tag, int amt) {
        if (currentRecipe == null) {
            return amt;
        }
        int ce = currentRecipe.getAspects().getAmount(tag) - essentia.getAmount(tag);
        if (ce <= 0) {
            return amt;
        }
        int add = Math.min(ce, amt);
        essentia.add(tag, add);
        markDirtyAndSync();
        return amt - add;
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amt) {
        if (essentia.getAmount(tag) >= amt) {
            essentia.remove(tag, amt);
            markDirtyAndSync();
            return true;
        }
        return false;
    }

    @Override
    public boolean takeFromContainer(AspectList list) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amt) {
        return essentia.getAmount(tag) >= amt;
    }

    @Override
    public boolean doesContainerContain(AspectList list) {
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return essentia.getAmount(tag);
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    @Override
    public boolean isBlocked() {
        return false;
    }

    // ==================== IEssentiaTransport ====================

    @Override
    public boolean isConnectable(Direction face) {
        return face != getFacing();
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face != getFacing();
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return false;
    }

    @Override
    public void setSuction(Aspect aspect, int amount) {
        currentSuction = aspect;
    }

    @Override
    public Aspect getSuctionType(Direction face) {
        return currentSuction;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return currentSuction != null ? 128 : 0;
    }

    @Override
    public Aspect getEssentiaType(Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return 0;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, Direction face) {
        return canOutputTo(face) && takeFromContainer(aspect, amount) ? amount : 0;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, Direction face) {
        return canInputFrom(face) ? amount - addToContainer(aspect, amount) : 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ==================== WorldlyContainer ====================

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
        return index == INPUT_SLOT;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return index == INPUT_SLOT;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT_SLOT;
    }

    public net.neoforged.neoforge.items.IItemHandler getItemHandler(net.minecraft.core.Direction side) {
        if (remove) return null;
        if (side == null) return itemHandlers[0].orElse(null);
        return itemHandlers[side.ordinal()].orElse(null);
    }

    // ==================== Capabilities ====================



    // ==================== Compatibility getters ====================

    public AspectList getStoredAspects() {
        return essentia;
    }

    public boolean isCrafting() {
        return currentCraft >= 0 && currentSuction == null && heated;
    }

    @Nullable
    public ItemStack getRecipeResult() {
        ItemStack out = getCurrentOutputRecipe();
        return out.isEmpty() ? null : out;
    }

    // ==================== MenuProvider ====================

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.thaumcraft.thaumatorium");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        updateRecipes(player);
        return new ThaumatoriumMenu(containerId, playerInventory, this);
    }
}
