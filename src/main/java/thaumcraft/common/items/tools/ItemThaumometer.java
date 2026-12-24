package thaumcraft.common.items.tools;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.common.items.ItemTC;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.misc.PacketAuraToClient;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.utils.DistHelper;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModSounds;

/**
 * Thaumometer - the basic scanning tool of Thaumcraft.
 * Right-click to scan entities and blocks to discover their aspects
 * and unlock research.
 */
public class ItemThaumometer extends ItemTC {

    private static final double SCAN_RANGE = 9.0;

    public ItemThaumometer() {
        super(new Properties()
                .stacksTo(1)
                .rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                    ModSounds.SCAN.get(), SoundSource.PLAYERS, 0.5f, 1.0f, false);
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.drawThaumometerScanFX(player));
            return InteractionResultHolder.success(stack);
        }

        doScan(level, player);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!(entity instanceof Player player)) {
            return;
        }

        boolean held = isSelected || slotId == 0;
        if (!held) {
            return;
        }

        if (!level.isClientSide() && entity.tickCount % 20 == 0 && player instanceof ServerPlayer serverPlayer) {
            updateAuraInfo(level, serverPlayer);
        }

        if (level.isClientSide() && entity.tickCount % 5 == 0) {
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.highlightThaumometerTargets(player));
        }
    }

    private void doScan(Level level, Player player) {
        Entity targetEntity = getTargetEntity(level, player, SCAN_RANGE);
        if (targetEntity != null) {
            ScanningManager.scanTheThing(player, targetEntity);
            return;
        }

        BlockHitResult blockHit = getTargetBlock(level, player, SCAN_RANGE);
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            ScanningManager.scanTheThing(player, blockHit.getBlockPos());
            return;
        }

        ScanningManager.scanTheThing(player, (BlockPos) null);
    }

    private void updateAuraInfo(Level level, ServerPlayer player) {
        AuraChunk ac = AuraHandler.getAuraChunk(level.dimension(),
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4);
        if (ac == null) {
            return;
        }

        if ((ac.getFlux() > ac.getVis() || ac.getFlux() > ac.getBase() / 3)
                && !ThaumcraftCapabilities.knowsResearch(player, "FLUX")) {
            ResearchManager.startResearchWithPopup(player, "FLUX");
            player.displayClientMessage(
                    Component.literal("\u00A75").append(Component.translatable("research.FLUX.warn")),
                    true);
        }

        PacketHandler.sendToPlayer(new PacketAuraToClient(ac), player);
    }

    private Entity getTargetEntity(Level level, Player player, double range) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 targetPos = eyePos.add(lookVec.scale(range));

        var aabb = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(1.0);
        var entities = level.getEntities(player, aabb, e -> e != player && e.isPickable());

        Entity closest = null;
        double closestDist = range;

        for (Entity entity : entities) {
            var entityAABB = entity.getBoundingBox().inflate(entity.getPickRadius());
            var optional = entityAABB.clip(eyePos, targetPos);
            if (optional.isPresent()) {
                double dist = eyePos.distanceTo(optional.get());
                if (dist < closestDist) {
                    closest = entity;
                    closestDist = dist;
                }
            }
        }

        return closest;
    }

    private BlockHitResult getTargetBlock(Level level, Player player, double range) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 targetPos = eyePos.add(lookVec.scale(range));

        return level.clip(new ClipContext(eyePos, targetPos,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
    }
}
