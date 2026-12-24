# Worldgen stream integrator requests

Owned Java in `thaumcraft.common.world` (except `aura/`) is updated on `cursor/modernize-worldgen-fc50`. Shared registration, dimension JSON, and datapack files still need integrator work. This stream did not edit `init/**`, `Thaumcraft.java`, `build.gradle`, or `src/main/resources`.

## Biome source / chunk generator registration

Register these codecs during mod setup (biome source and chunk generator registries):

| Registry | ID | Codec |
|---|---|---|
| `Registries.BIOME_SOURCE` | `thaumcraft:magical_forest` | `MagicalForestBiomeSource.CODEC` |
| `Registries.BIOME_SOURCE` | `thaumcraft:outer_lands` | `OuterLandsBiomeSource.CODEC` |
| `Registries.CHUNK_GENERATOR` | `thaumcraft:outer_lands` | `OuterLandsChunkGenerator.CODEC` |

No-extra-dependency Magical Forest injection:

- Wrap the overworld biome source with `thaumcraft:magical_forest`.
- `delegate`: existing overworld `minecraft:multi_noise` source.
- `magical_forest`: `thaumcraft:magical_forest`.
- `weight`: 1.12 default `5` (`biomeMagicalForestWeight`).
- `seed`: world seed if available; `0` still produces stable regions.

Eerie policy (`EerieGeneration`): 1.12 registered `thaumcraft:eerie` but never added it to `BiomeManager`. Do **not** inject Eerie into overworld generation. Keep the biome JSON for taint conversion, commands, and datapacks.

## Outer Lands dimension

Add datapack dimension files (this stream cannot write JSON):

- `data/thaumcraft/dimension_type/outer_lands.json` — no skylight, no ceiling, bed works false, respawn anchor false, min Y 0, height 128, logical height 128.
- `data/thaumcraft/dimension/outer_lands.json` — generator `thaumcraft:outer_lands` with biome source `thaumcraft:outer_lands` and biome `thaumcraft:eldritch`.
- Level stem / `ModConfig` Outer Lands id `-42` equivalent: `thaumcraft:outer_lands`.

The generator builds a deterministic eldritch-tile labyrinth (floor Y 50, ceiling Y 61). It is a playable Outer Lands stand-in; the full 1.12 maze decorator (rooms, loot, bosses) is still a later content pass.

## Terrablender (optional, popular 1.20.1 path)

If the pack later accepts an extra dependency, Terrablender region registration is the usual way to add Magical Forest to the overworld. Do **not** require it for the current compile. The `MagicalForestBiomeSource` path above compiles with vanilla/Forge only.

If Terrablender is added:

1. Add Terrablender to `build.gradle`.
2. Register a region that places `thaumcraft:magical_forest` in warm/cool overworld climates at weight 5.
3. Keep `MagicalForestBiomeSource` as the no-dependency fallback.

## Structure piece + barrow structure JSON

`BarrowStructure` is now a coded structure (`simpleCodec`) with `BarrowPiece`. It no longer needs template pools.

Still required before `BarrowStructure` can generate:

1. Register structure piece type `thaumcraft:barrow` as `BarrowPiece.TYPE` in `Registries.STRUCTURE_PIECE`.
2. Add `data/thaumcraft/worldgen/structure/barrow.json`:
   - `type`: `thaumcraft:barrow`
   - biomes: overworld tag
   - step: `surface_structures`
   - terrain_adaptation: `beard_thin` or `none`
3. Add `data/thaumcraft/worldgen/structure_set/barrows.json` with spacing/separation approximating 1/100 chunks (for example spacing 32, separation 8) **or** keep the live `BarrowFeature` path.

Until those land, **keep** `BarrowFeature` as the live generator (`add_barrow.json` biome modifier). Do not enable both the feature and the structure set, or barrows will double-generate.

Suggested JSON tweak (data stream): `placed_feature/barrow.json` rarity is currently 150. 1.12 was 1/100. Change `chance` to `100` if the feature remains the live path.

## Magical Forest decoration feature

Register `MagicalForestDecorFeature` as `thaumcraft:magical_forest_decor` in `ModFeatures`.

Then add configured/placed feature JSON and a biome modifier for `thaumcraft:magical_forest` at `vegetal_decoration`. This restores 1.12 ambient grass, mossy cobble blobs, big mushrooms, and vishrooms beside wood.

## Existing JSON balance notes (data stream)

These are not Java bugs, but they change 1.12 rates:

- Greatwood placed feature rarity 25 matches 1.12 `nextInt(25)==7` only loosely; 1.12 also multiplied by biome greatwood chance. Consider a placement modifier or leave as-is.
- Silverwood rarity 80 matches 1.12 `nextInt(80)==3` similarly loosely; 1.12 also required greatwood-supporting or magical biomes.
- Barrow feature rarity 150 vs 1.12 1/100.
- Crystal clusters are six independent features; 1.12 rolled 8 attempts per chunk with biome-aspect bias. Current Java applies biome-aspect bias 1/3 of the time inside each typed feature.

## Config

`ModConfig` is still a placeholder. Worldgen Java now honors `generateTrees`, `generateCrystals`, and `generateStructures`. Please restore 1.12 world config fields: `generateMagicForest`, `biomeMagicalForestWeight`, `generateStructure`, ore toggles.

## Plants

Cinderpearl, shimmerleaf, and vishroom now have dedicated block classes with `mayPlaceOn`. Worldgen places them on 1.12 soils. Vishroom `canSurvive` still requires low light, so surface vishrooms in Magical Forest may pop unless the block stream relaxes that check.

## Side separation

Worldgen classes do not reference client packages.
