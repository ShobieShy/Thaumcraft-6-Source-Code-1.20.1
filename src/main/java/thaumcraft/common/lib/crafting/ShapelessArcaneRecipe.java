package thaumcraft.common.lib.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.api.crafting.IArcaneWorkbench;
import thaumcraft.init.ModRecipeTypes;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * ShapelessArcaneRecipe - A shapeless crafting recipe for the Arcane Workbench.
 * 
 * Requires:
 * - Items placed anywhere in the 3x3 grid (order doesn't matter)
 * - Vis drawn from the aura
 * - Primal crystals in the 6 crystal slots
 * - Research unlocked by the player
 */
public class ShapelessArcaneRecipe implements IArcaneRecipe {
    
    private final ResourceLocation id;
    private final String group;
    private final NonNullList<Ingredient> ingredients;
    private final ItemStack result;
    private final int visCost;
    private final AspectList crystals;
    private final String research;
    
    public ShapelessArcaneRecipe(ResourceLocation id, String group,
                                 NonNullList<Ingredient> ingredients, ItemStack result,
                                 int visCost, AspectList crystals, String research) {
        this.id = id;
        this.group = group;
        this.ingredients = ingredients;
        this.result = result;
        this.visCost = visCost;
        this.crystals = crystals;
        this.research = research;
    }
    
    @Override
    public boolean matches(IArcaneWorkbench container, Level level) {
        List<ItemStack> inputs = new ArrayList<>();
        
        // Gather all non-empty items from the 3x3 grid (slots 0-8)
        for (int i = 0; i < 9; i++) {
            ItemStack item = container.getItem(i);
            if (!item.isEmpty()) {
                inputs.add(item);
            }
        }
        
        // Check if input count matches and all ingredients are satisfied
        return inputs.size() == ingredients.size() && RecipeMatcher.findMatches(inputs, ingredients) != null;
    }
    
    @Override
    public ItemStack assemble(IArcaneWorkbench container, net.minecraft.core.HolderLookup.Provider registryAccess) {
        return result.copy();
    }
    
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients.size();
    }
    
    @Override
    public ItemStack getResultItem(net.minecraft.core.HolderLookup.Provider registryAccess) {
        return result;
    }
    
    @Override
    public ResourceLocation getId() {
        return id;
    }
    
    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }
    
    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.ARCANE_WORKBENCH.get();
    }
    
    @Override
    public NonNullList<Ingredient> getIngredients() {
        return ingredients;
    }
    
    @Override
    public String getGroup() {
        return group;
    }
    
    // IArcaneRecipe implementation
    
    @Override
    public int getVis() {
        return visCost;
    }
    
    @Override
    public String getResearch() {
        return research;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }
    
    @Override
    public AspectList getCrystals() {
        return crystals;
    }
    
    /**
     * Serializer for ShapelessArcaneRecipe.
     * Handles JSON parsing and network serialization.
     */
    public static class Serializer extends LegacyRecipeSerializer<ShapelessArcaneRecipe> {
        
        public static final Serializer INSTANCE = new Serializer();
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "arcane_workbench_shapeless");
        
        @Override
        public ShapelessArcaneRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            String group = GsonHelper.getAsString(json, "group", "");
            String research = GsonHelper.getAsString(json, "research", "");
            int visCost = GsonHelper.getAsInt(json, "vis", 0);
            
            AspectList crystals = ThaumcraftCraftingManager.parseAspects(json, "crystals");

            JsonArray ingredientArray = ThaumcraftCraftingManager.firstPresent(json, "ingredients", "input") instanceof JsonArray array
                    ? array
                    : GsonHelper.getAsJsonArray(json, "ingredients");
            NonNullList<Ingredient> ingredients = itemsFromJson(ingredientArray);
            if (ingredients.isEmpty()) {
                throw new JsonParseException("No ingredients for shapeless arcane recipe");
            }
            if (ingredients.size() > 9) {
                throw new JsonParseException("Too many ingredients for shapeless arcane recipe. Max is 9");
            }
            
            // Parse result
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            
            return new ShapelessArcaneRecipe(recipeId, group, ingredients, result, visCost, crystals, research);
        }
        
        private static NonNullList<Ingredient> itemsFromJson(JsonArray jsonArray) {
            NonNullList<Ingredient> list = NonNullList.create();
            for (int i = 0; i < jsonArray.size(); i++) {
                Ingredient ingredient = ThaumcraftCraftingManager.parseIngredient(jsonArray.get(i));
                if (!ingredient.isEmpty()) {
                    list.add(ingredient);
                }
            }
            return list;
        }
        
        @Override
        public @Nullable ShapelessArcaneRecipe fromNetwork(ResourceLocation recipeId, RegistryFriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            String research = buffer.readUtf();
            int visCost = buffer.readVarInt();
            
            // Read crystals
            AspectList crystals = new AspectList();
            int crystalCount = buffer.readVarInt();
            for (int i = 0; i < crystalCount; i++) {
                String aspectName = buffer.readUtf();
                int amount = buffer.readVarInt();
                Aspect aspect = Aspect.getAspect(aspectName);
                if (aspect != null) {
                    crystals.add(aspect, amount);
                }
            }
            
            int ingredientCount = buffer.readVarInt();
            NonNullList<Ingredient> ingredients = NonNullList.withSize(ingredientCount, Ingredient.EMPTY);
            for (int i = 0; i < ingredientCount; i++) {
                ingredients.set(i, Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }
            
            ItemStack result = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
            
            return new ShapelessArcaneRecipe(recipeId, group, ingredients, result, visCost, crystals, research);
        }
        
        @Override
        public void toNetwork(RegistryFriendlyByteBuf buffer, ShapelessArcaneRecipe recipe) {
            buffer.writeUtf(recipe.group);
            buffer.writeUtf(recipe.research);
            buffer.writeVarInt(recipe.visCost);
            
            // Write crystals
            Aspect[] aspects = recipe.crystals.getAspects();
            buffer.writeVarInt(aspects.length);
            for (Aspect aspect : aspects) {
                buffer.writeUtf(aspect.getTag());
                buffer.writeVarInt(recipe.crystals.getAmount(aspect));
            }
            
            buffer.writeVarInt(recipe.ingredients.size());
            for (Ingredient ingredient : recipe.ingredients) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
            }
            
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.result);
        }
    }
}
