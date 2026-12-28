package thaumcraft.common.world.aura;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;

/**
 * Disabled duplicate of {@link AuraThread}.
 *
 * 1.12 simulated vis regen, vis equalization, flux spread, and rift triggers on
 * {@code AuraThread}. A second server-tick path would double those rates.
 * {@code ServerEvents} still starts {@link AuraThreadManager}; this subscriber stays
 * registered only so leftover references compile, and it never mutates aura.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class AuraScheduler {

    private AuraScheduler() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        // Intentionally empty. AuraThread is the only aura simulator.
    }
}
