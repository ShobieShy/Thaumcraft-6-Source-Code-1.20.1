package thaumcraft.common.lib.utils;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Dedicated-server-safe bridge for client-only work.
 * Common classes must not import Minecraft, screens, HUD, or FX types.
 * Pass a method reference to a client class so the client class loads only on Dist.CLIENT.
 */
public final class DistHelper {

    private DistHelper() {
    }

    public static void runWhenClient(DistExecutor.SafeRunnable clientWork) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> clientWork);
    }
}
