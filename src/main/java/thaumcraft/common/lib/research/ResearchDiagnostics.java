package thaumcraft.common.lib.research;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.crafting.RecipeLookup;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.api.research.ResearchStage;
import thaumcraft.api.research.ScanAspect;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.common.lib.capabilities.PlayerKnowledge;
import thaumcraft.common.lib.crafting.RecipeMagicDust;
import thaumcraft.init.ModItems;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Server-start verification for research loading, recipe lookup, and survival recipes.
 */
public final class ResearchDiagnostics {

    private ResearchDiagnostics() {
    }

    public static void verify(MinecraftServer server) {
        RecipeManager recipes = server.getRecipeManager();
        int entries = 0;
        int recipeRefs = 0;
        List<String> brokenRecipes = new ArrayList<>();

        for (var category : ResearchCategories.researchCategories.values()) {
            for (ResearchEntry entry : category.research.values()) {
                entries++;
                if (entry.getStages() == null) {
                    continue;
                }
                for (ResearchStage stage : entry.getStages()) {
                    if (stage.getRecipes() == null) {
                        continue;
                    }
                    for (ResourceLocation recipeId : stage.getRecipes()) {
                        recipeRefs++;
                        if (!RecipeLookup.exists(recipeId, recipes)) {
                            brokenRecipes.add(entry.getKey() + " -> " + recipeId);
                        }
                    }
                }
                if (entry.getAddenda() != null) {
                    for (var addendum : entry.getAddenda()) {
                        if (addendum.getRecipes() == null) {
                            continue;
                        }
                        for (ResourceLocation recipeId : addendum.getRecipes()) {
                            recipeRefs++;
                            if (!RecipeLookup.exists(recipeId, recipes)) {
                                brokenRecipes.add(entry.getKey() + " addendum -> " + recipeId);
                            }
                        }
                    }
                }
            }
        }

        Thaumcraft.LOGGER.info("[ProgressionCheck] Research entries loaded: {}", entries);
        Thaumcraft.LOGGER.info("[ProgressionCheck] Research recipe refs: {}, broken: {}", recipeRefs, brokenRecipes.size());
        for (String broken : brokenRecipes) {
            Thaumcraft.LOGGER.warn("[ProgressionCheck] Broken recipe ref: {}", broken);
        }

        verifySalisMundus(recipes);
        verifyArcaneGates(recipes);
        verifyScanners();
        verifyResearchStatus();
    }

    private static void verifySalisMundus(RecipeManager recipes) {
        var recipe = recipes.byKey(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "salis_mundus"));
        if (recipe.isEmpty() || !(recipe.get().value() instanceof RecipeMagicDust magicDust)) {
            Thaumcraft.LOGGER.warn("[ProgressionCheck] thaumcraft:salis_mundus recipe missing or wrong type");
            return;
        }

        TransientCraftingContainer container = new TransientCraftingContainer(
                new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
                    @Override
                    public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {
                        return ItemStack.EMPTY;
                    }

                    @Override
                    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                        return true;
                    }
                }, 3, 3);
        container.setItem(0, new ItemStack(Items.BOWL));
        container.setItem(1, new ItemStack(Items.FLINT));
        container.setItem(2, new ItemStack(Items.REDSTONE));
        container.setItem(3, new ItemStack(ModItems.VIS_CRYSTAL_AIR.get()));
        container.setItem(4, new ItemStack(ModItems.VIS_CRYSTAL_FIRE.get()));
        container.setItem(5, new ItemStack(ModItems.VIS_CRYSTAL_WATER.get()));

        boolean matches = magicDust.matches(thaumcraft.common.lib.utils.CraftingInputs.of(container), null);
        boolean fake = RecipeLookup.exists(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "salis_mundus_fake"), recipes);
        Thaumcraft.LOGGER.info("[ProgressionCheck] salis_mundus matches survival crystals: {}, fake recipe: {}", matches, fake);
    }

    private static void verifyArcaneGates(RecipeManager recipes) {
        checkRecipe(recipes, "arcane_workbench/thaumometer", "FIRSTSTEPS@2");
        checkRecipe(recipes, "arcane_workbench/scribing_tools", "FIRSTSTEPS");
        checkRecipe(recipes, "arcane_workbench/research_table", "FIRSTSTEPS");
        boolean arcaneStone = recipes.byKey(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "crafting/arcane_stone")).isPresent();
        boolean focus = recipes.byKey(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "crucible/focus_basic")).isPresent();
        Thaumcraft.LOGGER.info("[ProgressionCheck] arcane_stone loaded: {}, focus_basic loaded: {}", arcaneStone, focus);
    }

    private static void checkRecipe(RecipeManager recipes, String path, String expectedResearch) {
        var recipe = recipes.byKey(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, path));
        if (recipe.isEmpty()) {
            Thaumcraft.LOGGER.warn("[ProgressionCheck] Missing recipe {}", path);
            return;
        }
        String research = "";
        if (recipe.get().value() instanceof thaumcraft.api.crafting.IArcaneRecipe arcane) {
            research = arcane.getResearch();
        }
        Thaumcraft.LOGGER.info("[ProgressionCheck] {} research gate: {} (expected {})", path, research, expectedResearch);
    }

    private static void verifyScanners() {
        int aspectScanners = 0;
        boolean matIron = false, matBrass = false, matThaumium = false, matVoid = false, spit = false;
        for (var thing : ScanningManager.getScannableThings()) {
            if (thing instanceof ScanAspect) {
                aspectScanners++;
            }
            String key;
            try {
                key = thing.getResearchKey(null, null);
            } catch (Exception ignored) {
                continue;
            }
            if ("f_MATIRON".equals(key)) matIron = true;
            if ("f_MATBRASS".equals(key)) matBrass = true;
            if ("f_MATTHAUMIUM".equals(key)) matThaumium = true;
            if ("f_MATVOID".equals(key)) matVoid = true;
            if ("f_spit".equals(key)) spit = true;
        }
        Thaumcraft.LOGGER.info("[ProgressionCheck] ScanAspect count: {} / aspects: {}", aspectScanners, Aspect.aspects.size());
        Thaumcraft.LOGGER.info("[ProgressionCheck] material/spit scanners iron={} brass={} thaumium={} void={} spit={}",
                matIron, matBrass, matThaumium, matVoid, spit);
    }

    private static void verifyResearchStatus() {
        PlayerKnowledge.DefaultImpl knowledge = new PlayerKnowledge.DefaultImpl();
        knowledge.addResearch("FIRSTSTEPS");
        knowledge.setResearchStage("FIRSTSTEPS", 1);
        IPlayerKnowledge.EnumResearchStatus stage1 = knowledge.getResearchStatus("FIRSTSTEPS");
        knowledge.setResearchStage("FIRSTSTEPS", 4);
        IPlayerKnowledge.EnumResearchStatus done = knowledge.getResearchStatus("FIRSTSTEPS");
        Thaumcraft.LOGGER.info("[ProgressionCheck] FIRSTSTEPS stage 1 status: {}, after final stage: {}", stage1, done);
    }
}
