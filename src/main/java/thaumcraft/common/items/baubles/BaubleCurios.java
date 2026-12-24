package thaumcraft.common.items.baubles;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.items.IRechargable;
import thaumcraft.init.ModItems;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Curios {@link ICurioItem} adapter for Thaumcraft baubles.
 * <p>
 * This class references Curios types and must only be loaded when Curios is present.
 * Item classes themselves do not implement {@code ICurioItem}, so they stay loadable
 * without Curios. The core stream should call {@link #register()} from common setup
 * after confirming Curios is loaded.
 */
public final class BaubleCurios implements ICurioItem {

    private final String slot;

    public BaubleCurios(String slot) {
        this.slot = slot;
    }

    /**
     * Register Curios behavior for every Thaumcraft bauble.
     * Call only when {@code CuriosCompat.isCuriosLoaded()} is true.
     */
    public static void register() {
        register(ModItems.AMULET_VIS_FOUND.get(), "necklace");
        register(ModItems.AMULET_VIS_CRAFTED.get(), "necklace");
        register(ModItems.CLOUD_RING.get(), "ring");
        register(ModItems.CURIOSITY_BAND.get(), "head");
        register(ModItems.CHARM_UNDYING.get(), "charm");
        register(ModItems.VERDANT_CHARM.get(), "charm");
        register(ModItems.VERDANT_CHARM_LIFE.get(), "charm");
        register(ModItems.VERDANT_CHARM_SUSTAIN.get(), "charm");
        register(ModItems.VOIDSEER_CHARM.get(), "charm");
    }

    public static void register(Item item, String slot) {
        CuriosApi.registerCurio(item, new BaubleCurios(slot));
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (stack.getItem() instanceof IBaubleItem bauble) {
            bauble.onWornTick(stack, slotContext.entity());
        }
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return slot.equals(slotContext.identifier());
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return canEquip(slotContext, stack);
    }

    @Override
    public boolean canSync(SlotContext slotContext, ItemStack stack) {
        // Verdant charms store vis charge in NBT and need tracking clients updated.
        return stack.getItem() instanceof IRechargable;
    }
}
