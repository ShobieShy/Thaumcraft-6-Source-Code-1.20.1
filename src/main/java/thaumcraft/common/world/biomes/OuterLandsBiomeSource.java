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
 * Outer Lands biome source. Every quart samples {@code thaumcraft:eldritch}.
 */
public class OuterLandsBiomeSource extends BiomeSource {

    public static final MapCodec<OuterLandsBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Biome.CODEC.fieldOf("biome").forGetter(source -> source.biome)
            ).apply(instance, OuterLandsBiomeSource::new));

    private final Holder<Biome> biome;

    public OuterLandsBiomeSource(Holder<Biome> biome) {
        this.biome = biome;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(biome);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return biome;
    }
}
