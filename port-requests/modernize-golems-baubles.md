# Modernize golems, seals, and baubles — shared requests

This stream modernized golem entities, AI, parts, seals, seal/logistics/golem-builder menus, and bauble item classes. Shared files were not edited. The core/integrator stream should apply the items below.

## Curios wiring (core stream)

Bauble item classes stay loadable without Curios. Curios behavior lives in `thaumcraft.common.items.baubles.BaubleCurios`, which references `ICurioItem` and must only be loaded when Curios is present.

1. In common setup, when `CuriosCompat.isCuriosLoaded()` is true, call `BaubleCurios.register()`.
2. Add Curios slot tags / curios data so these items can occupy:
   - `amulet_vis_found`, `amulet_vis_crafted` → `necklace`
   - `cloud_ring` → `ring`
   - `curiosity_band` → `head`
   - `charm_undying`, `verdant_charm`, `verdant_charm_life`, `verdant_charm_sustain`, `voidseer_charm` → `charm`
3. Treat `IBaubleItem` as a bauble in infusion enchant checks (`InfusionEnchantmentRecipe`).
4. Count Curios-worn `IWarpingGear` / `IVisDiscountGear` in warp and vis-discount paths (`WarpEvents`, casting). `CuriosCompat` already scans vis discount gear.

## Event hooks owned by shared player events

These item methods are ready; the event classes are shared and were not edited.

1. `LivingDeathEvent`: if the entity is a player, call `ItemCharmUndying.tryPreventDeath(player)` and cancel death when it returns true. Original restored health to 1, cleared effects, and applied Regeneration II + Absorption II.
2. `LivingHurtEvent` / fall damage: if `ItemCloudRing.isWearing(player)`, apply `ItemCloudRing.reduceFallDamage(amount)`. Original 1.12 Cloud Ring only reset fall distance on the double jump; keep that packet path (`PacketPlayerFlagToServer` flag 1) either way.
3. XP pickup: call `ItemCuriosityBand.handleXpPickup(player, orb)` and subtract the returned XP from the orb. Original converted half the orb and had a chance to grant observation or theory knowledge.
4. Optional Cloud Ring motion sync: the double jump currently runs on the client and sends the existing fall-distance flag. A dedicated motion packet would make the boost authoritative on the server.

## Research / scanning

`ItemCuriosityBand.isWearingBand` now checks Curios and inventory. Scanning or knowledge gain that should honor the band can use `isWearingBand` and `getResearchBonus()` (`1.25`). Original 1.12 curiosity behavior was the XP-orb conversion above, not a scan multiplier.

## Golem / seal leftovers for other owners

1. `GolemRenderer` / `GolemModel` still use a simplified model and do not read `redrawParts` or `GolemLegWheels` rotation. Renderer work belongs with client/assets if those streams own it.
2. Creative tab still only exposes the default golem placer stack. Adding part-specific placer stacks is registration work.
3. `brain_curious` remains the biothaumic mind item used by smart golem heads.
4. `TileGolemBuilder.cycle*` still walks every registered part, including unresearched ones, and `tryCraft` does not consume player components. That tile is crafting-owned.
5. `PacketLogisticsRequestToServer` still provisions to the targeted block/side when a position is present. Packet classes were not edited.
6. `GolemHelper.getSealEntity` still uses a separate unused map. `Task.canGolemPerformTask` now looks up `SealHandler` directly.

## Compile

`JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew compileJava --no-daemon` succeeded after this stream.
