package thaumcraft.api.crafting;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import thaumcraft.api.internal.CommonInternals;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves Thaumonomicon recipe IDs against catalogs and the recipe manager.
 * Research JSON uses short IDs such as {@code thaumcraft:thaumometer}, while
 * datapack recipes live under folders such as {@code thaumcraft:arcane_workbench/thaumometer}.
 */
public final class RecipeLookup {

    private static final String[] PREFIXES = {
            "arcane_workbench/",
            "crucible/",
            "infusion/",
            "crafting/",
            "smelting/",
            "blasting/",
            "infusion_enchantment/"
    };

    private static final Map<String, String> ALIASES = new HashMap<>();

    static {
        alias("thaumcraft:phial", "thaumcraft:crafting/phial_empty");
        alias("thaumcraft:arcane_brick", "thaumcraft:crafting/arcane_stone_brick");
        alias("thaumcraft:seal_provide", "thaumcraft:crucible/seal_provider");
        alias("thaumcraft:voidingot", "thaumcraft:crucible/void_ingot");
        alias("thaumcraft:arcane_workbench_charger", "thaumcraft:arcane_workbench/workbench_charger");
        alias("thaumcraft:metal_purification_iron", "thaumcraft:crucible/cluster_iron");
        alias("thaumcraft:metal_purification_gold", "thaumcraft:crucible/cluster_gold");
        alias("thaumcraft:metal_purification_cinnabar", "thaumcraft:crucible/cluster_cinnabar");
        alias("thaumcraft:metal_purification_copper", "thaumcraft:crucible/cluster_copper");
        alias("thaumcraft:ie_burrowing_fake", "thaumcraft:infusion_enchantment/burrowing");
        alias("thaumcraft:ie_collector_fake", "thaumcraft:infusion_enchantment/collector");
        alias("thaumcraft:ie_destructive_fake", "thaumcraft:infusion_enchantment/destructive");
        alias("thaumcraft:ie_refining_fake", "thaumcraft:infusion_enchantment/refining");
        alias("thaumcraft:ie_sounding_fake", "thaumcraft:infusion_enchantment/sounding");
        alias("thaumcraft:ie_arcing_fake", "thaumcraft:infusion_enchantment/arcing");
        alias("thaumcraft:ie_essence_fake", "thaumcraft:infusion_enchantment/essence");
        alias("thaumcraft:ie_lamplight_fake", "thaumcraft:infusion_enchantment/lamplight");
        alias("thaumcraft:infusion_altar", "thaumcraft:infusionaltar");
        alias("thaumcraft:infusion_altar_ancient", "thaumcraft:infusionaltarancient");
        alias("thaumcraft:infusion_altar_eldritch", "thaumcraft:infusionaltareldritch");
        alias("thaumcraft:golem_press", "thaumcraft:golempress");
        alias("thaumcraft:activatorrail", "thaumcraft:arcane_workbench/activator_rail");
        alias("thaumcraft:biothaumic_mind", "thaumcraft:infusion/biothaumic_mind");
    }

    private RecipeLookup() {
    }

    private static void alias(String from, String to) {
        ALIASES.put(from, to);
    }

    public static Object find(ResourceLocation id, RecipeManager recipeManager) {
        if (id == null) {
            return null;
        }

        Object found = findExact(id, recipeManager);
        if (found != null) {
            return found;
        }

        String alias = ALIASES.get(id.toString());
        if (alias != null) {
            found = findExact(ResourceLocation.parse(alias), recipeManager);
            if (found != null) {
                return found;
            }
            found = findPrefixed(ResourceLocation.parse(alias), recipeManager);
            if (found != null) {
                return found;
            }
        }

        return findPrefixed(id, recipeManager);
    }

    public static boolean exists(ResourceLocation id, RecipeManager recipeManager) {
        return find(id, recipeManager) != null;
    }

    private static Object findPrefixed(ResourceLocation id, RecipeManager recipeManager) {
        if (id.getPath().contains("/")) {
            return null;
        }
        for (String prefix : PREFIXES) {
            Object found = findExact(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), prefix + id.getPath()), recipeManager);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static Object findExact(ResourceLocation id, RecipeManager recipeManager) {
        IThaumcraftRecipe catalog = CommonInternals.getCatalogRecipe(id);
        if (catalog != null) {
            return catalog;
        }
        Object fake = CommonInternals.getCatalogRecipeFake(id);
        if (fake != null) {
            return fake;
        }
        if (recipeManager != null) {
            Optional<? extends Recipe<?>> recipe = recipeManager.byKey(id);
            if (recipe.isPresent()) {
                return recipe.get();
            }
        }
        return null;
    }
}
