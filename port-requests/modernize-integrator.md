# Modernization integrator decisions

Combined branch starts from `cursor/port-integration-merge-ceab`. Stream PRs #16, #11, #12, #13, #14, and #15 were merged in that order. This file records the shared requests from the modernization streams and the earlier still-relevant request files.

## Applied

- Core dedicated-server load, Forge config registration, optional Curios/JEI/TerraBlender metadata, and entity-loot datagen filter from PR #16.
- Curios slot tags kept from both core and data. Head-slot conflict was item order only; both `goggles` and `curiosity_band` remain.
- `BaubleCurios.register()` is called from common setup when Curios is present, with goggles and focus pouch still ticking through `CuriosBaubles`.
- Charm of Undying death save, Cloud Ring fall reduction, and Curiosity Band XP conversion are hooked from `PlayerEvents`.
- Curios-worn warp gear is counted in `WarpEvents`. Infusion enchantment recipes treat `IBaubleItem` as a bauble.
- Particle types `generic`, `fire_mote`, `vis_sparkle`, `wisp`, `taint`, and `sparkle` are registered, with client providers and particle JSON.
- Essentia mirror and stabilizer block-entity renderers are registered.
- Smelter aux and vent now use dedicated block classes and stay off the smelter block-entity type.
- Taint seed, seed prime, taintacle, swarm, and giant taintacle spawn placements use the 1.20 predicates.
- Magical Forest and Outer Lands biome-source codecs, Outer Lands chunk generator, Outer Lands dimension JSON, and barrow structure-piece type are registered.
- Magical Forest generates in the overworld when TerraBlender is installed. Eerie is not injected.
- Magical Forest decor feature, configured/placed JSON, and biome modifier are registered.
- Barrow feature rarity is 100. `BarrowFeature` remains the live generator so barrows do not double-generate.
- `taint_log` is in the Thaumcraft and vanilla block log tags.
- Remaining world config fields load from Forge config: tree/crystal/structure toggles, Magical Forest weight, taint spread area/rate.
- Aura dirty chunks are marked unsaved. Chunk save merges into the existing `Thaumcraft` compound. Chunk watch sends `PacketAuraToClient`.
- Flux taint heals tainted champions.
- Common tiles, fluids, and the essentia FX packet no longer import client FX classes, so dedicated-server classloading stays valid.
- Cultist portal chunk load keeps the world stream's deterministic placement and the core stream's chunk-local height/difficulty lookups.
- Earlier integrator items already present on the base branch were kept: advanced seals, `seal_provide`, `nugget_rareearth`, restricted-tube registration, smelter variants, `ItemLabel`, biome aura setup, and arcane bore attributes.
- Infusion matrix lookup already includes infusion-enchantment recipes because those recipes inherit the infusion recipe type.
- Crucible `bottle_taint` NBT matching was restored by the crafting stream.
- Research JSON stays at `assets/thaumcraft/research/`.
- Magical Forest decoration writes stay inside the generating chunk.
- Block loot datagen skips blocks marked `noLootTable`, including flux goo.

## Declined

- Eerie overworld injection. 1.12 registered the biome and did not add it to `BiomeManager`.
- Enabling both `BarrowFeature` and a barrow structure set. That would double-generate barrows.
- Renaming `brain_curious` to `brain_biothaumic`.
- Golem bell key 0. The original 1.12 packet handler also ignored it.
- Overriding the vanilla overworld dimension JSON to wrap the biome source. That would fight other worldgen mods. TerraBlender is the optional pack path; `thaumcraft:magical_forest` remains registered for datapacks.
- Adding `taint_log` to item log tags. The block is registered without a block item.

## Deferred

- Duplicate Java `getDrops` / `dropCustomDeathLoot` versus loot tables. Crystal, crate/urn, banner, taint, and several mobs still drop in Java. Removing those overrides needs a loot-parity pass so crates/urns keep treasure generation.
- Amber ore 6.6% preserved-curiosity replacement. `thaumcraft:curiosity` still stores subtype in NBT.
- Champion client sync. Gameplay uses persistent data; client particles need a synced capability or attribute.
- Flux goo as a real Forge fluid, plus level-based goo models.
- Full Outer Lands maze rooms, loot, and bosses. The registered dimension is the labyrinth stand-in.
- Missing 1.12 Pech trade items: tin/silver/lead/quartz clusters and eldritch eye.
- Golem renderer part redraw, golem builder research/consumption, and part-specific creative stacks.
- Knowledge-gain HUD trackers.
- Causality collapser on-hit rift collapse. Rifts already collapse when a collapser is nearby.
- Focus cloud duration cap for large rift casts.
- Shader loaders remain unused.
- JEI infusion/crucible categories beyond the existing optional JEI dependency.
