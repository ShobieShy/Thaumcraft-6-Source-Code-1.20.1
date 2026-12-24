package thaumcraft.common.items.baubles;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.DistExecutor;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.playerdata.PacketPlayerFlagToServer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Cloudstepper Ring. While worn, pressing jump in mid-air grants a second jump.
 * Fall damage reduction is applied from the hurt event (see shared request).
 */
public class ItemCloudRing extends Item implements IBaubleItem {

    /**
     * Per-player double-jump latch. {@code true} means the jump key has been
     * pressed since landing and the extra jump is still available.
     */
    private static final Map<UUID, Boolean> JUMP_READY = new HashMap<>();

    public ItemCloudRing() {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE));
    }

    @Override
    public String getBaubleSlot() {
        return "ring";
    }

    public static boolean isWearing(Player player) {
        return BaubleHelper.isEquippedOrCarried(player, ItemCloudRing.class);
    }

    /**
     * Original 1.12 fall-damage curve for the Cloud Ring.
     *
     * @return reduced damage, or {@code 0} if the hit should be cancelled
     */
    public static float reduceFallDamage(float amount) {
        float reduced = Math.max(0.0f, amount / 3.0f - 2.0f);
        if (reduced < 1.0f) {
            return 0.0f;
        }
        return Math.min(reduced, amount);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!(entity instanceof Player player)) {
            return;
        }
        if (BaubleHelper.hasCuriosMatch(player, s -> s.getItem() instanceof ItemCloudRing)) {
            return;
        }
        if (!BaubleHelper.isFirstMatch(player, stack, s -> s.getItem() instanceof ItemCloudRing)) {
            return;
        }
        onWornTick(stack, player);
    }

    @Override
    public void onWornTick(ItemStack stack, LivingEntity entity) {
        if (entity instanceof Player player) {
            tickDoubleJump(player);
        }
    }

    /**
     * Per-player airborne tick count. Vanilla {@code noJumpDelay} is private, so
     * this stands in for the original 10-tick jump cooldown before a double jump.
     */
    private static final Map<UUID, Integer> AIR_TICKS = new HashMap<>();

    private static final int DOUBLE_JUMP_DELAY = 10;

    /**
     * Double-jump state machine restored from 1.12 {@code onWornTick}.
     * Original logic ran only on the client, reading the jump key. Dedicated
     * servers skip input here; a motion-sync packet is listed as a shared request.
     */
    public static void tickDoubleJump(Player player) {
        if (!player.level().isClientSide()) {
            return;
        }

        UUID id = player.getUUID();
        Boolean jumpDownBoxed = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> ItemCloudRingClient.isJumpDown(player));
        boolean jumpDown = Boolean.TRUE.equals(jumpDownBoxed);

        if (player.onGround()) {
            AIR_TICKS.remove(id);
            JUMP_READY.remove(id);
            if (jumpDown) {
                JUMP_READY.put(id, true);
            }
            return;
        }

        int airTicks = AIR_TICKS.merge(id, 1, Integer::sum);

        if (jumpDown && !JUMP_READY.containsKey(id)) {
            JUMP_READY.put(id, true);
        }

        if (jumpDown
                && !player.isInWater()
                && airTicks >= DOUBLE_JUMP_DELAY
                && Boolean.TRUE.equals(JUMP_READY.get(id))) {
            performDoubleJump(player);
            JUMP_READY.put(id, false);
        }
    }

    private static void performDoubleJump(Player player) {
        if (player.level().isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ItemCloudRingClient.playDoubleJumpEffects(player));
            PacketHandler.sendToServer(new PacketPlayerFlagToServer(PacketPlayerFlagToServer.FLAG_RESET_FALL_DISTANCE));
        }

        player.level().playSound(player, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                0.1f, 1.0f + (float) player.level().random.nextGaussian() * 0.05f);

        double boost = 0.75;
        MobEffectInstance jumpBoost = player.getEffect(MobEffects.JUMP);
        if (jumpBoost != null) {
            boost += (jumpBoost.getAmplifier() + 1) * 0.1;
        }

        Vec3 motion = player.getDeltaMovement();
        double motionX = motion.x;
        double motionZ = motion.z;
        if (player.isSprinting()) {
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            motionX -= Mth.sin(yaw) * 0.2;
            motionZ += Mth.cos(yaw) * 0.2;
        }
        player.setDeltaMovement(motionX, boost, motionZ);
        player.fallDistance = 0.0f;
        player.hasImpulse = true;
        ForgeHooks.onLivingJump(player);
    }
}
