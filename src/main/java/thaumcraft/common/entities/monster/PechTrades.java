package thaumcraft.common.entities.monster;

import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import thaumcraft.common.lib.utils.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

import java.util.ArrayList;
import java.util.List;

/**
 * Pech valued items and trade tables restored from 1.12 ConfigEntities.
 */
public final class PechTrades {

    public record TradeOption(int value, ItemStack stack, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> bookEnchantment, int bookLevel) {
        public TradeOption(int value, ItemStack stack) {
            this(value, stack, null, 0);
        }

        public static TradeOption book(int value, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> enchantment, int level) {
            return new TradeOption(value, ItemStack.EMPTY, enchantment, level);
        }

        public ItemStack resolve(net.minecraft.core.RegistryAccess registries) {
            if (bookEnchantment != null) {
                return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(
                        thaumcraft.common.lib.utils.EnchantmentLookup.holder(registries, bookEnchantment), bookLevel));
            }
            return stack;
        }
    }

    private PechTrades() {}

    public static void populate(EntityPech pechClassIgnored) {
        // Kept for call-site compatibility; tables live in static lists.
        ensureInit();
    }

    private static boolean initialized = false;
    public static final List<TradeOption> FORAGER = new ArrayList<>();
    public static final List<TradeOption> MAGE = new ArrayList<>();
    public static final List<TradeOption> REGULAR = new ArrayList<>();

    public static synchronized void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;

        EntityPech.VALUED_ITEMS.put(Items.ENDER_PEARL, 15);

        REGULAR.add(new TradeOption(1, new ItemStack(ModItems.CLUSTER_IRON.get())));
        REGULAR.add(new TradeOption(1, new ItemStack(ModItems.CLUSTER_GOLD.get())));
        REGULAR.add(new TradeOption(1, new ItemStack(ModItems.CLUSTER_CINNABAR.get())));
        REGULAR.add(new TradeOption(1, new ItemStack(Items.QUARTZ)));
        REGULAR.add(new TradeOption(1, new ItemStack(ModItems.CLUSTER_COPPER.get())));
        REGULAR.add(new TradeOption(2, new ItemStack(Items.BLAZE_ROD)));
        REGULAR.add(new TradeOption(2, new ItemStack(ModBlocks.GREATWOOD_SAPLING.get())));
        REGULAR.add(new TradeOption(2, new ItemStack(Items.DRAGON_BREATH)));
        REGULAR.add(new TradeOption(3, new ItemStack(Items.EXPERIENCE_BOTTLE)));
        REGULAR.add(new TradeOption(3, new ItemStack(Items.EXPERIENCE_BOTTLE)));
        REGULAR.add(new TradeOption(3, new ItemStack(Items.GOLDEN_APPLE)));
        REGULAR.add(new TradeOption(4, new ItemStack(ModItems.THAUMIUM_PICK.get())));
        REGULAR.add(new TradeOption(4, new ItemStack(ModItems.THAUMIUM_AXE.get())));
        REGULAR.add(new TradeOption(4, new ItemStack(ModItems.THAUMIUM_HOE.get())));
        REGULAR.add(new TradeOption(5, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE)));
        REGULAR.add(new TradeOption(5, new ItemStack(ModBlocks.SILVERWOOD_SAPLING.get())));
        REGULAR.add(new TradeOption(5, new ItemStack(ModItems.CURIOSITY.get())));

        MAGE.add(new TradeOption(1, ThaumcraftApiHelper.makeCrystal(Aspect.AIR)));
        MAGE.add(new TradeOption(1, ThaumcraftApiHelper.makeCrystal(Aspect.EARTH)));
        MAGE.add(new TradeOption(1, ThaumcraftApiHelper.makeCrystal(Aspect.FIRE)));
        MAGE.add(new TradeOption(1, ThaumcraftApiHelper.makeCrystal(Aspect.WATER)));
        MAGE.add(new TradeOption(1, ThaumcraftApiHelper.makeCrystal(Aspect.ORDER)));
        MAGE.add(new TradeOption(1, ThaumcraftApiHelper.makeCrystal(Aspect.ENTROPY)));
        MAGE.add(new TradeOption(2, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.HEALING)));
        MAGE.add(new TradeOption(2, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.REGENERATION)));
        MAGE.add(new TradeOption(2, ThaumcraftApiHelper.makeCrystal(Aspect.FLUX)));
        MAGE.add(new TradeOption(3, new ItemStack(Items.EXPERIENCE_BOTTLE)));
        MAGE.add(new TradeOption(3, new ItemStack(Items.EXPERIENCE_BOTTLE)));
        MAGE.add(new TradeOption(3, ThaumcraftApiHelper.makeCrystal(Aspect.AURA)));
        MAGE.add(new TradeOption(3, new ItemStack(Items.GOLDEN_APPLE)));
        MAGE.add(new TradeOption(4, new ItemStack(ModItems.CLOTH_BOOTS.get())));
        MAGE.add(new TradeOption(4, new ItemStack(ModItems.CLOTH_CHEST.get())));
        MAGE.add(new TradeOption(4, new ItemStack(ModItems.CLOTH_LEGS.get())));
        MAGE.add(new TradeOption(5, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE)));
        MAGE.add(new TradeOption(5, new ItemStack(ModItems.PECH_WAND.get())));
        MAGE.add(new TradeOption(5, new ItemStack(ModItems.CURIOSITY.get())));
        MAGE.add(new TradeOption(5, new ItemStack(ModItems.AMULET_VIS_FOUND.get())));
        REGULAR.add(new TradeOption(5, new ItemStack(Items.TOTEM_OF_UNDYING)));

        for (var candle : List.of(
                ModBlocks.CANDLE_WHITE, ModBlocks.CANDLE_ORANGE, ModBlocks.CANDLE_MAGENTA, ModBlocks.CANDLE_LIGHT_BLUE,
                ModBlocks.CANDLE_YELLOW, ModBlocks.CANDLE_LIME, ModBlocks.CANDLE_PINK, ModBlocks.CANDLE_GRAY,
                ModBlocks.CANDLE_LIGHT_GRAY, ModBlocks.CANDLE_CYAN, ModBlocks.CANDLE_PURPLE, ModBlocks.CANDLE_BLUE,
                ModBlocks.CANDLE_BROWN, ModBlocks.CANDLE_GREEN, ModBlocks.CANDLE_RED)) {
            FORAGER.add(new TradeOption(1, new ItemStack(candle.get())));
        }
        FORAGER.add(new TradeOption(2, new ItemStack(Items.GHAST_TEAR)));
        REGULAR.add(new TradeOption(2, new ItemStack(Items.COMPASS)));
        FORAGER.add(TradeOption.book(2, Enchantments.POWER, 1));
        FORAGER.add(new TradeOption(3, new ItemStack(Items.EXPERIENCE_BOTTLE)));
        FORAGER.add(new TradeOption(3, new ItemStack(Items.EXPERIENCE_BOTTLE)));
        FORAGER.add(new TradeOption(3, new ItemStack(Items.GOLDEN_APPLE)));
        FORAGER.add(new TradeOption(4, new ItemStack(ModItems.MIND.get())));
        FORAGER.add(new TradeOption(4, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE)));
        REGULAR.add(new TradeOption(4, new ItemStack(Items.SPECTRAL_ARROW)));
        FORAGER.add(new TradeOption(5, new ItemStack(ModItems.CURIOSITY_BAND.get())));
        FORAGER.add(TradeOption.book(5, Enchantments.FLAME, 1));
        FORAGER.add(TradeOption.book(5, Enchantments.INFINITY, 1));
        FORAGER.add(new TradeOption(5, new ItemStack(ModItems.CURIOSITY.get())));
    }

    public static List<TradeOption> tableFor(int pechType) {
        ensureInit();
        return switch (pechType) {
            case EntityPech.TYPE_MAGE -> MAGE;
            case EntityPech.TYPE_FORAGER -> FORAGER;
            default -> REGULAR;
        };
    }
}
