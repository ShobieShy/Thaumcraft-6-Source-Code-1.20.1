package thaumcraft.common.world.aura;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 1.12 aura timer for one dimension.
 *
 * The background thread only wakes about once per second. World queries and vis/flux
 * mutations are submitted to the server thread through {@link MinecraftServer#execute}.
 * {@link AuraScheduler} is a no-op so this remains the only simulator.
 */
public class AuraThread implements Runnable {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuraThread.class);

    private static final long INTERVAL = 1000L;

    private final ResourceKey<Level> dimension;
    private final Random rand;
    private final AuraSimulator.PhaseState phase = new AuraSimulator.PhaseState();
    private final AtomicBoolean cycleQueued = new AtomicBoolean(false);

    private volatile boolean stop = false;

    public AuraThread(ResourceKey<Level> dimension) {
        this.dimension = dimension;
        this.rand = new Random(System.currentTimeMillis());
    }

    @Override
    public void run() {
        LOGGER.info("Starting aura thread for dimension {}", dimension.location());

        while (!stop) {
            if (AuraHandler.getAuraWorld(dimension) == null) {
                LOGGER.warn("No aura world found for dimension {}!", dimension.location());
                break;
            }

            long startTime = System.currentTimeMillis();

            try {
                queueServerCycle();
            } catch (Exception e) {
                LOGGER.error("Error queueing aura cycle in dimension {}", dimension.location(), e);
            }

            long executionTime = System.currentTimeMillis() - startTime;
            if (executionTime > INTERVAL) {
                LOGGER.warn("Aura scheduling took {}ms longer than normal in dimension {}",
                        executionTime - INTERVAL, dimension.location());
            }

            try {
                Thread.sleep(Math.max(1L, INTERVAL - executionTime));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        LOGGER.info("Stopping aura thread for dimension {}", dimension.location());

        try {
            AuraThreadManager.removeThread(dimension);
        } catch (Exception e) {
            LOGGER.error("Error removing aura thread for dimension {}", dimension.location(), e);
        }
    }

    private void queueServerCycle() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }

        if (!cycleQueued.compareAndSet(false, true)) {
            return;
        }

        server.execute(() -> {
            try {
                if (stop) {
                    return;
                }
                ServerLevel level = server.getLevel(dimension);
                if (level == null) {
                    return;
                }
                AuraSimulator.processWorld(level, rand, phase.lastWorldTime, phase);
            } catch (Exception e) {
                LOGGER.error("Error processing auras in dimension {}", dimension.location(), e);
            } finally {
                cycleQueued.set(false);
            }
        });
    }

    public void stop() {
        stop = true;
    }

    public boolean isStopped() {
        return stop;
    }

    public ResourceKey<Level> getDimension() {
        return dimension;
    }
}
