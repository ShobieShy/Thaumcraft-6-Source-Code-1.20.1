package thaumcraft.common.items.baubles;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.common.lib.compat.CuriosCompat;

import javax.annotation.Nullable;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Amulet of Vis / Vis Stone. While worn, periodically recharges one rechargeable
 * item from the hotbar, then Curios, then armor. Found variant ticks every 40
 * ticks; crafted variant every 5 ticks.
 */
public class ItemAmuletVis extends Item implements IBaubleItem {

    private final boolean crafted;

    public ItemAmuletVis(boolean crafted) {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(crafted ? Rarity.RARE : Rarity.UNCOMMON));
        this.crafted = crafted;
    }

    public static ItemAmuletVis createFound() {
        return new ItemAmuletVis(false);
    }

    public static ItemAmuletVis createCrafted() {
        return new ItemAmuletVis(true);
    }

    public boolean isCrafted() {
        return crafted;
    }

    public int getRechargeInterval() {
        return crafted ? 5 : 40;
    }

    @Override
    public String getBaubleSlot() {
        return "necklace";
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!(entity instanceof Player player)) {
            return;
        }
        // Fallback when the amulet is carried rather than worn in a Curios slot.
        // Skip if a copy is already worn so recharge is not applied twice.
        if (BaubleHelper.hasCuriosMatch(player, s -> s.getItem() instanceof ItemAmuletVis)) {
            return;
        }
        if (!BaubleHelper.isFirstMatch(player, stack, s -> s.getItem() instanceof ItemAmuletVis)) {
            return;
        }
        onWornTick(stack, player);
    }

    @Override
    public void onWornTick(ItemStack stack, LivingEntity entity) {
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        if (player.tickCount % getRechargeInterval() != 0) {
            return;
        }
        rechargeOneItem(player);
    }

    /**
     * Recharge the first eligible item. Original order was hotbar, baubles, armor.
     * Modern scan also covers the rest of the inventory and the offhand.
     */
    private static void rechargeOneItem(Player player) {
        Level level = player.level();

        // Hotbar first, matching 1.12.
        for (int slot = 0; slot < 9; slot++) {
            if (tryRecharge(level, player.getInventory().items.get(slot), player)) {
                return;
            }
        }

        // Remaining main inventory.
        for (int slot = 9; slot < player.getInventory().items.size(); slot++) {
            if (tryRecharge(level, player.getInventory().items.get(slot), player)) {
                return;
            }
        }

        if (tryRecharge(level, player.getOffhandItem(), player)) {
            return;
        }

        AtomicBoolean recharged = new AtomicBoolean(false);
        CuriosCompat.forEachCuriosItem(player, curiosStack -> {
            if (!recharged.get() && tryRecharge(level, curiosStack, player)) {
                recharged.set(true);
            }
        });
        if (recharged.get()) {
            return;
        }

        for (ItemStack armor : player.getInventory().armor) {
            if (tryRecharge(level, armor, player)) {
                return;
            }
        }
    }

    private static boolean tryRecharge(Level level, ItemStack target, Player player) {
        return RechargeHelper.rechargeItem(level, target, player.blockPosition(), player, 1) > 0.0f;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thaumcraft.amulet_vis.text")
                .withStyle(ChatFormatting.AQUA));
    }
}
