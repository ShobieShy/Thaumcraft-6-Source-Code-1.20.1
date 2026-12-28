package thaumcraft.common.lib.crafting;

import thaumcraft.common.lib.utils.ItemStackData;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.CraftingHelper;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.crafting.IThaumcraftRecipe;
import thaumcraft.init.ModRecipeTypes;

import javax.annotation.Nullable;

/**
 * CrucibleRecipeType - A Recipe implementation for crucible alchemy.
 *
 * Crucible recipes require:
 * - A catalyst item thrown into the crucible
 * - Required aspects (essentia) already dissolved in the crucible
 * - Research unlocked by the player
 *
 * The catalyst is consumed and the aspects are removed from the crucible
 * to produce the output item.
 */
public class CrucibleRecipeType implements Recipe<SingleRecipeInput>, IThaumcraftRecipe {

    private final ResourceLocation id;
    private final String group;
    private final Ingredient catalyst;
    private final CompoundTag catalystNbt;
    private final AspectList aspects;
    private final ItemStack result;
    private final String research;

    public CrucibleRecipeType(ResourceLocation id, String group, Ingredient catalyst,
                              AspectList aspects, ItemStack result, String research) {
        this(id, group, catalyst, null, aspects, result, research);
    }

    public CrucibleRecipeType(ResourceLocation id, String group, Ingredient catalyst,
                              @Nullable CompoundTag catalystNbt, AspectList aspects,
                              ItemStack result, String research) {
        this.id = id;
        this.group = group;
        this.catalyst = catalyst;
        this.catalystNbt = catalystNbt == null || catalystNbt.isEmpty() ? null : catalystNbt.copy();
        this.aspects = aspects;
        this.result = result;
        this.research = research;
    }

    /**
     * Standard Recipe.matches() - not typically used for crucible recipes
     * since they don't use a standard crafting grid.
     */
    @Override
    public boolean matches(SingleRecipeInput container, Level level) {
        // Crucible matching is handled differently - via matchesCrucible()
        return false;
    }

    /**
     * Check if this recipe matches the given crucible state.
     *
     * @param crucibleAspects The aspects currently in the crucible
     * @param catalystStack The item being thrown in
     * @return true if the recipe can be crafted
     */
    public boolean matchesCrucible(AspectList crucibleAspects, ItemStack catalystStack) {
        if (!catalystMatches(catalystStack)) return false;
        if (crucibleAspects == null) return false;

        // Check all required aspects are present in sufficient amounts
        for (Aspect aspect : aspects.getAspects()) {
            if (crucibleAspects.getAmount(aspect) < aspects.getAmount(aspect)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Check if the given item can act as a catalyst for this recipe.
     */
    public boolean catalystMatches(ItemStack catalystStack) {
        if (catalystStack == null || catalystStack.isEmpty()) {
            return false;
        }
        if (!catalyst.test(catalystStack)) {
            return false;
        }
        return nbtMatches(catalystStack, catalystNbt);
    }

    /**
     * Match optional catalyst NBT against an item stack.
     * Legacy recipe JSON uses {@code aspect:"vitium"} while filled phials store
     * {@code Aspects:[{key,amount}]}; both forms are accepted.
     */
    public static boolean nbtMatches(ItemStack stack, @Nullable CompoundTag required) {
        if (required == null || required.isEmpty()) {
            return true;
        }
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        if (required.contains("aspect")) {
            Aspect requiredAspect = Aspect.getAspect(required.getString("aspect"));
            if (requiredAspect == null || !stackContainsAspect(stack, requiredAspect)) {
                return false;
            }
            if (required.getAllKeys().size() == 1) {
                return true;
            }
        }

        CompoundTag stackTag = ItemStackData.getTag(stack);
        if (stackTag == null) {
            return required.contains("aspect") && required.getAllKeys().size() == 1;
        }

        for (String key : required.getAllKeys()) {
            if ("aspect".equals(key)) {
                continue;
            }
            if (!stackTag.contains(key)) {
                return false;
            }
            Tag requiredTag = required.get(key);
            Tag stackValue = stackTag.get(key);
            if (requiredTag == null || stackValue == null || !NbtUtils.compareNbt(requiredTag, stackValue, true)) {
                return false;
            }
        }
        return true;
    }

    private static boolean stackContainsAspect(ItemStack stack, Aspect aspect) {
        if (stack.getItem() instanceof IEssentiaContainerItem container) {
            AspectList contained = container.getAspects(stack);
            if (contained != null && contained.getAmount(aspect) > 0) {
                return true;
            }
        }

        CompoundTag tag = ItemStackData.getTag(stack);
        if (tag == null) {
            return false;
        }
        if (tag.contains("aspect") && aspect.getTag().equals(tag.getString("aspect"))) {
            return true;
        }
        if (tag.contains("Aspects", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Aspects", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                if (aspect.getTag().equals(entry.getString("key")) && entry.getInt("amount") > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Creates a new AspectList with the required aspects removed.
     */
    public AspectList removeMatchingAspects(AspectList crucibleAspects) {
        AspectList result = crucibleAspects.copy();
        for (Aspect aspect : aspects.getAspects()) {
            result.remove(aspect, aspects.getAmount(aspect));
        }
        return result;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput container, net.minecraft.core.HolderLookup.Provider registryAccess) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true; // Crucible doesn't use dimensions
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

    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.CRUCIBLE.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, catalyst);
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

    public Ingredient getCatalyst() {
        return catalyst;
    }

    @Nullable
    public CompoundTag getCatalystNbt() {
        return catalystNbt == null ? null : catalystNbt.copy();
    }

    public AspectList getAspects() {
        return aspects;
    }

    /**
     * Serializer for CrucibleRecipeType.
     */
    public static class Serializer extends LegacyRecipeSerializer<CrucibleRecipeType> {

        public static final Serializer INSTANCE = new Serializer();
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, "crucible");

        @Override
        public CrucibleRecipeType fromJson(ResourceLocation recipeId, JsonObject json) {
            String group = GsonHelper.getAsString(json, "group", "");
            String research = GsonHelper.getAsString(json, "research", "");

            JsonElement catalystJson = ThaumcraftCraftingManager.firstPresent(json, "catalyst", "ingredient", "input");
            ParsedCatalyst parsed = parseCatalyst(catalystJson);

            AspectList aspects = ThaumcraftCraftingManager.parseAspects(json, "aspects");
            ItemStack result = ThaumcraftCraftingManager.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));

            return new CrucibleRecipeType(recipeId, group, parsed.ingredient, parsed.nbt, aspects, result, research);
        }

        @Override
        public @Nullable CrucibleRecipeType fromNetwork(ResourceLocation recipeId, RegistryFriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            String research = buffer.readUtf();

            Ingredient catalyst = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            CompoundTag catalystNbt = buffer.readBoolean() ? buffer.readNbt() : null;
            if (catalystNbt != null && catalystNbt.isEmpty()) {
                catalystNbt = null;
            }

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

            return new CrucibleRecipeType(recipeId, group, catalyst, catalystNbt, aspects, result, research);
        }

        @Override
        public void toNetwork(RegistryFriendlyByteBuf buffer, CrucibleRecipeType recipe) {
            buffer.writeUtf(recipe.group);
            buffer.writeUtf(recipe.research);

            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.catalyst);
            if (recipe.catalystNbt != null) {
                buffer.writeBoolean(true);
                buffer.writeNbt(recipe.catalystNbt);
            } else {
                buffer.writeBoolean(false);
            }

            Aspect[] aspectArray = recipe.aspects.getAspects();
            buffer.writeVarInt(aspectArray.length);
            for (Aspect aspect : aspectArray) {
                buffer.writeUtf(aspect.getTag());
                buffer.writeVarInt(recipe.aspects.getAmount(aspect));
            }

            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.result);
        }

        private static ParsedCatalyst parseCatalyst(@Nullable JsonElement catalystJson) {
            if (catalystJson == null || catalystJson.isJsonNull()) {
                return new ParsedCatalyst(Ingredient.EMPTY, null);
            }

            CompoundTag nbt = null;
            Ingredient ingredient = Ingredient.EMPTY;
            if (catalystJson.isJsonObject()) {
                JsonObject obj = catalystJson.getAsJsonObject();
                nbt = parseNbtElement(obj.get("nbt"));

                if (obj.has("type")) {
                    String type = GsonHelper.getAsString(obj, "type");
                    boolean forgeNbt = "forge:nbt".equals(type) || "forge:partial_nbt".equals(type);
                    // Legacy aspect tags cannot be satisfied by strict/partial NBT ingredients
                    // because filled phials store Aspects lists rather than aspect:"vitium".
                    if (forgeNbt && nbt != null && nbt.contains("aspect")) {
                        ingredient = parseItemOrTagIngredient(obj);
                    } else {
                        ingredient = ThaumcraftCraftingManager.parseIngredient(obj);
                    }
                } else {
                    ingredient = parseItemOrTagIngredient(obj);
                }
            } else {
                ingredient = ThaumcraftCraftingManager.parseIngredient(catalystJson);
            }

            return new ParsedCatalyst(ingredient, nbt);
        }

        private static Ingredient parseItemOrTagIngredient(JsonObject obj) {
            JsonObject copy = obj.deepCopy();
            copy.remove("nbt");
            copy.remove("type");
            if (copy.has("item") || copy.has("tag")) {
                return ThaumcraftCraftingManager.parseIngredient(copy);
            }
            return ThaumcraftCraftingManager.parseIngredient(obj);
        }

        @Nullable
        static CompoundTag parseNbtElement(@Nullable JsonElement nbtElement) {
            if (nbtElement == null || nbtElement.isJsonNull()) {
                return null;
            }
            try {
                if (nbtElement.isJsonPrimitive()) {
                    Tag parsed = TagParser.parseTag(nbtElement.getAsString());
                    if (parsed instanceof CompoundTag compound) {
                        return compound;
                    }
                    throw new JsonParseException("Catalyst nbt must be a compound tag");
                }
                if (nbtElement.isJsonObject()) {
                    try {
                        Tag parsed = TagParser.parseTag(nbtElement.toString());
                        if (parsed instanceof CompoundTag compound) {
                            return compound;
                        }
                    } catch (CommandSyntaxException ignored) {
                        // Fall through to JSON object conversion
                    }
                    return ThaumcraftCraftingManager.jsonObjectToNbt(nbtElement.getAsJsonObject());
                }
            } catch (CommandSyntaxException e) {
                throw new JsonParseException("Invalid catalyst nbt: " + nbtElement, e);
            }
            throw new JsonParseException("Catalyst nbt must be a SNBT string or object");
        }

        private record ParsedCatalyst(Ingredient ingredient, @Nullable CompoundTag nbt) {
        }
    }
}
