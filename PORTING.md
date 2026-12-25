# Porting coordination

This branch, `port/integration`, is the shared starting point for finishing the Thaumcraft 6 port to Minecraft 1.20.1 Forge. It was created from `master` at `55975de`. Do not modify `master` from the porting streams. Do not merge `port/integration` into `master` until the owner asks.

## Workflow

Six streams work in parallel:

1. **data** — recipes, tags, loot, advancements, and other datapack files under `src/main/resources/data/`
2. **assets** — models, textures, blockstates, lang, and other files under `src/main/resources/assets/`
3. **crafting and essentia** — arcane workbench, crucible, infusion, thaumatorium, tubes, jars, and related crafting/essentia code
4. **research and casting** — research system, Thaumonomicon, caster, foci, and casting effects
5. **golems** — golem entity, seals, AI, golem builder, and related items
6. **world/taint/mobs** — worldgen, biomes, structures, taint, and mobs

Rules:

- Each stream edits only its own files.
- Shared files such as `src/main/java/thaumcraft/init/**`, network registration, and `src/main/java/thaumcraft/Thaumcraft.java` are changed only by an integrator, and only from written requests.
- Streams merge into `port/integration` one at a time.
- A stream merge only needs to compile (`./gradlew compileJava` with Java 17).
- Testing and bugfixing start only after all six streams are merged.
- This setup pass does not start the six streams.

## Community PRs reviewed for this starting point

Open PRs [#1](https://github.com/ShobieShy/Thaumcraft-6-Source-Code-1.20.1/pull/1) and [#2](https://github.com/ShobieShy/Thaumcraft-6-Source-Code-1.20.1/pull/2) from matahombres were reviewed against current `master`. PR #2 includes the commits from PR #1. Only texture and recipe fixes that still apply were brought in.

### Taken

- Seal recipes that still used `thaumcraft:blank_seal` plus NBT now target the dedicated seal items already registered on master (`seal_blank`, `seal_pickup`, `seal_stock`, `seal_use`, `seal_breaker_advanced`, `seal_pickup_advanced`, and the other dedicated seals).
- `seal_provider.json` now crafts `thaumcraft:seal_provide`, which is the ID registered on master. Research still names `thaumcraft:seal_provider`; that ID mismatch is left for a later integrator request.
- Legacy research mapping `thaumcraft:seal` now points at `thaumcraft:seal_blank`.
- Phial and label models now use the existing `phial`, `phial_overlay`, `label`, and `label_overlay` textures. Empty and filled remain separate registered items, so the PR model predicates were not copied.
- Thaumometer model now uses the existing OBJ scanner model and `scanner` / `scanscreen` textures.
- `seal_provide.json` now points at the existing `seals/seal_provider` texture. `blank_seal.json` now points at `seals/seal_blank`.
- Added missing `bucket_pure.png` and caster master models/textures from PR #2.
- `curiosity.json` now uses existing `curio_preserved.png`. `brain_curious.json` now uses existing `mind_biothaumic.png`.
- Renamed `recipes/crafting/phial.json` to `phial_empty.json`.
- Removed leftover 1.12 item blockstates for label, phial, and thaumometer.

### Skipped

- Re-registering `seal_stock`, `seal_use`, `seal_breaker_advanced`, and `seal_pickup_advanced`. Those four items are already registered in `ModItems.java` on master.
- Renaming `seal_provide` to `seal_provider`, removing `blank_seal`, and the matching creative-tab / `ItemSealPlacer` edits. Those are registration and golem Java changes, not texture/recipe JSON.
- Adding the four already-registered seals to `ItemSealPlacer.getSealStack`. That is golem Java work for the golems stream.
- `ItemPhial` translation-key changes. Lang files already have both key styles; this is not a texture or recipe fix.
- Splitting `curiosity` into six registered items, and renaming `brain_curious` to `brain_biothaumic`. Those need `ModItems` and other Java registration. Texture paths were fixed in place instead.
- PR #2 caster basic/advanced model rewrites. Master already has `entity/armor/caster_basic.png` and `caster_advanced.png`. The predicate rename needs client item-property registration and belongs with later casting work.
- `TEXTURETODO.md` edits from the PRs.

## Compile baseline

Recorded after this setup pass. Gameplay testing is out of scope until the six streams are merged.

- Command: `./gradlew compileJava --no-daemon`
- Java: OpenJDK 17.0.21 (`JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64`)
- Result: **BUILD SUCCESSFUL** in 4m 23s on the first run after this setup. A second run was also successful (`compileJava UP-TO-DATE`, exit 0).
- Notes: deprecation warnings only; no compile errors.
