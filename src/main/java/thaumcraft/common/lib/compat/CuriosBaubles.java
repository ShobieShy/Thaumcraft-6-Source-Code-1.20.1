package thaumcraft.common.lib.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import thaumcraft.init.ModItems;

/**
 * Registers Thaumcraft baubles with Curios when that optional mod is present.
 * Item classes themselves stay free of Curios types so the mod still loads without it.
 */
public final class CuriosBaubles {

    private CuriosBaubles() {
    }

    public static void register() {
        if (!CuriosCompat.isCuriosLoaded()) {
            return;
        }
        try {
            Registrar.register();
        } catch (NoClassDefFoundError | NoSuchMethodError ignored) {
            // Curios API missing or incompatible; baubles remain inventory items.
        }
    }

    private static final class Registrar {
        private static void register() {
            tickWhenWorn(ModItems.AMULET_VIS_FOUND.get());
            tickWhenWorn(ModItems.AMULET_VIS_CRAFTED.get());
            tickWhenWorn(ModItems.CLOUD_RING.get());
            tickWhenWorn(ModItems.CURIOSITY_BAND.get());
            tickWhenWorn(ModItems.CHARM_UNDYING.get());
            tickWhenWorn(ModItems.VERDANT_CHARM.get());
            tickWhenWorn(ModItems.VERDANT_CHARM_LIFE.get());
            tickWhenWorn(ModItems.VERDANT_CHARM_SUSTAIN.get());
            tickWhenWorn(ModItems.VOIDSEER_CHARM.get());
            tickWhenWorn(ModItems.FOCUS_POUCH.get());
            tickWhenWorn(ModItems.GOGGLES.get());
        }

        private static void tickWhenWorn(Item item) {
            top.theillusivec4.curios.api.CuriosApi.registerCurio(item, new top.theillusivec4.curios.api.type.capability.ICurioItem() {
                @Override
                public void curioTick(top.theillusivec4.curios.api.SlotContext slotContext, ItemStack stack) {
                    if (slotContext.entity() instanceof Player player) {
                        stack.getItem().inventoryTick(stack, player.level(), player, -1, false);
                    }
                }
            });
        }
    }
}
