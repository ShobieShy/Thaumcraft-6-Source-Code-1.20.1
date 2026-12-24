package thaumcraft.common.lib.research;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import thaumcraft.api.research.IScanThing;
import thaumcraft.api.research.ScanningManager;

import java.util.Map;

/**
 * Scans items that carry a specific enchantment and unlocks the matching discovery key.
 */
public class ScanEnchantment implements IScanThing {

    private final Enchantment enchantment;

    public ScanEnchantment(Enchantment enchantment) {
        this.enchantment = enchantment;
    }

    @Override
    public boolean checkThing(Player player, Object object) {
        return findEnchantment(player, object) != null;
    }

    @Override
    public String getResearchKey(Player player, Object object) {
        return "!" + enchantment.getDescriptionId();
    }

    private Enchantment findEnchantment(Player player, Object object) {
        if (object == null || enchantment == null) {
            return null;
        }
        ItemStack stack = ScanningManager.getItemFromParams(player, object);
        if (stack.isEmpty()) {
            return null;
        }
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
        return enchantments.containsKey(enchantment) ? enchantment : null;
    }
}
