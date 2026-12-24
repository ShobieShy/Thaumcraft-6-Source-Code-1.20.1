# Data stream requests

These items sit outside the data stream's owned files. The data work on `cursor/data-loot-recipes-15bd` is otherwise complete.

## Integrator / init

Register these Thaumcraft 6 items. Recipes already reference them, and no registered substitute matches the original behavior:

- `thaumcraft:nugget_rareearth` — used by `infusion/arcane_bore.json`. Thaumcraft 6 used `nugget` meta 10 (`rareearth`). The texture `assets/thaumcraft/textures/item/rare_earth.png` is already present. The 1.12 morphic resonator recipe also used this nugget; the current recipe uses `thaumcraft:quicksilver` instead.
- `thaumcraft:seal_empty_advanced`
- `thaumcraft:seal_fill_advanced`
- `thaumcraft:seal_guard_advanced`

Those three advanced seals are recipe results, and `seal_provider.json` consumes `seal_empty_advanced`. They are not in `ModItems`.

## Crafting and essentia

- Infusion JSON on this branch now uses `central` and `components`, which is what `InfusionRecipeType.Serializer` currently reads. If the serializer later accepts `input` / `ingredients` / `center` as aliases, keep `central` / `components` working.
- `crucible/bottle_taint.json` still needs NBT matching on `thaumcraft:phial_filled` (`aspect: vitium`). Vanilla `Ingredient.fromJson` ignores that NBT, so any filled phial currently matches.
- Arcane recipes now use `crystals` instead of `aspects`, matching `ShapedArcaneRecipe` and `ShapelessArcaneRecipe`.

## World / taint / mobs

Several blocks still override `getDrops`, so the new loot tables are unused until those overrides are removed or delegated:

- `BlockCrystalTC`
- `BlockLoot` (crates and urns)
- `BlockBannerTC`
- `BlockTaint`

Entity loot tables now exist for mobs that should drop items. These classes still add the same drops in `dropCustomDeathLoot`, which will duplicate loot until the Java drops are removed:

- `EntityBrainyZombie`, `EntityFireBat`, `EntityEldritchCrab`, `EntityGiantBrainyZombie`
- `EntityCultistLeader`, `EntityCultistPortalGreater`, `EntityTaintacleGiant`
- taint crawler / swarm / seed / seed prime
- `EntityTaintacle` currently has a TODO and does not drop the flux crystal in Java; the loot table does.

Wisp aspect crystals and large thaumic slime flux crystals stay in entity code because they depend on entity state. Those loot tables are empty on purpose.

## Assets

`src/main/resources/assets/thaumcraft/loot_tables/cultist.json` and `pech.json` are leftover 1.12 tables. The 1.20 tables live under `data/thaumcraft/loot_tables/entities/`. The asset copies can be removed by the assets stream.
