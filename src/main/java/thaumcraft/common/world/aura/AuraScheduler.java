package thaumcraft.common.world.aura;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.Thaumcraft;

/**
 * Disabled duplicate of {@link AuraThread}.
 *
 * 1.12 simulated vis regen, vis equalization, flux spread, and rift triggers on
 * {@code AuraThread}. A second server-tick path would double those rates.
 * {@code ServerEvents} still starts {@link AuraThreadManager}; this subscriber stays
 * registered only so leftover references compile, and it never mutates aura.
 */
@Mod.EventBusSubscriber(modid = Thaumcraft.MODID)
public final class AuraScheduler {

    private AuraScheduler() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        // Intentionally empty. AuraThread is the only aura simulator.
    }
}
