package thaumcraft.common.items.tools;

import net.minecraft.ChatFormatting;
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
 * Thaumometer used to scan objects, reveal aspects, and read local aura.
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

        level.playSound(player, player.getX(), player.getY(), player.getZ(),
                ModSounds.SCAN.get(), SoundSource.PLAYERS, 0.5f, 1.0f);

        if (level.isClientSide()) {
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.thaumometerScanFx(player));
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

        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held) {
            return;
        }

        if (!level.isClientSide() && entity.tickCount % 20 == 0 && player instanceof ServerPlayer serverPlayer) {
            updateAuraInfo(level, serverPlayer);
        }

        if (level.isClientSide() && entity.tickCount % 5 == 0) {
            DistHelper.runWhenClient(() -> thaumcraft.client.ClientHooks.highlightScannables(player));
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
        AuraChunk aura = AuraHandler.getAuraChunk(level.dimension(), player.blockPosition().getX() >> 4, player.blockPosition().getZ() >> 4);
        if (aura == null) {
            return;
        }

        if ((aura.getFlux() > aura.getVis() || aura.getFlux() > aura.getBase() / 3.0f)
                && !ThaumcraftCapabilities.knowsResearch(player, "FLUX")) {
            ResearchManager.startResearchWithPopup(player, "FLUX");
            player.displayClientMessage(Component.translatable("research.FLUX.warn").withStyle(ChatFormatting.DARK_PURPLE), true);
        }

        PacketHandler.sendToPlayer(new PacketAuraToClient(aura), player);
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
