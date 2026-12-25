# Modernize world / aura / taint / mobs — integrator requests

Owned Java for worldgen, biomes, aura, taint/flux, flux rifts, mobs, champions, Pech trading, and cultists was updated on `cursor/modernize-world-aura-mobs-fc50`. Shared registration, config, network, and JSON were left for the integrator and data/assets streams.

Per-stream notes remain in `port-requests/modernize-world-worldgen.md`, `modernize-world-aura.md`, `modernize-world-taint.md`, and `modernize-world-mobs.md`. This file is the combined request list.

## Biome source / chunk generator registration

Register these codecs during mod setup:

| Registry | ID | Codec |
|---|---|---|
| `Registries.BIOME_SOURCE` | `thaumcraft:magical_forest` | `MagicalForestBiomeSource.CODEC` |
| `Registries.BIOME_SOURCE` | `thaumcraft:outer_lands` | `OuterLandsBiomeSource.CODEC` |
| `Registries.CHUNK_GENERATOR` | `thaumcraft:outer_lands` | `OuterLandsChunkGenerator.CODEC` |

Magical Forest overworld injection, no extra dependency:

- Wrap the overworld biome source with `thaumcraft:magical_forest`.
- `delegate`: existing overworld `minecraft:multi_noise` source.
- `magical_forest`: `thaumcraft:magical_forest`.
- `weight`: 1.12 default `5` (`biomeMagicalForestWeight`).
- `seed`: world seed if available.

Eerie policy (`EerieGeneration`): 1.12 registered `thaumcraft:eerie` but never added it to `BiomeManager`. Do not inject Eerie into overworld generation. Keep the biome JSON for datapacks and later taint/conversion work.

## Outer Lands dimension JSON

Data stream / integrator:

- `data/thaumcraft/dimension_type/outer_lands.json` — no skylight, no ceiling, beds false, respawn anchors false, min Y 0, height 128.
- `data/thaumcraft/dimension/outer_lands.json` — generator `thaumcraft:outer_lands`, biome source `thaumcraft:outer_lands`, biome `thaumcraft:eldritch`.

The generator builds a deterministic eldritch-tile labyrinth. Full 1.12 maze rooms, loot, and bosses are still a later content pass.

## Terrablender (optional)

Terrablender is the usual 1.20.1 pack path for adding Magical Forest. Do not require it for the current compile. If it is added later:

1. Add Terrablender to `build.gradle`.
2. Register a region that places `thaumcraft:magical_forest` in warm/cool overworld climates at weight 5.
3. Keep `MagicalForestBiomeSource` as the no-dependency fallback.

## Structure piece + barrow JSON

`BarrowStructure` is a coded structure with `BarrowPiece` and no template pools. Before it can generate:

1. Register structure piece type `thaumcraft:barrow` as `BarrowPiece.TYPE` in `Registries.STRUCTURE_PIECE`.
2. Add `data/thaumcraft/worldgen/structure/barrow.json`.
3. Add a structure set, or keep the live `BarrowFeature` path.

Until those land, keep `BarrowFeature` as the live generator (`add_barrow.json`). Do not enable both, or barrows will double-generate.

Data stream: `placed_feature/barrow.json` rarity is currently 150. 1.12 was 1/100. Change `chance` to `100` if the feature remains the live path.

## Magical Forest decoration feature

Register `MagicalForestDecorFeature` as `thaumcraft:magical_forest_decor` in `ModFeatures`, then add configured/placed feature JSON and a biome modifier for `thaumcraft:magical_forest`.

## Spawn placements (`ModSpawnPlacements`)

Register 1.20 predicates (do not change biome spawn JSON):

- `ModEntities.TAINT_SEED` → `EntityTaintSeed::checkTaintSeedSpawnRules`
- `ModEntities.TAINT_SEED_PRIME` → `EntityTaintSeedPrime::checkTaintSeedPrimeSpawnRules`
- `ModEntities.TAINTACLE` → `EntityTaintacle::checkTaintacleSpawnRules`
- `ModEntities.TAINT_SWARM` → `EntityTaintSwarm::checkTaintSwarmSpawnRules` (`NO_RESTRICTIONS`)
- `ModEntities.TAINTACLE_GIANT` → `EntityTaintacleGiant::checkTaintacleGiantSpawnRules`

Pech / Wisp / Fire Bat predicates already match the 1.20 signature.

## Champion sync

Champion type is stored in Forge persistent data (`TCChampionMod`) so gameplay works without registering `tc.mobmod`. Persistent data is not synced, so client champion particles and tainted render layers on vanilla mobs need a synced capability or custom attribute.

If 1.12 attribute parity is preferred:

- Register `tc.mobmod` (default -2)
- Register `tc.mobmodtaint` (default 0)
- Point `EntityUtils.getChampionMod` / `setChampionMod` at those attributes

## Aura shared files

- `ServerEvents` dirty-chunk tick should mark chunks unsaved when it consumes `AuraHandler.dirtyChunks`.
- `ChunkEvents` should merge into the existing `Thaumcraft` compound instead of replacing it.
- `PacketAuraToClient` is registered but never sent. Thaumometer client vis/flux reads an empty cache until a server send is added.
- Do not re-enable `AuraScheduler` while `AuraThread` is running.

## Causality collapser

`EntityCausalityCollapser.onHit` still has rift collapse commented out (casting stream). `EntityFluxRift` now collapses itself when a collapser is within 3 blocks.

## Flux goo

1.12 used a finite fluid. This stream kept block ID `thaumcraft:flux_goo` and implemented `level` 0–7 flow. Register a Forge fluid/fluid type if swimming or buckets should treat goo as a real fluid. Assets should add level models; the current blockstate is a full cube.

## Tags / missing items

- Add `thaumcraft:taint_log` to Thaumcraft/vanilla logs tags.
- Pech trades skip unregistered 1.12 items: tin/silver/lead clusters, eldritch eye.
- Ritualist altar AI currently treats eldritch stone tile, eldritch pedestal, and eldritch pillar as altar stand-ins.

## Config (`ModConfig`)

Placeholder config still needs 1.12 fields:

- `allowChampionMobs`
- `allowSpawnPech`, `allowSpawnWisp`, `allowSpawnFireBat`, `allowSpawnAngryZombie`
- `generateMagicForest`, `biomeMagicalForestWeight`
- real loading for `taintSpreadArea`, `taintSpreadRate`, `generateTrees`, `generateCrystals`, `generateStructures`

## Flux taint potion

`PotionFluxTaint.applyEffectTick` still has a TODO for champion type 13. `EntityEvents` converts low-health flux-tainted mobs via `EntityUtils.makeTainted`. The potion should heal tainted champions instead of damaging them.

## Common setup

`Thaumcraft.commonSetup` already calls `BiomeHandler.registerBiomeInfo()`. Keep that call.
