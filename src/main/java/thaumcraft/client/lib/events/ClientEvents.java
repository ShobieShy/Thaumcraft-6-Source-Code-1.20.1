package thaumcraft.client.lib.events;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.FXDispatcher;

/**
 * Client-side event handlers for Thaumcraft.
 * Registered on the FORGE event bus.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = Thaumcraft.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        KeyHandler.onClientTick(event);

        if (event.phase == TickEvent.Phase.END) {
            FocusRadialHud.tick();
            FXDispatcher.INSTANCE.tick();
        }
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        // Radial HUD animation is driven from the overlay using wall-clock time,
        // matching the original WandRenderingHandler timing.
    }
}
