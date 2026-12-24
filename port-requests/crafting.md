# Crafting and essentia integrator requests

These shared registration files are outside the crafting stream's edit scope.

## `ModBlockEntities.java`

1. **Restricted tubes are registered twice.** `TUBE` currently lists both `TUBE_NORMAL` and `TUBE_RESTRICTED`, and `TUBE_RESTRICT` also lists `TUBE_RESTRICTED`. Remove `ModBlocks.TUBE_RESTRICTED` from the `TUBE` builder so restricted tubes use `TileTubeRestrict`.

2. **Smelter variants have no block-entity type.** `SMELTER` only lists `ModBlocks.SMELTER`. Add `SMELTER_THAUMIUM` and `SMELTER_VOID` to that same builder so those furnaces create and tick `TileSmelter`.

3. **Auxiliary smelter vents should not be furnaces.** `SMELTER_AUX` and `SMELTER_VENT` currently reuse `BlockSmelter`. They need their own block classes later; until then they still should not be added to the `SMELTER` block-entity type.

## `ModItems.java` / label item

`ItemLabel` does not implement `IEssentiaContainerItem`. Blank labels therefore cannot pick up an aspect from a filled jar or alembic through the item itself. Jar, alembic, and reservoir `applyLabel` currently read `ItemLabel.getAspect` and fall back to the container's stored aspect, which is enough for blank labels to filter a filled container. Filled-label NBT still works if the filled label stack has the `aspect` tag.

## Casting stream

Infusion activation is handled by `ItemCaster.useOn` looking for `IInteractWithCaster`. `BlockInfusionMatrix` and `TileInfusionMatrix` now implement that interface. No caster change is required unless the casting stream replaces that lookup.
