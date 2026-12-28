package thaumcraft.common.items.casters;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.server.level.ServerLevel;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.ICaster;
import thaumcraft.api.casters.IFocusBlockPicker;
import thaumcraft.api.casters.IFocusElement;
import thaumcraft.api.casters.IInteractWithCaster;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.items.IVisDiscountGear;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.misc.PacketAuraToClient;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.common.world.aura.AuraHandler;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.util.List;

/**
 * Caster Gauntlet - Main item for casting spells in Thaumcraft.
 * Holds a focus and consumes vis from the local aura to cast.
 */
public class ItemCaster extends Item implements ICaster {
    
    private static final DecimalFormat VIS_FORMAT = new DecimalFormat("#######.#");
    
    /** Area of aura this caster can draw from (0=chunk, 1=cross, 2=3x3) */
    private final int auraArea;
    
    public ItemCaster(int area) {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.UNCOMMON));
        this.auraArea = area;
    }
    
    /**
     * Create a basic caster gauntlet (draws from single chunk).
     */
    public static ItemCaster createBasic() {
        return new ItemCaster(0);
    }
    
    /**
     * Create an advanced caster gauntlet (draws from 5 chunks in a cross).
     */
    public static ItemCaster createAdvanced() {
        return new ItemCaster(1);
    }
    
    /**
     * Create a master caster gauntlet (draws from 9 chunks in a 3x3).
     */
    public static ItemCaster createMaster() {
        return new ItemCaster(2);
    }
    
    // ==================== ICaster Implementation ====================
    
    @Override
    public float getConsumptionModifier(ItemStack stack, Player player, boolean crafting) {
        float modifier = 1.0f;
        if (player != null) {
            modifier -= getTotalVisDiscount(player);
        }
        return Math.max(modifier, 0.1f); // Minimum 10% cost
    }
    
    /**
     * Calculate total vis discount from equipped gear.
     */
    private float getTotalVisDiscount(Player player) {
        float discount = 0.0f;
        
        // Check armor slots
        for (ItemStack armor : player.getArmorSlots()) {
            if (!armor.isEmpty() && armor.getItem() instanceof IVisDiscountGear gear) {
                discount += gear.getVisDiscount(armor, player) / 100.0f;
            }
        }
        
        // Check held items (other hand)
        for (ItemStack held : player.getHandSlots()) {
            if (!held.isEmpty() && held.getItem() instanceof IVisDiscountGear gear) {
                discount += gear.getVisDiscount(held, player) / 100.0f;
            }
        }
        
        // Cap at 50%
        return Math.min(discount, 0.5f);
    }
    
    @Override
    public boolean consumeVis(ItemStack stack, Player player, float amount, boolean crafting, boolean simulate) {
        amount *= getConsumptionModifier(stack, player, crafting);
        
        float available = getAuraPool(player);
        if (available < amount) {
            return false;
        }
        
        if (simulate) {
            return true;
        }
        
        // Drain vis from the aura
        return drainFromAura(player, amount);
    }
    
    /**
     * Get total available vis from the aura pool this caster can access.
     */
    private float getAuraPool(Player player) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        
        return switch (auraArea) {
            case 1 -> { // Cross pattern (5 chunks)
                float total = AuraHandler.getVis(level, pos);
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    total += AuraHandler.getVis(level, pos.relative(face, 16));
                }
                yield total;
            }
            case 2 -> { // 3x3 grid (9 chunks)
                float total = 0.0f;
                for (int xx = -1; xx <= 1; xx++) {
                    for (int zz = -1; zz <= 1; zz++) {
                        total += AuraHandler.getVis(level, pos.offset(xx * 16, 0, zz * 16));
                    }
                }
                yield total;
            }
            default -> AuraHandler.getVis(level, pos); // Single chunk
        };
    }
    
    /**
     * Drain vis from the aura using this caster's pattern.
     */
    private boolean drainFromAura(Player player, float amount) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        
        switch (auraArea) {
            case 1 -> { // Cross pattern
                float perChunk = amount / 5.0f;
                float remaining = amount;
                remaining -= AuraHandler.drainVis(level, pos, Math.min(perChunk, remaining), false);
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    if (remaining <= 0) break;
                    remaining -= AuraHandler.drainVis(level, pos.relative(face, 16), 
                            Math.min(perChunk, remaining), false);
                }
                return remaining <= 0;
            }
            case 2 -> { // 3x3 grid
                float perChunk = amount / 9.0f;
                float remaining = amount;
                for (int xx = -1; xx <= 1; xx++) {
                    for (int zz = -1; zz <= 1; zz++) {
                        if (remaining <= 0) break;
                        remaining -= AuraHandler.drainVis(level, pos.offset(xx * 16, 0, zz * 16),
                                Math.min(perChunk, remaining), false);
                    }
                }
                return remaining <= 0;
            }
            default -> { // Single chunk
                return AuraHandler.drainVis(level, pos, amount, false) >= amount;
            }
        }
    }
    
    @Override
    @Nullable
    public Item getFocus(ItemStack stack) {
        ItemStack focusStack = getFocusStack(stack);
        if (focusStack != null && !focusStack.isEmpty()) {
            return focusStack.getItem();
        }
        return null;
    }
    
    @Override
    @Nullable
    public ItemStack getFocusStack(ItemStack stack) {
        if (ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("focus")) {
            CompoundTag focusTag = ItemStackData.getTag(stack).getCompound("focus");
            return ItemStackData.loadStack(focusTag, ItemStackData.fallbackRegistries());
        }
        return null;
    }
    
    @Override
    public void setFocus(ItemStack stack, ItemStack focus) {
        if (focus == null || focus.isEmpty()) {
            if (ItemStackData.hasTag(stack)) {
                ItemStackData.getTag(stack).remove("focus");
            }
        } else {
            ItemStackData.getOrCreateTag(stack).put("focus", ItemStackData.saveStack(focus, ItemStackData.fallbackRegistries()));
        }
    }
    
    @Override
    public ItemStack getPickedBlock(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack focusStack = getFocusStack(stack);
        if (focusStack != null && !focusStack.isEmpty() && ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("picked")) {
            FocusPackage pack = ItemFocus.getPackage(focusStack);
            if (pack != null) {
                for (IFocusElement element : pack.nodes) {
                    if (element instanceof IFocusBlockPicker) {
                        try {
                            return ItemStackData.loadStack(ItemStackData.getTag(stack).getCompound("picked"), ItemStackData.fallbackRegistries());
                        } catch (Exception ignored) {
                            return ItemStack.EMPTY;
                        }
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }
    
    /**
     * Store a picked block for Equal Trade focus.
     */
    public void storePickedBlock(ItemStack stack, ItemStack pickedBlock) {
        ItemStackData.getOrCreateTag(stack).put("picked", ItemStackData.saveStack(pickedBlock, ItemStackData.fallbackRegistries()));
    }
    
    // ==================== Item Behavior ====================
    
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        Direction side = context.getClickedFace();
        InteractionHand hand = context.getHand();
        
        // Check for IInteractWithCaster blocks
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof IInteractWithCaster casterBlock) {
            if (casterBlock.onCasterRightClick(level, stack, player, pos, side, hand)) {
                return InteractionResult.SUCCESS;
            }
        }
        
        // Check tile entities
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile instanceof IInteractWithCaster casterTile) {
            if (casterTile.onCasterRightClick(level, stack, player, pos, side, hand)) {
                return InteractionResult.SUCCESS;
            }
        }
        
        ItemStack focusStack = getFocusStack(stack);
        if (player != null && player.isShiftKeyDown() && focusStack != null && !focusStack.isEmpty()) {
            FocusPackage core = ItemFocus.getPackage(focusStack);
            if (core != null) {
                for (IFocusElement element : core.nodes) {
                    if (element instanceof IFocusBlockPicker && level.getBlockEntity(pos) == null) {
                        if (!level.isClientSide) {
                            storePickedBlock(stack, pickBlockStack(level, pos, state, player));
                            return InteractionResult.SUCCESS;
                        }
                        player.swing(hand);
                        return InteractionResult.PASS;
                    }
                }
            }
        }

        return InteractionResult.PASS;
    }

    private ItemStack pickBlockStack(Level level, BlockPos pos, BlockState state, Player player) {
        ItemStack picked = new ItemStack(state.getBlock());
        if (level instanceof ServerLevel serverLevel && !state.isAir()) {
            ItemStack silkTool = new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
            thaumcraft.common.lib.utils.EnchantmentLookup.enchant(silkTool, level, Enchantments.SILK_TOUCH, 1);
            LootParams.Builder builder = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.TOOL, silkTool)
                    .withOptionalParameter(LootContextParams.THIS_ENTITY, player)
                    .withOptionalParameter(LootContextParams.BLOCK_ENTITY, level.getBlockEntity(pos));
            java.util.List<ItemStack> drops = state.getDrops(builder);
            if (!drops.isEmpty() && !drops.get(0).isEmpty()) {
                picked = drops.get(0).copy();
                picked.setCount(1);
            }
        }
        return picked.isEmpty() ? new ItemStack(state.getBlock()) : picked;
    }
    
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack focusStack = getFocusStack(stack);
        
        if (focusStack == null || focusStack.isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        
        if (!(focusStack.getItem() instanceof ItemFocus focus)) {
            return InteractionResultHolder.pass(stack);
        }

        FocusPackage focusPackage = ItemFocus.getPackage(focusStack);
        if (player.isShiftKeyDown() && focusPackage != null) {
            for (IFocusElement element : focusPackage.nodes) {
                if (element instanceof IFocusBlockPicker) {
                    return InteractionResultHolder.pass(stack);
                }
            }
        }

        if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
        }

        float visCost = focus.getVisCost(focusStack);
        if (!consumeVis(stack, player, visCost, false, false)) {
            return InteractionResultHolder.fail(stack);
        }

        if (focusPackage != null) {
            FocusEngine.castFocusPackage(player, focusPackage);
        }

        player.swing(hand);

        int cooldown = focus.getActivationTime(focusStack);
        player.getCooldowns().addCooldown(this, cooldown);

        return InteractionResultHolder.success(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity.tickCount % 10 == 0 && entity instanceof ServerPlayer player) {
            for (ItemStack held : player.getHandSlots()) {
                if (!held.isEmpty() && held.getItem() instanceof ICaster) {
                    updateAura(player);
                    break;
                }
            }
        }
    }

    private void updateAura(ServerPlayer player) {
        float vis = 0.0f;
        float flux = 0.0f;
        short base = 0;
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;

        switch (auraArea) {
            case 1 -> {
                AuraChunk chunk = AuraHandler.getAuraChunk(level.dimension(), chunkX, chunkZ);
                if (chunk != null) {
                    vis = chunk.getVis();
                    flux = chunk.getFlux();
                    base = chunk.getBase();
                }
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    AuraChunk neighbor = AuraHandler.getAuraChunk(level.dimension(),
                            chunkX + face.getStepX(), chunkZ + face.getStepZ());
                    if (neighbor != null) {
                        vis += neighbor.getVis();
                        flux += neighbor.getFlux();
                        base += neighbor.getBase();
                    }
                }
            }
            case 2 -> {
                for (int xx = -1; xx <= 1; xx++) {
                    for (int zz = -1; zz <= 1; zz++) {
                        AuraChunk chunk = AuraHandler.getAuraChunk(level.dimension(), chunkX + xx, chunkZ + zz);
                        if (chunk != null) {
                            vis += chunk.getVis();
                            flux += chunk.getFlux();
                            base += chunk.getBase();
                        }
                    }
                }
            }
            default -> {
                AuraChunk chunk = AuraHandler.getAuraChunk(level.dimension(), chunkX, chunkZ);
                if (chunk != null) {
                    vis = chunk.getVis();
                    flux = chunk.getFlux();
                    base = chunk.getBase();
                }
            }
        }
        PacketHandler.sendToPlayer(new PacketAuraToClient(base, vis, flux), player);
    }
    
    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return 72000; // Long duration for channeled spells
    }
    
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }
    
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        // Only re-animate if focus changed
        if (oldStack.getItem() == this && newStack.getItem() == this) {
            ItemStack oldFocus = getFocusStack(oldStack);
            ItemStack newFocus = getFocusStack(newStack);
            
            if (oldFocus == null && newFocus == null) return false;
            if (oldFocus == null || newFocus == null) return true;
            
            // Compare focus configurations
            if (oldFocus.getItem() instanceof ItemFocus oldF && newFocus.getItem() instanceof ItemFocus newF) {
                String oldSort = oldF.getSortingHelper(oldFocus);
                String newSort = newF.getSortingHelper(newFocus);
                if (oldSort != null && newSort != null) {
                    return !oldSort.equals(newSort);
                }
            }
            return !ItemStack.isSameItemSameComponents(oldFocus, newFocus);
        }
        return oldStack.getItem() != newStack.getItem();
    }
    
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        ItemStack focusStack = getFocusStack(stack);
        
        if (focusStack != null && !focusStack.isEmpty() && focusStack.getItem() instanceof ItemFocus focus) {
            // Show vis cost
            float visCost = focus.getVisCost(focusStack);
            if (visCost > 0) {
                tooltip.add(Component.translatable("tc.vis.cost")
                        .append(" ")
                        .append(Component.literal(VIS_FORMAT.format(visCost)))
                        .withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
            }
            
            // Show focus name
            tooltip.add(Component.empty());
            tooltip.add(focusStack.getHoverName()
                    .copy()
                    .withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC, ChatFormatting.GREEN));
            
            // Add focus details
            focus.addFocusInformation(focusStack, null, tooltip, flag);
        } else {
            tooltip.add(Component.translatable("item.thaumcraft.caster.no_focus")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }
}
