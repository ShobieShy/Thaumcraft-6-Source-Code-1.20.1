package thaumcraft.common.items.baubles;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.client.fx.FXDispatcher;

/**
 * Client-only Cloud Ring helpers. Loaded only from {@code DistExecutor} so dedicated
 * servers never resolve Minecraft client classes.
 */
@OnlyIn(Dist.CLIENT)
public final class ItemCloudRingClient {

    private ItemCloudRingClient() {
    }

    /**
     * True when the local player is holding jump. {@code LivingEntity.jumping} is
     * protected, so the client keybind is the accessible input source.
     */
    public static boolean isJumpDown(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == player && minecraft.options.keyJump.isDown();
    }

    public static void playDoubleJumpEffects(Player player) {
        FXDispatcher.INSTANCE.drawBamf(player.getX(), player.getY() + 0.5, player.getZ(),
                1.0f, 1.0f, 1.0f, false, false, Direction.UP);
    }
}
