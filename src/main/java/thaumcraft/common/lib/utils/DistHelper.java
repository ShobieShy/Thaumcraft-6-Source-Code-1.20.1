package thaumcraft.common.lib.utils;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Dedicated-server-safe bridge for client-only work.
 */
public final class DistHelper {

    private DistHelper() {
    }

    public static void runWhenClient(Runnable clientWork) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            clientWork.run();
        }
    }
}
