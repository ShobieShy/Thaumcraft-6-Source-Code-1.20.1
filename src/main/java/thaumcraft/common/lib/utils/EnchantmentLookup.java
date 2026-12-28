package thaumcraft.common.lib.utils;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * 1.21 helpers for looking up enchantment levels from ResourceKeys.
 */
public final class EnchantmentLookup {
    private EnchantmentLookup() {
    }

    public static int itemLevel(ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        ItemEnchantments enchantments = stack.getEnchantments();
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.is(key)) {
                return enchantments.getLevel(holder);
            }
        }
        return 0;
    }

    public static int entityLevel(LivingEntity entity, ResourceKey<Enchantment> key) {
        int best = 0;
        for (ItemStack stack : entity.getAllSlots()) {
            best = Math.max(best, itemLevel(stack, key));
        }
        return best;
    }

    public static Holder<Enchantment> holder(net.minecraft.core.RegistryAccess access, ResourceKey<Enchantment> key) {
        return access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(key);
    }

    public static Holder<Enchantment> holder(LivingEntity entity, ResourceKey<Enchantment> key) {
        return holder(entity.registryAccess(), key);
    }

    public static ItemStack enchantRandomly(net.minecraft.util.RandomSource random, ItemStack stack, int level, net.minecraft.core.RegistryAccess access) {
        return EnchantmentHelper.enchantItem(random, stack, level, access, java.util.Optional.empty());
    }

    public static void enchant(ItemStack stack, LivingEntity entity, ResourceKey<Enchantment> key, int level) {
        stack.enchant(holder(entity, key), level);
    }

    public static void enchant(ItemStack stack, net.minecraft.world.level.Level level, ResourceKey<Enchantment> key, int amount) {
        stack.enchant(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(key), amount);
    }
}
