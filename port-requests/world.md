# World / taint / mobs integrator requests

These changes belong in shared files (`init/**`, network registration, `Thaumcraft.java`) and were left for the integrator.

## `Thaumcraft.commonSetup`

- Call `thaumcraft.common.world.biomes.BiomeHandler.registerBiomeInfo()`. The world stream added lazy registration on aura/aspect queries so chunk aura generation works without this, but an explicit setup call is still the intended hook.

## `Thaumcraft.ModEvents.registerEntityAttributes`

- Register attributes for `ModEntities.ARCANE_BORE` using `EntityArcaneBore.createAttributes()`. The entity and renderer exist; spawning it without attributes will fail.

## Biome injection

- `thaumcraft:magical_forest` has biome JSON, tags, spawners, and feature modifiers, but nothing places it in the overworld. 1.12 added Magical Forest through `BiomeManager`. 1.20.1 needs Terrablender, a custom biome source, or another overworld injection path.
- `thaumcraft:eerie` was registered in 1.12 but not added to `BiomeManager`. Decide whether it should generate.
- `thaumcraft:eldritch` is Outer Lands biome data. Neither tree registers the Outer Lands dimension.

## Spawn placements (`ModSpawnPlacements`)

- Optional: register spawn placements for taintacles, taint seeds, and taint swarms if spawn eggs or natural spawn checks should use the new entity `checkSpawnRules` methods. These mobs are normally summoned by taint, not biome spawn lists.

## Cultist portal structure comment

- `ModStructures` still lists a cultist portal structure. In Thaumcraft 6 the crimson portals are entities (`cultist_portal_lesser` / `cultist_portal_greater`). The world stream restored lesser-portal overworld spawning as an entity on new chunks.

## Casting leftover on flux rifts

- 1.12 flux rift event 3 cast a flux cloud through the caster focus engine. That belongs to the research/casting stream; the rift currently skips that event.

## Config

- `ModConfig` is still a placeholder. World spawn toggles from 1.12 (`allowSpawnAngryZombie`, `allowSpawnPech`, `allowSpawnFireBat`, `allowSpawnWisp`) are not loaded.
