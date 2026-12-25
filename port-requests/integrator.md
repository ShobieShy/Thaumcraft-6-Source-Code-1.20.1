# Integrator decisions

These notes record how conflicting or leftover stream requests were resolved on the combined `port/integration` result.

## Seal IDs

- Kept the registered item ID `thaumcraft:seal_provide`. Recipes, `ModItems`, models, and lang already use that ID.
- Updated golemancy research `SEALPROVIDE` so its recipe unlock points at `thaumcraft:seal_provide` instead of the unregistered `thaumcraft:seal_provider`.
- Left the leftover `seal_provider.json` item model in place. The live item model is `seal_provide.json`.

## Advanced seals

Registered `seal_empty_advanced`, `seal_fill_advanced`, and `seal_guard_advanced` as requested by both the golems and data streams. Seal keys match `SealHandler` (`thaumcraft:empty_advanced`, `thaumcraft:fill_advanced`, `thaumcraft:guard_advanced`). The four already-registered seals and these three advanced seals were added to the creative tab.

## Rare earth nugget

Registered `thaumcraft:nugget_rareearth` because `infusion/arcane_bore.json` consumes it and the `rare_earth.png` texture plus original aspect values exist. The item model points at `thaumcraft:item/rare_earth`.

## Declined or deferred

- Magical Forest overworld injection, Eerie generation, and the Outer Lands dimension need a biome source or dimension registration that this port does not have.
- Caster radial HUD is not present as a 1.20 class; porting `WandRenderingHandler` is new client work.
- Golem bell key 0 remains a no-op, matching the original 1.12 packet handler.
- `brain_curious` was not renamed to `brain_biothaumic`.
- Duplicate Java `getDrops` / `dropCustomDeathLoot` versus the new loot tables is left for the post-integration bugfix pass.
- Taint spawn placements were not registered: the current `checkSpawnRules` methods are not 1.20 `SpawnPlacements` predicates, and those mobs are summoned by taint.
- `ModConfig` spawn toggles remain a placeholder.
- Crucible `bottle_taint` NBT matching is a serializer change for later bugfixing.
