# Golems stream integrator requests

These shared-file changes are required to finish connecting golem and seal gameplay. The golems stream did not edit `init`, network registration, or `Thaumcraft.java`.

## Register missing advanced seal items

`SealEmptyAdvanced`, `SealFillAdvanced`, and `SealGuardAdvanced` are now registered in `SealHandler`. Recipes, models, and textures for these items already exist. `ModItems` still needs:

- `seal_empty_advanced` → `ItemSealPlacer.create("thaumcraft:empty_advanced")`
- `seal_fill_advanced` → `ItemSealPlacer.create("thaumcraft:fill_advanced")`
- `seal_guard_advanced` → `ItemSealPlacer.create("thaumcraft:guard_advanced")`

`ItemSealPlacer.getSealStack` already resolves seal items by registry ID (`thaumcraft:seal_<key>`), so drops will work once those items are registered.

## Creative tab

`ModCreativeTabs` currently lists seals through `seal_provide` only. Please also add:

- `SEAL_STOCK`
- `SEAL_USE`
- `SEAL_BREAKER_ADVANCED`
- `SEAL_PICKUP_ADVANCED`
- the three advanced seals above, after they are registered

## Research / item ID mismatch

Research still names `thaumcraft:seal_provider`. The registered item ID is `thaumcraft:seal_provide`. Lang files also use `item.thaumcraft.seal.provider` in some locales and `item.thaumcraft.seal.provide` is not consistently present. This is registration/research work, not a golem Java change.

## Brain item rename

Original golem heads used the biothaumic mind. This port currently registers that item as `brain_curious`. Golem part costs now use `ModItems.BRAIN_CURIOUS`. If the integrator later renames it to `brain_biothaumic`, update `GolemProperties.registerDefaultParts`.

## Seal chunk save

`SealHandler.markChunkAsDirty` now records dirty chunks on `AuraHandler.dirtyChunks`, matching 1.12. Chunk seal save/load already lives in `ChunkEvents`. If aura dirty-chunk handling later changes, keep seal persistence wired.

## Out of scope leftovers

These original golem pieces are still missing and were not rewritten in this pass:

- heads `SMART_ARMORED` and `SMART_SCOUT`
- arms `DARTS` and `GolemArmDart`
- `GolemLegLevitator` / `GolemLegWheels` part functions
- custom golem path processors from `java_old`
