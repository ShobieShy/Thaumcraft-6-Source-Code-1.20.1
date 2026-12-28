package thaumcraft.common.items.baubles;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import thaumcraft.api.capabilities.IPlayerWarp;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.items.IVisDiscountGear;
import thaumcraft.api.items.IWarpingGear;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Voidseer's Pearl. Permanent warp grants a vis discount of up to 25%.
 * Wearing the charm also adds warp equal to one fifth of that discount.
 */
public class ItemVoidseerCharm extends Item implements IVisDiscountGear, IWarpingGear, IBaubleItem {

    private static final int MAX_PERMANENT_WARP = 100;
    private static final int MAX_DISCOUNT = 25;

    public ItemVoidseerCharm() {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE));
    }

    @Override
    public String getBaubleSlot() {
        return "charm";
    }

    @Override
    public int getVisDiscount(ItemStack stack, Player player) {
        if (player == null) {
            return 0;
        }
        IPlayerWarp warp = ThaumcraftCapabilities.getWarp(player);
        if (warp == null) {
            return 0;
        }
        int permanentWarp = Math.min(MAX_PERMANENT_WARP, warp.get(IPlayerWarp.EnumWarpType.PERMANENT));
        return (int) (permanentWarp / (float) MAX_PERMANENT_WARP * MAX_DISCOUNT);
    }

    @Override
    public int getWarp(ItemStack stack, Player player) {
        return getVisDiscount(stack, player) / 5;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thaumcraft.voidseer_charm.text")
                .withStyle(ChatFormatting.DARK_BLUE, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.thaumcraft.voidseer_charm.desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
