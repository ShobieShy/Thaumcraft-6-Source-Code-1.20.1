# Crafting and essentia modernization requests

These shared files are outside the crafting stream's edit scope.

## `Thaumcraft.java` client setup

1. **Essentia mirror renderer is not registered.** `MIRROR_ITEM` has a `MirrorRenderer`, but `MIRROR_ESSENTIA` does not. Register `MirrorRenderer` for `ModBlockEntities.MIRROR_ESSENTIA` as well, or add a dedicated essentia-mirror renderer.

2. **Stabilizer renderer is missing.** Original Thaumcraft rendered the stabilizer top from `TileStabilizer`. There is no 1.20 block-entity renderer registration for `ModBlockEntities.STABILIZER`.

## `ModBlocks.java`

1. **Smelter aux and vent still reuse `BlockSmelter`.** `SMELTER_AUX` and `SMELTER_VENT` should use dedicated block classes so they do not create furnace tiles or open the smelter menu. They should stay off the `SMELTER` block-entity type.

2. **Mirror block items are plain `BlockItem`s.** Original linking used `BlockMirrorItem.onItemUseFirst` and `placeBlockAt`. The crafting stream restored linking through `BlockMirror.use` and `setPlacedBy`, which works with the current plain block items. A dedicated `BlockMirrorItem` is optional if the integrator wants the original item-use path.

3. **Essentia mirror factory is still named `BlockMirror::createPlayer`.** The crafting stream kept that alias and added `createEssentia()`. Init can switch to `createEssentia()` when convenient.

## Data stream

`crucible/bottle_taint.json` still uses the 1.12 catalyst form `{ "item": "thaumcraft:phial_filled", "nbt": "{aspect:\"vitium\"}" }`. The crafting serializer now honors that NBT, including the current phial `Aspects` list. A later data pass can rewrite the catalyst as a Forge `forge:nbt` / `forge:partial_nbt` ingredient if desired.

## Particles / FX

Crucible boil/bubble, infusion source beams, tube venting, and pedestal instability shields still depend on the particle stream. Crafting tiles keep the original gameplay hooks and existing packets where those packets already exist.
