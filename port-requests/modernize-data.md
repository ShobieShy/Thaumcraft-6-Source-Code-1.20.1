# Data / assets modernization requests

These items sit outside the resource-only ownership of this stream (`src/main/resources/data`, `src/main/resources/assets`, loot, recipes, tags, advancements, worldgen, models, lang, sounds). Java, Gradle, and `mods.toml` were not edited.

## Data generation: `Missing loottable 'minecraft:entities/allay'`

This is a generator issue, not checked-in data. There is no `minecraft:entities/allay` loot table in `src/main/resources`.

`thaumcraft.datagen.ModEntityLoot.canHaveLootTable` returns `true` for every entity type. Vanilla `EntityLootSubProvider` then requires a table for all entities, including `minecraft:allay`. Restrict `canHaveLootTable` to Thaumcraft entities (`entityType.getDefaultLootTable().getNamespace().equals("thaumcraft")` or an explicit `ModEntities` set).

`DataGenerators.gatherData` currently registers only the loot provider. Tag, recipe, blockstate, and sound providers remain commented out.

## Duplicate drops: Java still overrides loot tables

Block loot tables exist for every registered block, and entity loot tables exist for every Thaumcraft mob/construct that should drop items. These Java overrides still supply the live drops, so the matching loot tables are unused until the overrides are removed or delegated to `super.getDrops` / vanilla death loot:

- `BlockCrystalTC.getDrops` — silk touch, size-based vis crystals, and fortune. Original 1.12 dropped `size + 1` crystals and could not be silk harvested. Loot tables now match that original size-based drop.
- `BlockLoot.getDrops` — crates and urns generate treasure through `Utils.generateLoot` and do not drop the container. The checked-in loot tables currently drop the crate/urn item itself. After the Java override is removed, those tables need a treasure implementation (or the Java drop path should stay).
- `BlockBannerTC.getDrops` — copies banner aspect NBT onto the dropped item. Loot tables already use `minecraft:copy_nbt` for `aspect`.
- `BlockTaint.getDrops` — taint rock has a 2/15 chance of a flux crystal. The loot table uses `random_chance` 0.0667.

Entity classes that still add the same items in `dropCustomDeathLoot` (these will duplicate once both paths run):

- `EntityBrainyZombie` (zombie brain)
- `EntityFireBat` (gunpowder)
- `EntityEldritchCrab` (ender pearl)
- `EntityGiantBrainyZombie` (rotten flesh)
- `EntityCultistLeader` (uncommon loot bag)
- `EntityCultistPortalGreater`, `EntityTaintacleGiant` (primordial pearl)
- `EntityTaintCrawler`, `EntityTaintSwarm`, `EntityTaintSeed`, `EntityTaintSeedPrime`
- `EntityTaintacle` (flux crystal; this class now drops it in Java as well as in the loot table)
- `EntityTurretCrossbow`, `EntityTurretCrossbowAdvanced`, `EntityArcaneBore`

Wisp aspect crystals and large thaumic slime flux crystals stay in entity code because they depend on entity state. Those loot tables are empty on purpose.

## Crystal and ore drop parity after Java is switched to loot tables

- Crystal loot tables now drop 1–4 vis/flux crystals from the `size` property, matching 1.12. Current `BlockCrystalTC.getDrops` still adds silk touch and fortune.
- Cinnabar ore loot tables now drop the ore block, matching 1.12. Smelting/blasting `cinnabar_ore` / `deepslate_cinnabar_ore` into quicksilver is the original processing path.
- Quartz ore loot tables now drop 1 quartz, matching 1.12 `quantityDropped`.
- Amber ore still drops 1–2 amber. Original 1.12 also had a 6.6% chance to replace an amber drop with a preserved curiosity (`curio` meta 1). `thaumcraft:curiosity` is a single item whose subtype lives in NBT, so that replacement was not encoded in the loot table.

## Harvest level tags

`minecraft:needs_stone_tool` and `minecraft:needs_iron_tool` now list amber and cinnabar ores, matching 1.12 harvest levels 1 and 2. The ore blocks already call `requiresCorrectToolForDrops()`. Tool tier checks in 1.20.1 also need the blocks to stay in `minecraft:mineable/pickaxe` (already true).

## Infusion enchantment recipes

JSON recipes were added under `data/thaumcraft/recipes/infusion_enchantment/` for the eight 1.12 infusion enchantments. `InfusionEnchantmentRecipeSerializer` reads `enchantment`, `components`, and `aspects`. Confirm the infusion matrix recipe lookup includes `thaumcraft:infusion_enchantment` as well as `thaumcraft:infusion`. Fake JEI display recipes from 1.12 (`IEBURROWINGFAKE` and similar) were not added.

## Curios tags

Bauble items are listed in `data/curios/tags/items/{ring,necklace,charm,head,belt}.json` using the original Baubles slots. Curios will only use those tags after the bauble item classes implement Curios equipment. That Java work is still TODO on `ItemAmuletVis`, `ItemCloudRing`, `ItemCuriosityBand`, `ItemCharmUndying`, `ItemVerdantCharm`, `ItemVoidseerCharm`, goggles, and the focus pouch.

## Other Java leftovers already recorded

Keep the existing notes in `port-requests/data.md`, `port-requests/assets.md`, `port-requests/crafting.md`, and `port-requests/world.md`:

- Crucible `bottle_taint` still cannot match phial NBT through vanilla `Ingredient`.
- Magical Forest / Eerie / Outer Lands still need biome injection or dimension registration.
- Research JSON remains at `assets/thaumcraft/research/` because `ConfigResearch` loads `thaumcraft:research/<category>` from the classpath.
- `seal_provide` remains the registered provider seal id.

## Amber curiosity drop NBT

If the 6.6% amber-ore curiosity drop is restored later, `ItemCuriosity` (or equivalent) needs a loot function or Java drop that sets the preserved-curiosity subtype. A plain `thaumcraft:curiosity` stack is not the 1.12 meta-1 item.
