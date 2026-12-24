package thaumcraft.common.golems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.golems.ISealDisplayer;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.menu.LogisticsMenu;
import thaumcraft.common.menu.SealMenu;
import thaumcraft.init.ModSounds;

import java.util.List;

/**
 * Golem bell: open seal GUIs, sneak-remove seals, open logistics, and toggle golem follow.
 * Bell key 0 remains a no-op; this item handles interaction directly.
 */
public class ItemGolemBell extends Item implements ISealDisplayer {

    public ItemGolemBell() {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        Player player = context.getPlayer();

        if (player == null) {
            return InteractionResult.PASS;
        }

        player.swing(context.getHand());

        ISealEntity sealEntity = SealHandler.getSealEntity(level.dimension(), new SealPos(pos, side));
        if (sealEntity != null) {
            if (!level.isClientSide()) {
                handleSealInteraction(level, player, sealEntity);
            }
            return InteractionResult.SUCCESS;
        }

        if (player.isShiftKeyDown() && canOpenLogistics(player)) {
            if (!level.isClientSide()) {
                openLogisticsGui(player, pos, side);
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.swing(hand);

        ISealEntity sealEntity = getSealFromRaytrace(player);
        if (sealEntity != null) {
            if (!level.isClientSide()) {
                handleSealInteraction(level, player, sealEntity);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }

        if (player.isShiftKeyDown() && canOpenLogistics(player)) {
            if (!level.isClientSide()) {
                openLogisticsGui(player, player.blockPosition(), Direction.UP);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }

        if (!level.isClientSide()) {
            List<EntityThaumcraftGolem> golems = level.getEntitiesOfClass(
                    EntityThaumcraftGolem.class,
                    new AABB(player.blockPosition()).inflate(16.0),
                    golem -> golem.isOwner(player));

            if (!golems.isEmpty()) {
                for (EntityThaumcraftGolem golem : golems) {
                    golem.setFollowingOwner(!golem.isFollowingOwner());
                }
                level.playSound(null, player.blockPosition(), ModSounds.ZAP.get(),
                        SoundSource.BLOCKS, 0.6f, 1.0f + level.random.nextFloat() * 0.1f);
                return InteractionResultHolder.success(player.getItemInHand(hand));
            }
        }

        return super.use(level, player, hand);
    }

    private static void handleSealInteraction(Level level, Player player, ISealEntity sealEntity) {
        if (player.isShiftKeyDown()) {
            SealHandler.removeSealEntity(level, sealEntity.getSealPos(), false);
            level.playSound(null, sealEntity.getSealPos().pos, ModSounds.ZAP.get(), SoundSource.BLOCKS, 0.5f, 1.0f);
        } else {
            openSealGui(player, sealEntity);
        }
    }

    private static boolean canOpenLogistics(Player player) {
        return ThaumcraftCapabilities.knowsResearch(player, "GOLEMLOGISTICS");
    }

    private static void openSealGui(Player player, ISealEntity sealEntity) {
        if (!(player instanceof ServerPlayer serverPlayer) || sealEntity.getSealPos() == null) {
            return;
        }

        NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("item.thaumcraft.golem_bell");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player menuPlayer) {
                return new SealMenu(containerId, playerInventory, sealEntity);
            }
        }, (FriendlyByteBuf buf) -> {
            buf.writeBlockPos(sealEntity.getSealPos().pos);
            buf.writeByte(sealEntity.getSealPos().face.ordinal());
        });
    }

    private static void openLogisticsGui(Player player, BlockPos pos, Direction side) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("item.thaumcraft.golem_bell");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player menuPlayer) {
                return new LogisticsMenu(containerId, playerInventory, pos, side);
            }
        }, (FriendlyByteBuf buf) -> {
            buf.writeBlockPos(pos);
            buf.writeByte(side.ordinal());
        });
    }

    /**
     * Find a seal by clipping the player's look vector and checking the hit face.
     */
    public static ISealEntity getSealFromRaytrace(Player player) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookEnd = eyePos.add(player.getLookAngle().scale(5.0));
        BlockHitResult hitResult = player.level().clip(new ClipContext(
                eyePos, lookEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));

        if (hitResult.getType() == HitResult.Type.BLOCK) {
            ISealEntity sealEntity = SealHandler.getSealEntity(
                    player.level().dimension(),
                    new SealPos(hitResult.getBlockPos(), hitResult.getDirection()));
            if (sealEntity != null) {
                return sealEntity;
            }
        }

        return findSealAlongLook(player, eyePos, lookEnd);
    }

    /**
     * Fallback for seals on faces that outline clipping can miss, such as thin blocks.
     */
    private static ISealEntity findSealAlongLook(Player player, Vec3 start, Vec3 end) {
        Level level = player.level();
        AABB search = new AABB(start, end).inflate(1.0);
        ISealEntity closest = null;
        double closestDist = Double.MAX_VALUE;

        int minX = (int) Math.floor(search.minX);
        int minY = (int) Math.floor(search.minY);
        int minZ = (int) Math.floor(search.minZ);
        int maxX = (int) Math.floor(search.maxX);
        int maxY = (int) Math.floor(search.maxY);
        int maxZ = (int) Math.floor(search.maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    for (Direction face : Direction.values()) {
                        ISealEntity sealEntity = SealHandler.getSealEntity(level.dimension(), new SealPos(pos, face));
                        if (sealEntity == null) {
                            continue;
                        }
                        Vec3 faceCenter = Vec3.atCenterOf(pos).add(
                                face.getStepX() * 0.51,
                                face.getStepY() * 0.51,
                                face.getStepZ() * 0.51);
                        double dist = distanceToSegment(faceCenter, start, end);
                        if (dist < 0.75 && start.distanceToSqr(faceCenter) < closestDist) {
                            closest = sealEntity;
                            closestDist = start.distanceToSqr(faceCenter);
                        }
                    }
                }
            }
        }
        return closest;
    }

    private static double distanceToSegment(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 segment = end.subtract(start);
        double lengthSq = segment.lengthSqr();
        if (lengthSq < 1.0E-6) {
            return point.distanceTo(start);
        }
        double t = point.subtract(start).dot(segment) / lengthSq;
        t = Math.max(0.0, Math.min(1.0, t));
        return point.distanceTo(start.add(segment.scale(t)));
    }
}
