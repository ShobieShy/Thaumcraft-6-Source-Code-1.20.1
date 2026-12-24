# Research and casting integrator requests

Stream: research and casting
Branch: `cursor/research-casting-port-f2a2`
Base: `port/integration`

No shared registration changes are required for this stream. Packet classes `PacketFocusChangeToServer` and `PacketItemKeyToServer` were already registered; their handlers now call `CasterManager`. `ConfigResearch.init()` now calls the existing `TheoryRegistry.init()`, so `Thaumcraft.java` does not need to call `TheoryRegistry` itself.

## Requests for other streams / integrator

1. **Mobs stream — Pech mage casting**
   - File: `src/main/java/thaumcraft/common/entities/monster/EntityPech.java`
   - Current mage attack is a placeholder direct-damage hit with a TODO for `FocusEngine.castFocusPackage`.
   - After this stream, `FocusEngine.castFocusPackage` is the live casting path. The mobs stream should restore the original Pech focus cast instead of the placeholder damage.

2. **Client / integrator — caster focus radial HUD**
   - `KeyHandler` already sets `radialActive` while F is held, and Shift+F sends `PacketFocusChangeToServer("REMOVE")`.
   - There is no ported radial HUD. Original selection lived in `src/main/java_old/client/lib/events/WandRenderingHandler.java` and sent `PacketFocusChangeToServer` with the chosen focus sorting key.
   - Textures `assets/thaumcraft/textures/misc/radial.png` and `radial2.png` are already present.
   - Please port that HUD (or register an equivalent client overlay) so players can swap foci, not only remove them. This stream did not add a new client renderer.

3. **Golems stream — golem bell key 0**
   - `PacketItemKeyToServer` still leaves key 0 (golem bell) as a TODO.
   - Original 1.12 `PacketItemKeyToServer` did not handle the golem bell; `KeyHandler` currently sends key 0 while holding `ItemGolemBell`.
   - If the golems stream wants that keybind, it should implement the bell action in the packet handler. This stream only wired the caster (`CasterManager.toggleMisc`) and elemental shovel orientation paths.

## Shared files touched by this stream

None of `src/main/java/thaumcraft/init/**`, `PacketHandler` registration, or `Thaumcraft.java` were edited.
