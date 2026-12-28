package thaumcraft.common.tiles.crafting;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.FocusModSplit;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.menu.FocalManipulatorMenu;
import thaumcraft.common.tiles.TileThaumcraftInventory;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModSounds;

import javax.annotation.Nullable;
import java.util.HashMap;

/**
 * TileFocalManipulator - Crafting station for creating and modifying foci.
 * 
 * Allows players to:
 * - Combine focus nodes into a spell configuration
 * - Name the focus
 * - Craft the focus using vis and crystal essences
 * 
 * Ported from 1.12.2
 */
public class TileFocalManipulator extends TileThaumcraftInventory implements MenuProvider {
    
    // Current vis being consumed during crafting
    public float vis = 0.0f;
    
    // Node data for the focus being constructed
    public HashMap<Integer, FocusElementNode> data = new HashMap<>();
    
    // Focus name
    public String focusName = "";
    
    // Internal tick counter
    private int ticks = 0;
    
    // Whether to gather aura this tick
    public boolean doGather = false;
    
    // Crafting costs
    public float visCost = 0.0f;
    public int xpCost = 0;
    
    // Crystal requirements (internal)
    private AspectList crystals = new AspectList();
    
    // Crystal requirements (synced to client for display)
    public AspectList crystalsSync = new AspectList();
    
    // Flag to reset GUI on client
    public boolean doGuiReset = false;
    
    public TileFocalManipulator(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FOCAL_MANIPULATOR.get(), pos, state, 1);
        syncedSlots = new int[] { 0 };
    }

    // ==================== MenuProvider ====================

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.thaumcraft.focal_manipulator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new FocalManipulatorMenu(containerId, playerInventory, this);
    }
    
    // ==================== NBT ====================
    
    @Override
    protected void writeSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeSyncNBT(tag, registries);
        tag.putFloat("vis", vis);
        tag.putString("focusName", focusName);
        crystalsSync.writeToNBT(tag, "crystals");
        
        // Serialize node data
        ListTag nodeList = new ListTag();
        for (FocusElementNode node : data.values()) {
            nodeList.add(node.serialize());
        }
        tag.put("nodes", nodeList);
    }
    
    @Override
    protected void readSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.readSyncNBT(tag, registries);
        vis = tag.getFloat("vis");
        focusName = tag.getString("focusName");
        crystalsSync = new AspectList();
        crystalsSync.readFromNBT(tag, "crystals");
        
        // Deserialize node data
        ListTag nodeList = tag.getList("nodes", Tag.TAG_COMPOUND);
        data.clear();
        for (int i = 0; i < nodeList.size(); i++) {
            CompoundTag nodeTag = nodeList.getCompound(i);
            FocusElementNode node = new FocusElementNode();
            node.deserialize(nodeTag);
            data.put(node.id, node);
        }
    }
    
    // ==================== Inventory ====================
    
    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack prev = getItem(slot);
        super.setItem(slot, stack);
        
        // Reset focus data when focus is changed
        if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, prev)) {
            if (level != null && level.isClientSide) {
                data.clear();
                doGuiReset = true;
            } else {
                vis = 0.0f;
                crystalsSync = new AspectList();
                setChanged();
                syncTile(false);
            }
        }
    }
    
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof ItemFocus;
    }
    
    // ==================== Tick ====================
    
    public static void serverTick(Level level, BlockPos pos, BlockState state, TileFocalManipulator tile) {
        tile.ticks++;
        boolean complete = false;
        
        if (tile.ticks % 20 == 0) {
            // Check if we should still be crafting
            if (tile.vis > 0.0f) {
                ItemStack focus = tile.getItem(0);
                if (focus.isEmpty() || !(focus.getItem() instanceof ItemFocus)) {
                    // Focus removed during craft - cancel
                    complete = true;
                    tile.vis = 0.0f;
                    level.playSound(null, pos, ModSounds.WAND_FAIL.get(), SoundSource.BLOCKS, 0.33f, 1.0f);
                }
            }
            
            // Consume vis during crafting
            if (!complete && tile.vis > 0.0f) {
                float amt = tile.spendAura(Math.min(20.0f, tile.vis));
                if (amt > 0.0f) {
                    level.blockEvent(pos, state.getBlock(), 5, 1);
                    tile.vis -= amt;
                    tile.syncTile(false);
                    tile.setChanged();
                }
                
                // Crafting complete
                if (tile.vis <= 0.0f) {
                    ItemStack focus = tile.getItem(0);
                    if (!focus.isEmpty() && focus.getItem() instanceof ItemFocus) {
                        complete = true;
                        tile.endCraft();
                    }
                }
            }
        }
        
        if (complete) {
            tile.vis = 0.0f;
            tile.syncTile(false);
            tile.setChanged();
        }
    }
    
    public static void clientTick(Level level, BlockPos pos, BlockState state, TileFocalManipulator tile) {
        tile.ticks++;
        
        // Visual effects during crafting
        if (tile.vis > 0.0f && level.random.nextFloat() < 0.5f) {
            thaumcraft.common.lib.utils.DistHelper.runWhenClient(() ->
                    thaumcraft.client.fx.FocusClientFx.manipulatorCraft(pos));
        }
    }
    
    // ==================== Aura Consumption ====================
    
    /**
     * Spend aura from surrounding chunks for crafting.
     * If arcane workbench charger is above, draws from wider area.
     */
    public float spendAura(float amount) {
        if (level == null) return 0.0f;
        
        if (level.getBlockState(worldPosition.above()).is(ModBlocks.ARCANE_WORKBENCH_CHARGER.get())) {
            float remaining = amount;
            float perChunk = amount / 9.0f;
            outer:
            for (int xx = -1; xx <= 1; xx++) {
                for (int zz = -1; zz <= 1; zz++) {
                    if (perChunk > remaining) {
                        perChunk = remaining;
                    }
                    remaining -= AuraHandler.drainVis(level, worldPosition.offset(xx * 16, 0, zz * 16), perChunk, false);
                    if (remaining <= 0.0f) {
                        break outer;
                    }
                }
            }
            return amount - remaining;
        }

        return AuraHandler.drainVis(level, worldPosition, amount, false);
    }
    
    // ==================== Focus Generation ====================
    
    /**
     * Generate a FocusPackage from the current node data.
     */
    private FocusPackage generateFocus() {
        if (data == null || data.isEmpty()) {
            return null;
        }
        
        FocusPackage core = new FocusPackage();
        int totalComplexity = 0;
        HashMap<String, Integer> compCount = new HashMap<>();
        
        // Calculate complexity with multipliers for duplicate nodes
        for (FocusElementNode node : data.values()) {
            if (node.node != null) {
                int count = compCount.getOrDefault(node.node.getKey(), 0) + 1;
                node.complexityMultiplier = 0.5f * (count + 1);
                compCount.put(node.node.getKey(), count);
                totalComplexity += (int)(node.node.getComplexity() * node.complexityMultiplier);
            }
        }
        
        core.setComplexity(totalComplexity);
        
        // Build the focus tree starting from root node (id 0)
        FocusElementNode root = data.get(0);
        if (root != null) {
            traverseChildren(core, root);
        }
        
        return core;
    }
    
    /**
     * Recursively traverse and add child nodes to the focus package.
     */
    private void traverseChildren(FocusPackage currentPackage, FocusElementNode currentNode) {
        if (currentPackage == null || currentNode == null) {
            return;
        }
        
        currentPackage.addNode(currentNode.node);
        
        if (currentNode.children == null || currentNode.children.length == 0) {
            return;
        }
        
        if (currentNode.children.length == 1) {
            // Single child - continue same package
            traverseChildren(currentPackage, data.get(currentNode.children[0]));
        } else {
            // Multiple children - split node
            if (currentNode.node instanceof FocusModSplit splitNode) {
                splitNode.getSplitPackages().clear();
                for (int childId : currentNode.children) {
                    FocusPackage splitPackage = new FocusPackage();
                    traverseChildren(splitPackage, data.get(childId));
                    splitNode.getSplitPackages().add(splitPackage);
                }
            }
        }
    }
    
    // ==================== Crafting ====================
    
    /**
     * Complete the focus crafting process.
     */
    public void endCraft() {
        vis = 0.0f;
        ItemStack focus = getItem(0);
        
        if (!focus.isEmpty() && focus.getItem() instanceof ItemFocus) {
            FocusPackage core = generateFocus();
            if (core != null && level != null) {
                level.playSound(null, worldPosition, ModSounds.WAND.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
                
                // Remove color override if any
                if (ItemStackData.hasTag(focus)) {
                    ItemStackData.getTag(focus).remove("color");
                }
                
                // Set name and package
                focus.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(focusName));
                ItemFocus.setPackage(focus, core);
                
                setItem(0, focus);
                crystalsSync = new AspectList();
                data.clear();
                syncTile(false);
                setChanged();
            }
        }
    }
    
    /**
     * Start the focus crafting process.
     * @param id Unused (legacy)
     * @param player The crafting player
     * @return true if crafting started successfully
     */
    public boolean startCraft(int id, Player player) {
        if (level == null || level.isClientSide) return false;
        if (data == null || data.isEmpty() || vis > 0.0f) return false;
        
        ItemStack focus = getItem(0);
        if (focus.isEmpty() || !(focus.getItem() instanceof ItemFocus focusItem)) {
            return false;
        }
        
        int maxComplexity = focusItem.getMaxComplexity();
        int totalComplexity = 0;
        crystals = new AspectList();
        HashMap<String, Integer> compCount = new HashMap<>();
        
        // Validate all nodes and calculate costs
        for (FocusElementNode node : data.values()) {
            if (node.node == null) {
                return false;
            }
            
            // Check player knows the research
            if (!ThaumcraftCapabilities.knowsResearchStrict(player, node.node.getResearch())) {
                return false;
            }
            
            // Calculate complexity with multiplier
            int count = compCount.getOrDefault(node.node.getKey(), 0) + 1;
            node.complexityMultiplier = 0.5f * (count + 1);
            compCount.put(node.node.getKey(), count);
            totalComplexity += (int)(node.node.getComplexity() * node.complexityMultiplier);
            
            // Track crystal requirements
            if (node.node.getAspect() != null) {
                crystals.add(node.node.getAspect(), 1);
            }
        }
        
        // Calculate vis and XP costs
        vis = (float)(totalComplexity * 10 + maxComplexity / 5);
        xpCost = (int)Math.max(1, Math.round(Math.sqrt(totalComplexity)));
        
        // Check XP
        if (!player.getAbilities().instabuild && player.experienceLevel < xpCost) {
            vis = 0.0f;
            return false;
        }
        
        // Consume XP
        if (!player.getAbilities().instabuild) {
            player.giveExperienceLevels(-xpCost);
        }
        
        // Check and consume crystals
        if (crystals.getAspects().length > 0) {
            // Verify player has all crystals (vis crystals or crystal essences of the required aspect)
            for (Aspect aspect : crystals.getAspects()) {
                if (!playerHasCrystal(player, aspect, crystals.getAmount(aspect))) {
                    vis = 0.0f;
                    return false;
                }
            }

            // Consume crystals
            for (Aspect aspect : crystals.getAspects()) {
                consumePlayerCrystal(player, aspect, crystals.getAmount(aspect));
            }
            
            crystalsSync = crystals.copy();
        }
        
        setChanged();
        syncTile(false);
        level.playSound(null, worldPosition, ModSounds.CRAFT_START.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        return true;
    }
    
    /**
     * Check if player has the required item.
     */
    private boolean playerHasItem(Player player, ItemStack required) {
        int needed = required.getCount();
        for (ItemStack stack : player.getInventory().items) {
            if (ItemStack.isSameItem(stack, required)) {
                needed -= stack.getCount();
                if (needed <= 0) return true;
            }
        }
        return false;
    }

    private boolean playerHasCrystal(Player player, Aspect aspect, int amount) {
        int needed = amount;
        for (ItemStack stack : player.getInventory().items) {
            if (ThaumcraftApiHelper.isCrystalWithAspect(stack, aspect)) {
                needed -= stack.getCount();
                if (needed <= 0) {
                    return true;
                }
            }
        }
        return false;
    }
    
    /**
     * Consume item from player inventory.
     */
    private void consumePlayerItem(Player player, ItemStack required) {
        int needed = required.getCount();
        for (int i = 0; i < player.getInventory().items.size() && needed > 0; i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (ItemStack.isSameItem(stack, required)) {
                int take = Math.min(needed, stack.getCount());
                stack.shrink(take);
                needed -= take;
            }
        }
    }

    private void consumePlayerCrystal(Player player, Aspect aspect, int amount) {
        int needed = amount;
        for (int i = 0; i < player.getInventory().items.size() && needed > 0; i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (ThaumcraftApiHelper.isCrystalWithAspect(stack, aspect)) {
                int take = Math.min(needed, stack.getCount());
                stack.shrink(take);
                needed -= take;
            }
        }
    }
    
    // ==================== Block Events ====================
    
    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1) {
            doGuiReset = true;
            return true;
        }
        if (id == 5) {
            if (level != null && level.isClientSide) {
                thaumcraft.common.lib.utils.DistHelper.runWhenClient(() ->
                        thaumcraft.client.fx.FocusClientFx.manipulatorSparkle(worldPosition));
            }
            return true;
        }
        return super.triggerEvent(id, param);
    }
    
    // ==================== Rendering ====================
    
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 1, worldPosition.getZ() + 1);
    }
}
