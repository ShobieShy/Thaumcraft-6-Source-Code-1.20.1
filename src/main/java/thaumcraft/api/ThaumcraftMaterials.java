package thaumcraft.api;

import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import thaumcraft.init.ModItems;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Custom materials for Thaumcraft armor and tools on Minecraft 1.21.1.
 */
public class ThaumcraftMaterials {

    public static final Tier TOOLMAT_THAUMIUM = tier(500, 7.0F, 2.5F, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 22,
            () -> Ingredient.of(ModItems.THAUMIUM_INGOT.get()));
    public static final Tier TOOLMAT_VOID = tier(150, 8.0F, 3.0F, BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 10,
            () -> Ingredient.of(ModItems.VOID_METAL_INGOT.get()));
    public static final Tier TOOLMAT_ELEMENTAL = tier(1500, 9.0F, 3.0F, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 18,
            () -> Ingredient.of(ModItems.THAUMIUM_INGOT.get()));

    public static final Holder<ArmorMaterial> ARMORMAT_THAUMIUM = armor("thaumium", 25, 2, 5, 6, 2, 25,
            SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(ModItems.THAUMIUM_INGOT.get()), 1.0F, 0.0F);
    public static final Holder<ArmorMaterial> ARMORMAT_SPECIAL = armor("special", 25, 1, 2, 3, 1, 25,
            SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(ModItems.ENCHANTED_FABRIC.get()), 0.0F, 0.0F);
    public static final Holder<ArmorMaterial> ARMORMAT_VOID = armor("void", 10, 3, 6, 8, 3, 10,
            SoundEvents.ARMOR_EQUIP_CHAIN, () -> Ingredient.of(ModItems.VOID_METAL_INGOT.get()), 1.0F, 0.0F);
    public static final Holder<ArmorMaterial> ARMORMAT_VOIDROBE = armor("void_robe", 18, 4, 7, 9, 4, 10,
            SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(ModItems.VOID_METAL_INGOT.get()), 2.0F, 0.0F);
    public static final Holder<ArmorMaterial> ARMORMAT_FORTRESS = armor("fortress", 40, 3, 6, 7, 3, 25,
            SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(ModItems.THAUMIUM_INGOT.get()), 3.0F, 0.1F);
    public static final Holder<ArmorMaterial> ARMORMAT_CULTIST_PLATE = armor("cultist_plate", 18, 2, 5, 6, 2, 13,
            SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.EMPTY, 0.0F, 0.0F);
    public static final Holder<ArmorMaterial> ARMORMAT_CULTIST_ROBE = armor("cultist_robe", 17, 2, 4, 5, 2, 13,
            SoundEvents.ARMOR_EQUIP_CHAIN, () -> Ingredient.EMPTY, 0.0F, 0.0F);
    public static final Holder<ArmorMaterial> ARMORMAT_CULTIST_LEADER = armor("cultist_leader", 30, 3, 6, 7, 3, 20,
            SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.EMPTY, 1.0F, 0.0F);

    private static Tier tier(int uses, float speed, float damage, TagKey<Block> incorrect, int enchant, java.util.function.Supplier<Ingredient> repair) {
        return new Tier() {
            @Override public int getUses() { return uses; }
            @Override public float getSpeed() { return speed; }
            @Override public float getAttackDamageBonus() { return damage; }
            @Override public TagKey<Block> getIncorrectBlocksForDrops() { return incorrect; }
            @Override public int getEnchantmentValue() { return enchant; }
            @Override public Ingredient getRepairIngredient() { return repair.get(); }
        };
    }

    private static Holder<ArmorMaterial> armor(String name, int durabilityMultiplier, int boots, int legs, int chest, int helm,
                                               int enchant, Holder<net.minecraft.sounds.SoundEvent> sound,
                                               java.util.function.Supplier<Ingredient> repair, float toughness, float knockback) {
        Map<ArmorItem.Type, Integer> defense = Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
            map.put(ArmorItem.Type.BOOTS, boots);
            map.put(ArmorItem.Type.LEGGINGS, legs);
            map.put(ArmorItem.Type.CHESTPLATE, chest);
            map.put(ArmorItem.Type.HELMET, helm);
            map.put(ArmorItem.Type.BODY, chest);
        });
        ArmorMaterial material = new ArmorMaterial(
                defense,
                enchant,
                sound,
                repair,
                List.of(new ArmorMaterial.Layer(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumcraft", name))),
                toughness,
                knockback
        );
        return Holder.direct(material);
    }
}
