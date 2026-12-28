package thaumcraft.client.lib.events;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.FXDispatcher;

/**
 * Client-side event handlers for Thaumcraft.
 * Registered on the FORGE event bus.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        KeyHandler.onClientTick(event);

        if (true) {
            FocusRadialHud.tick();
            FXDispatcher.INSTANCE.tick();
        }
    }

    @SubscribeEvent
    public static void onRenderTick(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) {
        // Radial HUD animation is driven from the overlay using wall-clock time,
        // matching the original WandRenderingHandler timing.
    }
}
