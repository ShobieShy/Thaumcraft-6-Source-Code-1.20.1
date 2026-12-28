package thaumcraft.common.lib.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;

import javax.annotation.Nullable;

public class InfusionEnchantmentRecipeSerializer extends LegacyRecipeSerializer<InfusionEnchantmentRecipe> {
    
    public static final InfusionEnchantmentRecipeSerializer INSTANCE = new InfusionEnchantmentRecipeSerializer();
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "infusion_enchantment");
    
    @Override
    public InfusionEnchantmentRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
        String enchantmentName = GsonHelper.getAsString(json, "enchantment");
        EnumInfusionEnchantment enchantment = EnumInfusionEnchantment.valueOf(enchantmentName.toUpperCase());
        
        NonNullList<Ingredient> components = NonNullList.create();
        var componentsJson = ThaumcraftCraftingManager.firstPresent(json, "components", "ingredients");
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
        
        return new InfusionEnchantmentRecipe(recipeId, enchantment, aspects, components);
    }
    
    @Override
    public @Nullable InfusionEnchantmentRecipe fromNetwork(ResourceLocation recipeId, RegistryFriendlyByteBuf buffer) {
        int enchantmentOrdinal = buffer.readVarInt();
        EnumInfusionEnchantment enchantment = EnumInfusionEnchantment.values()[enchantmentOrdinal];
        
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
        
        return new InfusionEnchantmentRecipe(recipeId, enchantment, aspects, components);
    }
    
    @Override
    public void toNetwork(RegistryFriendlyByteBuf buffer, InfusionEnchantmentRecipe recipe) {
        buffer.writeVarInt(recipe.enchantment.ordinal());
        
        // Write components
        buffer.writeVarInt(recipe.getComponents().size());
        for (Ingredient component : recipe.getComponents()) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, component);
        }
        
        // Write aspects
        Aspect[] aspectArray = recipe.getAspects().getAspects();
        buffer.writeVarInt(aspectArray.length);
        for (Aspect aspect : aspectArray) {
            buffer.writeUtf(aspect.getTag());
            buffer.writeVarInt(recipe.getAspects().getAmount(aspect));
        }
    }
}
