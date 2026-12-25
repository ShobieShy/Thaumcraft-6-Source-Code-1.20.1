package thaumcraft.common.items.baubles;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * Charm of Undying. Totem-like death save. The death event hook lives outside
 * this package; call {@link #tryPreventDeath(Player)} from {@code LivingDeathEvent}.
 */
public class ItemCharmUndying extends Item implements IBaubleItem {

    public ItemCharmUndying() {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE));
    }

    @Override
    public String getBaubleSlot() {
        return "charm";
    }

    /**
     * Find a Charm of Undying on the player. Curios slots are searched first,
     * then inventory, offhand, and armor.
     *
     * @return the live charm stack, or {@code null} if none is present
     */
    public static ItemStack findCharm(Player player) {
        return BaubleHelper.findFirst(player, stack -> !stack.isEmpty() && stack.getItem() instanceof ItemCharmUndying);
    }

    /**
     * Consume the charm and apply the original totem-like save.
     * Health is restored to 1, effects are cleared, then Regeneration II (45s)
     * and Absorption II (5s) are applied.
     */
    public static void applyUndyingEffect(Player player, ItemStack charm) {
        if (charm == null || charm.isEmpty()) {
            return;
        }

        player.setHealth(1.0f);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        player.level().broadcastEntityEvent(player, (byte) 35);
        charm.shrink(1);
    }

    /**
     * Attempt to save the player from death.
     *
     * @return true if a charm was consumed and death should be cancelled
     */
    public static boolean tryPreventDeath(Player player) {
        if (player == null || player.level().isClientSide()) {
            return false;
        }
        ItemStack charm = findCharm(player);
        if (charm == null) {
            return false;
        }
        applyUndyingEffect(player, charm);
        return true;
    }
}
