package thaumcraft.common.golems;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.common.lib.utils.InventoryUtils;

import java.util.UUID;

/**
 * Lets golems simulate player clicks on blocks through a FakePlayer.
 */
public class GolemInteractionHelper {

    private static final GameProfile GOLEM_PROFILE = new GameProfile(
            UUID.fromString("41C82C87-7F55-4A23-8F37-4B2B6F2E3A5E"),
            "FakeThaumcraftGolem");

    public static void golemClick(Level level, IGolemAPI golem, BlockPos pos, Direction face,
            ItemStack clickStack, boolean sneaking, boolean rightClick) {

        if (!(level instanceof ServerLevel serverLevel) || golem.getGolemEntity() == null) {
            return;
        }

        FakePlayer fp = FakePlayerFactory.get(serverLevel, GOLEM_PROFILE);

        fp.setPos(golem.getGolemEntity().getX(),
                golem.getGolemEntity().getY(),
                golem.getGolemEntity().getZ());
        fp.setYRot(golem.getGolemEntity().getYRot());
        fp.setXRot(golem.getGolemEntity().getXRot());

        ItemStack used = clickStack == null ? ItemStack.EMPTY : clickStack;
        fp.setItemInHand(InteractionHand.MAIN_HAND, used);
        fp.setShiftKeyDown(sneaking);

        if (!rightClick) {
            try {
                fp.gameMode.destroyBlock(pos);
            } catch (Exception ignored) {
            }
        } else {
            if (fp.getMainHandItem().getItem() instanceof BlockItem blockItem) {
                BlockPos placePos = pos.relative(face);
                if (!mayPlace(level, blockItem, placePos)) {
                    golem.getGolemEntity().setPos(
                            golem.getGolemEntity().getX() + face.getStepX(),
                            golem.getGolemEntity().getY() + face.getStepY(),
                            golem.getGolemEntity().getZ() + face.getStepZ());
                }
            }

            try {
                Vec3 hitVec = new Vec3(
                        pos.getX() + 0.5 + face.getStepX() * 0.5,
                        pos.getY() + 0.5 + face.getStepY() * 0.5,
                        pos.getZ() + 0.5 + face.getStepZ() * 0.5);
                BlockHitResult hitResult = new BlockHitResult(hitVec, face, pos, false);

                fp.gameMode.useItemOn(fp, level, fp.getItemInHand(InteractionHand.MAIN_HAND),
                        InteractionHand.MAIN_HAND, hitResult);
            } catch (Exception ignored) {
            }
        }

        golem.addRankXp(1);

        if (!fp.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()
                && fp.getItemInHand(InteractionHand.MAIN_HAND).getCount() <= 0) {
            fp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }

        dropSomeItems(fp, golem);
        golem.swingArm();
    }

    private static boolean mayPlace(Level level, BlockItem blockItem, BlockPos pos) {
        BlockState existingState = level.getBlockState(pos);
        if (existingState.canOcclude()) {
            return false;
        }
        return level.getEntities(null,
                blockItem.getBlock().defaultBlockState().getShape(level, pos).bounds().move(pos)).isEmpty();
    }

    private static void dropSomeItems(FakePlayer fp, IGolemAPI golem) {
        for (int i = 0; i < fp.getInventory().items.size(); i++) {
            ItemStack stack = fp.getInventory().items.get(i);
            if (!stack.isEmpty()) {
                if (golem.canCarry(stack, true)) {
                    ItemStack remaining = golem.holdItem(stack);
                    fp.getInventory().items.set(i, remaining);
                }

                if (!fp.getInventory().items.get(i).isEmpty()) {
                    InventoryUtils.dropItemAtEntity(golem.getGolemWorld(),
                            fp.getInventory().items.get(i), golem.getGolemEntity());
                    fp.getInventory().items.set(i, ItemStack.EMPTY);
                }
            }
        }

        for (int i = 0; i < fp.getInventory().armor.size(); i++) {
            ItemStack stack = fp.getInventory().armor.get(i);
            if (!stack.isEmpty()) {
                if (golem.canCarry(stack, true)) {
                    ItemStack remaining = golem.holdItem(stack);
                    fp.getInventory().armor.set(i, remaining);
                }

                if (!fp.getInventory().armor.get(i).isEmpty()) {
                    InventoryUtils.dropItemAtEntity(golem.getGolemWorld(),
                            fp.getInventory().armor.get(i), golem.getGolemEntity());
                    fp.getInventory().armor.set(i, ItemStack.EMPTY);
                }
            }
        }

        ItemStack leftover = fp.getMainHandItem();
        if (!leftover.isEmpty()) {
            if (golem.canCarry(leftover, true)) {
                leftover = golem.holdItem(leftover);
            }
            if (!leftover.isEmpty()) {
                InventoryUtils.dropItemAtEntity(golem.getGolemWorld(), leftover, golem.getGolemEntity());
            }
            fp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    public static boolean harvestCrop(Level level, IGolemAPI golem, BlockPos pos) {
        if (!(level instanceof ServerLevel)) {
            return false;
        }

        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }

        golemClick(level, golem, pos, Direction.UP, ItemStack.EMPTY, false, false);
        return true;
    }

    public static boolean useItemOnBlock(Level level, IGolemAPI golem, BlockPos pos,
            ItemStack item, Direction face) {
        if (item == null || item.isEmpty()) {
            return false;
        }

        golemClick(level, golem, pos, face, item, false, true);
        return true;
    }
}
