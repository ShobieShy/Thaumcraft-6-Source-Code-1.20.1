package thaumcraft.common.lib.crafting;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.stream.Stream;

/**
 * Adapter that keeps 1.20-style JSON/network recipe serializers working on 1.21.
 */
public abstract class LegacyRecipeSerializer<T extends Recipe<?>> implements RecipeSerializer<T> {

    public abstract T fromJson(ResourceLocation recipeId, JsonObject json);

    public abstract T fromNetwork(ResourceLocation recipeId, RegistryFriendlyByteBuf buffer);

    public abstract void toNetwork(RegistryFriendlyByteBuf buffer, T recipe);

    @Override
    public MapCodec<T> codec() {
        return new MapCodec<>() {
            @Override
            public <T1> DataResult<T1> encode(T input, DynamicOps<T1> ops, RecordBuilder<T1> prefix) {
                return DataResult.success(prefix.build(ops.emptyMap()).result().orElse(ops.emptyMap()));
            }

            @Override
            public <T1> DataResult<T> decode(DynamicOps<T1> ops, MapLike<T1> input) {
                JsonObject json = new JsonObject();
                input.entries().forEach(pair -> {
                    String key = ops.getStringValue(pair.getFirst()).result().orElse("unknown");
                    json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, pair.getSecond()));
                });
                try {
                    return DataResult.success(fromJson(ResourceLocation.fromNamespaceAndPath("thaumcraft", "dynamic"), json));
                } catch (Exception e) {
                    return DataResult.error(() -> "Failed to parse Thaumcraft recipe: " + e.getMessage());
                }
            }

            @Override
            public <T1> Stream<T1> keys(DynamicOps<T1> ops) {
                return Stream.empty();
            }
        };
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
        return StreamCodec.of(this::toNetwork, buf -> fromNetwork(ResourceLocation.fromNamespaceAndPath("thaumcraft", "network"), buf));
    }
}
