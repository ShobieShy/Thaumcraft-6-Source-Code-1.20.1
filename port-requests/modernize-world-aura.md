# Aura / flux rift modernization requests

Owned work stayed in `thaumcraft/common/world/aura/**`, `thaumcraft/api/aura/**`, and `EntityFluxRift`. These items need shared or other-stream files.

## `ServerEvents` dirty-chunk save

`ServerEvents.onLevelTick` still walks `AuraHandler.dirtyChunks` every 20 ticks and only calls `level.getChunkSource().getChunk(pos.x, pos.z, false)`. That does not mark the chunk unsaved.

Aura mutation now calls `LevelChunk.setUnsaved(true)`, so persistence should work without this. The shared tick should still mark the chunk dirty when it consumes the dirty list, matching 1.12 `world.markChunkDirty`.

## `ChunkEvents` 1.12 aura keys

1.12 stored aura on `Thaumcraft/{base,vis,flux}`. Current `ChunkEvents.onChunkSave` writes a fresh `Thaumcraft` compound for seals and can replace that tag. Aura now saves to `thaumcraft/aura/{base,vis,flux}` and still loads the 1.12 keys if they survive. `ChunkEvents` should merge into the existing `Thaumcraft` tag instead of replacing it, and should not drop unknown keys.

## Causality collapser projectile

`EntityCausalityCollapser.onHit` still has the rift collapse commented out. The projectile belongs to casting. `EntityFluxRift` now collapses itself when a causality collapser is within 3 blocks, so rifts can still close. Restoring the 1.12 on-hit search (`EntityFluxRift.setCollapse(true)` within 3 blocks) would match the original impact timing.

## Client aura sync

`PacketAuraToClient` is registered, but nothing sends it. `ItemThaumometer` still has the send commented out. Client `AuraHelper.getVis` / `getFlux` therefore read an empty cache. Thaumometer and other client displays need a server send on chunk watch or item use.

## Flux cloud duration cap

Rift event 3 is restored through `FocusEngine.castFocusPackage`. 1.12 set cloud duration up to `min(riftSize, 120)`. Current `FocusMediumCloud` duration setting is 5–30, so the rift now clamps to that range. Large rifts will cast shorter clouds until casting raises the cap.

## `AuraScheduler`

The duplicate tick path is now a documented no-op. Do not re-enable it while `AuraThread` is running.
