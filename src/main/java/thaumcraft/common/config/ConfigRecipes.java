package thaumcraft.common.config;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Blocks;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/**
 * Registers fake / group recipes used by the Thaumonomicon.
 * These are display-only and are not craftable from the recipe book.
 */
public class ConfigRecipes {

    public static void init() {
        registerFakeRecipes();
        Thaumcraft.LOGGER.info("Registered {} fake Thaumonomicon recipes",
                ThaumcraftApi.getCraftingRecipesFake().size());
    }

    private static void registerFakeRecipes() {
        // Survival Salis Mundus display recipe for FIRSTSTEPS
        fake("salis_mundus_fake", new ItemStack(ModItems.SALIS_MUNDUS.get()),
                new ItemStack(Items.BOWL),
                new ItemStack(Items.FLINT),
                new ItemStack(Items.REDSTONE),
                new ItemStack(ModItems.VIS_CRYSTAL_AIR.get()),
                new ItemStack(ModItems.VIS_CRYSTAL_FIRE.get()),
                new ItemStack(ModItems.VIS_CRYSTAL_WATER.get()));

        fake("nitor_group", new ItemStack(ModBlocks.NITOR_YELLOW.get()),
                new ItemStack(ModBlocks.NITOR_YELLOW.get()),
                new ItemStack(Items.YELLOW_DYE));
        fake("nitor_color", new ItemStack(ModBlocks.NITOR_RED.get()),
                new ItemStack(ModBlocks.NITOR_YELLOW.get()),
                new ItemStack(Items.RED_DYE));

        fake("vis_crystal_group", new ItemStack(ModItems.VIS_CRYSTAL_AIR.get()),
                new ItemStack(Items.QUARTZ),
                new ItemStack(ModItems.VIS_CRYSTAL_FIRE.get()),
                new ItemStack(ModItems.VIS_CRYSTAL_WATER.get()));

        fake("phial", new ItemStack(ModItems.PHIAL_EMPTY.get(), 8),
                new ItemStack(Items.GLASS),
                new ItemStack(Items.CLAY_BALL));

        fake("brass_stuff", new ItemStack(ModItems.PLATE_BRASS.get(), 3),
                new ItemStack(ModItems.BRASS_INGOT.get()),
                new ItemStack(ModItems.BRASS_INGOT.get()),
                new ItemStack(ModItems.BRASS_INGOT.get()));
        fake("thaumium_stuff", new ItemStack(ModItems.PLATE_THAUMIUM.get(), 3),
                new ItemStack(ModItems.THAUMIUM_INGOT.get()),
                new ItemStack(ModItems.THAUMIUM_INGOT.get()),
                new ItemStack(ModItems.THAUMIUM_INGOT.get()));
        fake("void_stuff", new ItemStack(ModItems.PLATE_VOID.get(), 3),
                new ItemStack(ModItems.VOID_METAL_INGOT.get()),
                new ItemStack(ModItems.VOID_METAL_INGOT.get()),
                new ItemStack(ModItems.VOID_METAL_INGOT.get()));

        fake("metal_purification_tin", new ItemStack(ModItems.CLUSTER_IRON.get()),
                new ItemStack(Items.RAW_IRON),
                new ItemStack(Items.QUARTZ));
        fake("metal_purification_silver", new ItemStack(ModItems.CLUSTER_GOLD.get()),
                new ItemStack(Items.RAW_GOLD),
                new ItemStack(Items.QUARTZ));
        fake("metal_purification_lead", new ItemStack(ModItems.CLUSTER_IRON.get()),
                new ItemStack(Items.RAW_COPPER),
                new ItemStack(Items.QUARTZ));

        fake("liquid_death", new ItemStack(Items.BUCKET),
                new ItemStack(Items.BUCKET),
                new ItemStack(Items.FERMENTED_SPIDER_EYE));

        fake("jar_label", new ItemStack(ModItems.LABEL_BLANK.get(), 4),
                new ItemStack(Items.PAPER),
                new ItemStack(Items.SLIME_BALL),
                new ItemStack(Items.INK_SAC));
        fake("jar_label_essentia", new ItemStack(ModItems.LABEL_FILLED.get()),
                new ItemStack(ModItems.LABEL_BLANK.get()),
                new ItemStack(ModItems.PHIAL_FILLED.get()));

        fake("mnemonic_matrix", new ItemStack(ModBlocks.ARCANE_WORKBENCH.get()),
                new ItemStack(ModItems.BRAIN_CURIOUS.get()),
                new ItemStack(ModItems.MECHANISM_COMPLEX.get()));

        fake("banners", new ItemStack(ModBlocks.BANNER_WHITE.get()),
                new ItemStack(Items.WHITE_WOOL),
                new ItemStack(Items.STICK));

        fake("baubles_stuff", new ItemStack(ModItems.CURIOSITY_BAND.get()),
                new ItemStack(ModItems.BRASS_NUGGET.get()),
                new ItemStack(Items.GOLD_NUGGET));

        fake("wand_workbench", new ItemStack(ModBlocks.TABLE_STONE.get()),
                new ItemStack(ModBlocks.ARCANE_STONE.get()),
                new ItemStack(ModItems.VIS_RESONATOR.get()),
                new ItemStack(Items.GOLD_INGOT));

        fake("arcane_ear_toggle", new ItemStack(ModBlocks.ARCANE_EAR_TOGGLE.get()),
                new ItemStack(ModBlocks.ARCANE_EAR.get()),
                new ItemStack(Items.REDSTONE_TORCH));

        fake("activatorrail", new ItemStack(Blocks.ACTIVATOR_RAIL),
                new ItemStack(Blocks.ACTIVATOR_RAIL));

        fake("triple_meat_treat_fake", new ItemStack(ModItems.TRIPLE_MEAT_TREAT.get()),
                new ItemStack(ModItems.CHUNKS_BEEF.get()),
                new ItemStack(ModItems.CHUNKS_CHICKEN.get()),
                new ItemStack(ModItems.CHUNKS_PORK.get()),
                new ItemStack(Items.SUGAR));

        fake("mask_grinning_devil", new ItemStack(Items.LEATHER_HELMET),
                new ItemStack(Items.LEATHER),
                new ItemStack(Items.IRON_INGOT));
        fake("mask_angry_ghost", new ItemStack(Items.LEATHER_HELMET),
                new ItemStack(Items.LEATHER),
                new ItemStack(Items.IRON_INGOT));
        fake("mask_sipping_fiend", new ItemStack(Items.LEATHER_HELMET),
                new ItemStack(Items.LEATHER),
                new ItemStack(Items.IRON_INGOT));

        fake("verdant_charm_life", new ItemStack(ModItems.VERDANT_CHARM_LIFE.get()),
                new ItemStack(ModItems.VERDANT_CHARM.get()),
                new ItemStack(Items.APPLE));
        fake("verdant_charm_sustain", new ItemStack(ModItems.VERDANT_CHARM_SUSTAIN.get()),
                new ItemStack(ModItems.VERDANT_CHARM.get()),
                new ItemStack(Items.GOLDEN_APPLE));

        fake("runic_armor_fake_0", new ItemStack(ModItems.THAUMIUM_CHEST.get()),
                new ItemStack(ModItems.THAUMIUM_CHEST.get()),
                new ItemStack(Items.IRON_INGOT));
        fake("runic_armor_fake_1", new ItemStack(ModItems.THAUMIUM_LEGS.get()),
                new ItemStack(ModItems.THAUMIUM_LEGS.get()),
                new ItemStack(Items.IRON_INGOT));
        fake("runic_armor_fake_2", new ItemStack(ModItems.THAUMIUM_BOOTS.get()),
                new ItemStack(ModItems.THAUMIUM_BOOTS.get()),
                new ItemStack(Items.IRON_INGOT));

        // Catalog aliases for multiblock blueprints already registered under compact keys
        aliasCatalog("infusion_altar", "infusionaltar");
        aliasCatalog("infusion_altar_ancient", "infusionaltarancient");
        aliasCatalog("infusion_altar_eldritch", "infusionaltareldritch");
        aliasCatalog("golem_press", "golempress");

        // Crucible display copies for compound vis crystals referenced by research
        for (Aspect aspect : Aspect.aspects.values()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "vis_crystal_" + aspect.getTag());
            if (ThaumcraftApi.getCraftingRecipes().get(id) == null
                    && ThaumcraftApi.getCraftingRecipesFake().get(id) == null) {
                ThaumcraftApi.addFakeCraftingRecipe(id, new CrucibleRecipe("BASEALCHEMY",
                        ThaumcraftApiHelper.makeCrystal(aspect),
                        Ingredient.of(Items.QUARTZ),
                        new AspectList().add(aspect, 2)));
            }
        }
    }

    private static void fake(String path, ItemStack result, ItemStack... inputs) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, path);
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (ItemStack input : inputs) {
            ingredients.add(Ingredient.of(input));
        }
        ShapelessRecipe recipe = new ShapelessRecipe(id, "", CraftingBookCategory.MISC, result, ingredients);
        ThaumcraftApi.addFakeCraftingRecipe(id, recipe);
    }

    private static void aliasCatalog(String researchKey, String catalogKey) {
        Object recipe = ThaumcraftApi.getCraftingRecipes().get(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, catalogKey));
        if (recipe != null) {
            ThaumcraftApi.addMultiblockRecipeToCatalog(
                    ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, researchKey),
                    (ThaumcraftApi.BluePrint) recipe);
        }
    }
}
