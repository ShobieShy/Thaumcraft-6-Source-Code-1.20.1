# Modernize world taint / flux — integrator requests

Owned Java for taint blocks, flux goo, `TaintHelper`, and `EntityFallingTaint` was updated on `cursor/modernize-taint-fc50`. Shared registration, tags, and assets were left untouched.

## Flux goo fluid registration

1.12 registered `FluidFluxGoo` (`flux_goo`, viscosity 6000, density 8) and used `BlockFluidFinite`. This stream kept the registered block ID `thaumcraft:flux_goo` and implemented finite flow on the block (`level` 0–7). `getFluidState` currently returns empty because no 1.20 fluid is registered.

Please register a Forge fluid + fluid type for flux goo and point `BlockFluxGoo.getFluidState` at it if swimming, buckets, or fluidlogging should treat goo as a real fluid. Do not change the block ID.

## Flux goo blockstate / models

`assets/thaumcraft/blockstates/flux_goo.json` has a single variant and no `level` models. Gameplay uses the `level` property, but the block still renders as a full cube. Assets should add level-based models if goo height should match 1.12.

## Taint log tags

1.12 `BlockTaintLog.isWood` / `canSustainLeaves` made taint logs count as wood. Vanilla 1.20 leaf decay and log checks use `minecraft:logs`. `data/thaumcraft/tags/blocks/logs.json` currently lists only greatwood and silverwood.

Please add `thaumcraft:taint_log` to the Thaumcraft logs tag (and `minecraft:logs` if leaf decay should treat it as a log). Spread and falling-crust code already treat taint logs as wood in Java.

## Taint biome conversion

1.20 biomes are not freely mutable like 1.12 `chunk.setBiomeArray`. Block conversion is implemented. There is no taint biome in the 1.12 taint block sources; TC6 spread converted blocks, not biomes.

If tainted biomes should appear around seeds, the integrator needs a biome API (for example a datapack biome modifier or a chunk biome rewrite with client sync). This stream did not edit biome JSON.

## Fibre growth models

1.12 fibre used `growth1`–`growth4` actual-state properties. Current assets use `has_crystal` for the crystal model and loot table. Java keeps `has_crystal` so existing blockstates and loot stay valid. Extra growth models would need asset work.

## Config

`ModConfig.taintSpreadArea` and `taintSpreadRate` are still placeholder defaults (32 and 5). Spread reads those fields. Proper Forge config loading remains a shared task.
