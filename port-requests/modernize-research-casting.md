# Modernize research, scanning, and casting — integrator requests

Stream: research and casting modernization
Branch: `cursor/modernize-research-casting-dc03`
Base: `cursor/port-integration-merge-ceab`

This stream does not edit shared files. The items below need integrator or other-stream work.

## Shared / integrator

1. **Particle type registration**
   - Custom Thaumcraft particles currently spawn through `Minecraft.getInstance().particleEngine.add(...)`.
   - Provider classes live in `thaumcraft.client.fx.particles.ThaumcraftParticleProviders`.
   - Please add a `ModParticles` DeferredRegister on `ForgeRegistries.PARTICLE_TYPES`, register it from `Thaumcraft.java`, and call `ThaumcraftParticleProviders.register(event)` from `RegisterParticleProvidersEvent` on the client mod bus.
   - Particle JSON under `assets/thaumcraft/particles/` belongs to the assets stream once type IDs exist.
   - Until registration lands, FXDispatcher keeps the direct particle-engine path so effects still appear.

2. **Dedicated-server client class loads outside this stream**
   - Several non-owned classes still import `thaumcraft.client.fx.FXDispatcher` or screens (`TileLevitator`, `TilePotionSprayer`, `TileRechargePedestal`, `TileVoidSiphon`, seal classes, fluid/plant blocks). Those loads can fail on a dedicated server even after this stream's owned classes are cleaned up.
   - Core stream owns `Thaumcraft.java` importing `Minecraft`.

3. **No new third-party dependency is required**
   - Curios remains optional through existing `CuriosCompat`.
   - JEI is already a compile/runtime dependency and is not changed here.

## Other streams

- Assets: particle definition JSON after `ModParticles` IDs exist; keep `textures/misc/radial.png` and `radial2.png`.
- Crafting/essentia: infusion and essentia FX packets were left for that stream except where this stream modernized shared FXDispatcher methods they already call.
