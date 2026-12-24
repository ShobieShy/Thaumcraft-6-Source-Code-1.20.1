# Mobs stream integrator requests

Owned Java for champions, Pech trading, cultists, and taint spawn predicates is in this worktree. Shared registration and JSON were left for the integrator.

## Spawn placements (`ModSpawnPlacements`)

Register 1.20 `SpawnPlacements.SpawnPredicate` methods (do not change biome spawn JSON):

- `ModEntities.TAINT_SEED` → `EntityTaintSeed::checkTaintSeedSpawnRules` (`ON_GROUND`, `MOTION_BLOCKING_NO_LEAVES`)
- `ModEntities.TAINT_SEED_PRIME` → `EntityTaintSeedPrime::checkTaintSeedPrimeSpawnRules`
- `ModEntities.TAINTACLE` → `EntityTaintacle::checkTaintacleSpawnRules`
- `ModEntities.TAINT_SWARM` → `EntityTaintSwarm::checkTaintSwarmSpawnRules` (`NO_RESTRICTIONS`)
- `ModEntities.TAINTACLE_GIANT` → `EntityTaintacleGiant::checkTaintacleGiantSpawnRules` (always false; summoned)
- `ModEntities.THAUMIC_SLIME` is already registered with `EntityThaumicSlime::checkThaumicSlimeSpawnRules`

Existing Pech / Wisp / Fire Bat predicates already match the 1.20 `SpawnPlacements.SpawnPredicate` signature `(EntityType, ServerLevelAccessor, MobSpawnType, BlockPos, RandomSource)`.

## Champion capability / client sync

Champion type is stored in Forge persistent data (`TCChampionMod`) so gameplay works without registering `tc.mobmod`. Persistent data is not synced to clients, so champion particle FX and tainted render layers on vanilla mobs will not show until a synced capability or custom attribute is registered.

If a custom attribute is preferred for 1.12 parity:

- Register `tc.mobmod` (default -2) on living creatures
- Register `tc.mobmodtaint` (default 0)
- Point `EntityUtils.getChampionMod` / `setChampionMod` at that attribute

## Config (`ModConfig`)

1.12 world toggles are still missing from the placeholder config:

- `allowChampionMobs` (champion spawn currently assumes true)
- `allowSpawnPech`
- `allowSpawnWisp`
- `allowSpawnFireBat`
- `allowSpawnAngryZombie`

Champion spawn also used Outer Lands dimension id `-1` bonus; Outer Lands is not registered.

## Missing items / blocks used by 1.12 Pech trades and rituals

These 1.12 metadata items are not registered as separate 1.20 items. Pech tables currently skip or substitute:

- `cluster_tin`, `cluster_silver`, `cluster_lead`, `cluster_quartz` (quartz currently uses `minecraft:quartz`)
- `eldritch_eye` (forager table currently uses `mind`)
- Eldritch altar block (`thaumcraft:eldritch` metadata). Ritualist AI currently treats `eldritch_stone_tile`, `pedestal_eldritch`, and `eldritch_pillar` as altar stand-ins.

## Flux taint conversion

`PotionFluxTaint.applyEffectTick` still has a TODO for champion type 13. `EntityEvents` converts low-health flux-tainted mobs via `EntityUtils.makeTainted`. The potion itself should heal tainted champions instead of damaging them.

## JSON / lang

No biome JSON changes. Boss custom-name lang keys already exist (`entity.CultistLeader.name.custom`, `entity.EldritchWarden.name.custom`, `entity.EldritchGolem.name.custom`).
