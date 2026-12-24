package thaumcraft.common.items.casters;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.fx.PacketFXBlockBamf;
import thaumcraft.common.lib.network.fx.PacketFXFocusEffect;
import thaumcraft.common.lib.network.fx.PacketFXFocusPartImpact;
import thaumcraft.common.lib.network.fx.PacketFXZap;

/**
 * Server-side helpers that send already-registered focus FX packets.
 */
public final class FocusFx {

    private FocusFx() {
    }

    public static void impact(Level level, HitResult target, String key) {
        if (level == null || level.isClientSide || target == null) {
            return;
        }
        Vec3 loc = target.getLocation();
        impact(level, loc.x, loc.y, loc.z, key);
    }

    public static void impact(Level level, BlockPos pos, String key) {
        impact(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, key);
    }

    public static void impact(Level level, double x, double y, double z, String key) {
        if (level == null || level.isClientSide) {
            return;
        }
        PacketHandler.sendToNear(
                new PacketFXFocusPartImpact(x, y, z, new String[]{key}),
                point(level, x, y, z));
    }

    public static void bamf(Level level, double x, double y, double z, int color) {
        if (level == null || level.isClientSide) {
            return;
        }
        PacketHandler.sendToNear(
                new PacketFXBlockBamf(x, y, z, color, true, true, (Direction) null),
                point(level, x, y, z));
    }

    public static void zap(Level level, Vec3 start, Vec3 end, int color, float width) {
        if (level == null || level.isClientSide || start == null || end == null) {
            return;
        }
        PacketHandler.sendToNear(
                new PacketFXZap(start, end, color, width),
                point(level, start.x, start.y, start.z));
    }

    public static void trail(Level level, Vec3 source, Vec3 direction, String[] effects) {
        if (level == null || level.isClientSide || source == null || direction == null) {
            return;
        }
        PacketHandler.sendToNear(
                new PacketFXFocusEffect(
                        (float) source.x, (float) source.y, (float) source.z,
                        (float) direction.x / 2.0f, (float) direction.y / 2.0f, (float) direction.z / 2.0f,
                        effects),
                point(level, source.x, source.y, source.z));
    }

    private static PacketDistributor.TargetPoint point(Level level, double x, double y, double z) {
        return new PacketDistributor.TargetPoint(x, y, z, 64.0, level.dimension());
    }
}
