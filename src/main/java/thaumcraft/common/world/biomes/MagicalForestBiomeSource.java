package thaumcraft.common.world.biomes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/**
 * Wraps an overworld biome source and injects {@code thaumcraft:magical_forest}.
 * No extra dependencies. Register the codec and point the overworld dimension
 * at this source, or use the Terrablender path requested separately.
 */
public class MagicalForestBiomeSource extends BiomeSource {

    public static final MapCodec<MagicalForestBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("delegate").forGetter(source -> source.delegate),
                    Biome.CODEC.fieldOf("magical_forest").forGetter(source -> source.magicalForest),
                    Codec.LONG.optionalFieldOf("seed", 0L).forGetter(source -> source.seed),
                    Codec.INT.optionalFieldOf("weight", MagicalForestRegion.DEFAULT_WEIGHT)
                            .forGetter(source -> source.weight)
            ).apply(instance, MagicalForestBiomeSource::new));

    private final BiomeSource delegate;
    private final Holder<Biome> magicalForest;
    private final long seed;
    private final int weight;

    public MagicalForestBiomeSource(BiomeSource delegate, Holder<Biome> magicalForest, long seed, int weight) {
        this.delegate = delegate;
        this.magicalForest = magicalForest;
        this.seed = seed;
        this.weight = weight;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(delegate.possibleBiomes().stream(), Stream.of(magicalForest));
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> original = delegate.getNoiseBiome(x, y, z, sampler);
        if (MagicalForestRegion.shouldInject(seed, x, z, original, weight)) {
            return magicalForest;
        }
        return original;
    }
}
