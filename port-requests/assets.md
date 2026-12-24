# Assets stream integrator requests

These items sit outside the assets ownership paths (`blockstates`, `models`, `textures`, `lang`). The assets stream did not edit Java or other streams' files.

## Java texture paths still using 1.12 folders

Current Java still loads several textures from 1.12 folder names. The assets stream added compatibility copies at those old paths so the current Java references resolve. Please update the Java callers to the 1.20 paths below, after which the compatibility copies can be removed.

| Current Java path | 1.20 path that already exists |
|---|---|
| `textures/items/seals/seal_blank.png` | `textures/item/seals/seal_blank.png` |
| `textures/items/thaumonomicon_cheat.png` | `textures/item/thaumonomicon_cheat.png` |
| `textures/blocks/golembuilder.png` | `textures/block/golembuilder.png` |
| `textures/blocks/mirrorpane.png` | `textures/block/mirrorpane.png` |
| `textures/blocks/mirrorpanetrans.png` | `textures/block/mirrorpanetrans.png` |
| `textures/blocks/bellows.png` | `textures/block/bellows.png` |
| `textures/blocks/infuser_normal.png` | `textures/block/infuser_normal.png` |
| `textures/blocks/infuser_ancient.png` | `textures/block/infuser_ancient.png` |
| `textures/blocks/infuser_eldritch.png` | `textures/block/infuser_eldritch.png` |
| `textures/blocks/animatedglow.png` | `textures/block/animatedglow.png` |
| `textures/blocks/pattern_crafter_modes.png` | `textures/block/pattern_crafter_modes.png` |
| `textures/blocks/base_metal.png` | `textures/block/base_metal.png` |

Call sites include `SealRenderer`, `ConfigResearch`, `GolemBuilderRenderer`, `MirrorRenderer`, `BellowsRenderer`, `InfusionMatrixRenderer`, `JarRenderer`, `PatternCrafterRenderer`, and `GolemProperties`.

## Java texture names that did not match files on disk

These Java references pointed at files that were missing even after the 1.13 folder rename. The assets stream added stand-in files at the paths Java currently requests. Please point Java at the real existing textures where a better match already exists:

| Java currently loads | Existing file that should be used |
|---|---|
| `textures/entity/armor/cultist_boots.png` | `textures/entity/armor/cultistboots.png` |
| `textures/entity/taint_seed.png` | `textures/entity/taintseed.png` |
| `textures/gui/gui_potionsprayer.png` | `textures/gui/gui_potion_sprayer.png` |
| `textures/gui/gui_turret.png` | `textures/gui/gui_turret_basic.png` or `gui_turret_advanced.png` |
| `textures/gui/gui_voidsiphon.png` | `textures/gui/gui_void_siphon.png` |
| `textures/misc/wisp.png` | `textures/misc/wispy.png` |
| `textures/misc/beam.png` | `textures/misc/beaml.png` |
| `textures/misc/beam2.png` | `textures/misc/beam1.png` |
| `textures/misc/beam3.png` | `textures/misc/beamh.png` |
| `textures/models/brain.png` | `textures/models/brain2.png` |
| `textures/foci/unknown.png` | `textures/aspects/_unknown.png` |
| `textures/blocks/blank.png` | `textures/placeholder.png` |

`ResearchTableRenderer` still loads `textures/models/scroll.png` and `textures/models/inkwell.png`. Those original files are not in the repo. Stand-in copies were added from `misc/script.png` and `item/scribing_tools.png`.

## Uppercase texture renames

Renamed:

- `textures/misc/particleMote.png` → `textures/misc/particlemote.png`
- `textures/models/Thaumaturge_eyes.png` → `textures/models/thaumaturge_eyes.png`

No current `src/main/java` reference to the old uppercase names was found. If a later stream restores particle or robe-eye rendering, use the lowercase paths.

## Lang keys Java still requests

The assets stream added the 1.20 default `block.thaumcraft.*` / `item.thaumcraft.*` keys and aliases for several keys Java already requests, including `item.thaumcraft.thaumonomicon`, `item.thaumcraft.phial_filled`, and `item.thaumcraft.vis_crystal`.

These Java translation keys still do not match the original Thaumcraft lang keys. Aliases were added where a source string existed. If a stream rewrites the Java, prefer the original keys already present in lang:

- `ItemCelestialNotes` uses `item.thaumcraft.celestial_notes.<id>.text`; original lang used `item.celestial_notes.<id>.text`
- `ItemAmuletVis` uses `item.thaumcraft.amulet_vis.text`; original lang used `item.amulet_vis.text`
- `ItemVerdantCharm` / `ItemVoidseerCharm` tooltip keys similarly dropped the `thaumcraft` infix in the original files
- `ItemPhial` empty name uses the default id `item.thaumcraft.phial_empty`; filled name uses `item.thaumcraft.phial_filled`
- `ItemThaumonomicon.getName()` uses `item.thaumcraft.thaumonomicon`

PORTING.md already left these registration / translation mismatches for later integrator work: `seal_provide` vs `seal_provider`, `blank_seal` vs `seal_blank`, `curiosity` / `brain_curious`, and `ItemPhial` translation keys.

## Shaders left in place

`src/main/resources/assets/minecraft/shaders` is outside assets-stream ownership. Current `src/main/java` does not load `shaders/post/blurtc.json`, `desaturatetc.json`, `hunger.json`, or `sunscorned.json`. The old loader is only in `src/main/java_old/client/lib/events/ShaderHandler.java`. The files were left untouched.

`src/main/resources/assets/thaumcraft/shader` is also unused by current Java. The old loader is `src/main/java_old/client/lib/ender/ShaderHelper.java`. Those files were left untouched.
