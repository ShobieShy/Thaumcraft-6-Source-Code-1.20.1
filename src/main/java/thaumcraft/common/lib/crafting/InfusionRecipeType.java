package thaumcraft.common.lib.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.IThaumcraftRecipe;
import thaumcraft.common.lib.capabilities.ThaumcraftCapabilities;
import thaumcraft.init.ModRecipeTypes;

import javax.annotation.Nullable;
import java.util.List;

/**
 * InfusionRecipeType - A Recipe implementation for infusion altar crafting.
 * 
 * Infusion recipes require:
 * - A central item on the runic matrix
 * - Component items placed on pedestals around the altar
 * - Essentia from nearby jars
 * - Research unlocked by the player
 * 
 * The infusion process consumes the central item and components,
 * drains essentia, and produces the output item.
 */
public class InfusionRecipeType implements Recipe<SingleRecipeInput>, IThaumcraftRecipe {
    
    private final ResourceLocation id;
    private final String group;
    private final Ingredient centralItem;
    private final NonNullList<Ingredient> components;
    private final AspectList aspects;
    private final ItemStack result;
    private final String research;
    private final int instability;
    
    public InfusionRecipeType(ResourceLocation id, String group, Ingredient centralItem,
                              NonNullList<Ingredient> components, AspectList aspects,
                              ItemStack result, String research, int instability) {
        this.id = id;
        this.group = group;
        this.centralItem = centralItem;
        this.components = components;
        this.aspects = aspects;
        this.result = result;
        this.research = research;
        this.instability = instability;
    }
    
    /**
     * Standard Recipe.matches() - not typically used for infusion recipes
     * since they don't use a standard crafting grid.
     */
    @Override
    public boolean matches(SingleRecipeInput container, Level level) {
        // Infusion matching is handled differently - via matchesInfusion()
        return false;
    }
    
    /**
     * Check if this recipe matches the current infusion altar state.
     * 
     * @param pedestalItems Items on the pedestals around the altar
     * @param centralItemStack The item on the runic matrix
     * @param level The world
     * @param player The player crafting
     * @return true if the recipe can be crafted
     */
    public boolean matchesInfusion(List<ItemStack> pedestalItems, ItemStack centralItemStack,
                                    Level level, Player player) {
        // Check research requirement
        if (research != null && !research.isEmpty()) {
            if (!ThaumcraftCapabilities.isResearchKnown(player, research)) {
                return false;
            }
        }
        
        // Check central item (empty ingredient means any item is valid)
        if (centralItem != Ingredient.EMPTY && !centralItem.test(centralItemStack)) {
            return false;
        }
        
        // Check pedestal components using RecipeMatcher for shapeless matching
        return RecipeMatcher.findMatches(pedestalItems, components) != null;
    }
    
    @Override
    public ItemStack assemble(SingleRecipeInput container, net.minecraft.core.HolderLookup.Provider registryAccess) {
        return result.copy();
    }
    
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true; // Infusion doesn't use dimensions
    }
    
    @Override
    public ItemStack getResultItem(net.minecraft.core.HolderLookup.Provider registryAccess) {
        return result;
    }
    
    public ItemStack getResultItem() {
        return result.copy();
    }
    
    public ResourceLocation getRecipeId() {
        return id;
    }
    
    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }
    
    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.INFUSION.get();
    }
    
    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> allIngredients = NonNullList.create();
        allIngredients.add(centralItem);
        allIngredients.addAll(components);
        return allIngredients;
    }
    
    @Override
    public String getGroup() {
        return group;
    }
    
    @Override
    public String getResearch() {
        return research;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }
    
    public Ingredient getCentralItem() {
        return centralItem;
    }
    
    public NonNullList<Ingredient> getComponents() {
        return components;
    }
    
    public AspectList getAspects() {
        return aspects;
    }
    
    public int getInstability() {
        return instability;
    }
    
    /**
     * Gets the recipe output, potentially modified based on input.
     * Override this in subclasses for recipes that modify the output based on input properties.
     */
    public ItemStack getRecipeOutput(Player player, ItemStack input, List<ItemStack> pedestalItems) {
        return result.copy();
    }
    
    /**
     * Gets the aspects required, potentially modified based on input.
     * Override this in subclasses for recipes with variable essentia costs.
     */
    public AspectList getAspects(Player player, ItemStack input, List<ItemStack> pedestalItems) {
        return aspects;
    }
    
    /**
     * Gets the instability level, potentially modified based on input.
     * Override this in subclasses for recipes with variable instability.
     */
    public int getInstability(Player player, ItemStack input, List<ItemStack> pedestalItems) {
        return instability;
    }
    
    /**
     * Serializer for InfusionRecipeType.
     */
    public static class Serializer extends LegacyRecipeSerializer<InfusionRecipeType> {
        
        public static final Serializer INSTANCE = new Serializer();
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "infusion");
        
        @Override
        public InfusionRecipeType fromJson(ResourceLocation recipeId, JsonObject json) {
            String group = GsonHelper.getAsString(json, "group", "");
            String research = GsonHelper.getAsString(json, "research", "");
            int instability = GsonHelper.getAsInt(json, "instability", 0);
            
            JsonElement centralJson = ThaumcraftCraftingManager.firstPresent(json, "central", "center", "input");
            Ingredient centralItem = centralJson != null
                ? ThaumcraftCraftingManager.parseIngredient(centralJson)
                : Ingredient.EMPTY;

            NonNullList<Ingredient> components = NonNullList.create();
            JsonElement componentsJson = ThaumcraftCraftingManager.firstPresent(json, "components", "ingredients");
            if (componentsJson != null && componentsJson.isJsonArray()) {
                JsonArray componentsArray = componentsJson.getAsJsonArray();
                for (int i = 0; i < componentsArray.size(); i++) {
                    Ingredient ingredient = ThaumcraftCraftingManager.parseIngredient(componentsArray.get(i));
                    if (!ingredient.isEmpty()) {
                        components.add(ingredient);
                    }
                }
            }

            AspectList aspects = ThaumcraftCraftingManager.parseAspects(json, "aspects");
            
            // Parse result
            ItemStack result = ThaumcraftCraftingManager.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            
            return new InfusionRecipeType(recipeId, group, centralItem, components, aspects, result, research, instability);
        }
        
        @Override
        public @Nullable InfusionRecipeType fromNetwork(ResourceLocation recipeId, RegistryFriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            String research = buffer.readUtf();
            int instability = buffer.readVarInt();
            
            Ingredient centralItem = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            
            // Read components
            int componentCount = buffer.readVarInt();
            NonNullList<Ingredient> components = NonNullList.withSize(componentCount, Ingredient.EMPTY);
            for (int i = 0; i < componentCount; i++) {
                components.set(i, Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }
            
            // Read aspects
            AspectList aspects = new AspectList();
            int aspectCount = buffer.readVarInt();
            for (int i = 0; i < aspectCount; i++) {
                String aspectName = buffer.readUtf();
                int amount = buffer.readVarInt();
                Aspect aspect = Aspect.getAspect(aspectName);
                if (aspect != null) {
                    aspects.add(aspect, amount);
                }
            }
            
            ItemStack result = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
            
            return new InfusionRecipeType(recipeId, group, centralItem, components, aspects, result, research, instability);
        }
        
        @Override
        public void toNetwork(RegistryFriendlyByteBuf buffer, InfusionRecipeType recipe) {
            buffer.writeUtf(recipe.group);
            buffer.writeUtf(recipe.research);
            buffer.writeVarInt(recipe.instability);
            
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.centralItem);
            
            // Write components
            buffer.writeVarInt(recipe.components.size());
            for (Ingredient component : recipe.components) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, component);
            }
            
            // Write aspects
            Aspect[] aspectArray = recipe.aspects.getAspects();
            buffer.writeVarInt(aspectArray.length);
            for (Aspect aspect : aspectArray) {
                buffer.writeUtf(aspect.getTag());
                buffer.writeVarInt(recipe.aspects.getAmount(aspect));
            }
            
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.result);
        }
    }
}
