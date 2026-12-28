package thaumcraft.common.golems;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.ISealDisplayer;
import thaumcraft.init.ModEntities;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Places a configured Thaumcraft golem. Properties and rank XP are stored on the stack.
 */
public class ItemGolemPlacer extends Item implements ISealDisplayer {

    public ItemGolemPlacer() {
        super(new Item.Properties()
                .stacksTo(16)
                .rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (player == null) {
            return InteractionResult.FAIL;
        }

        BlockState blockState = level.getBlockState(pos);
        if (!blockState.isSolid()) {
            return InteractionResult.FAIL;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockPos spawnPos = pos.relative(side);

        if (!player.mayUseItemAt(spawnPos, side, stack)) {
            return InteractionResult.FAIL;
        }

        ServerLevel serverLevel = (ServerLevel) level;
        EntityThaumcraftGolem golem = ModEntities.THAUMCRAFT_GOLEM.get().create(serverLevel);

        if (golem != null) {
            golem.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                    player.getYRot(), 0.0f);

            golem.setValidSpawn();
            golem.setOwned(true);
            golem.setOwnerUUID(player.getUUID());

            if (ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("props")) {
                IGolemProperties props = GolemProperties.fromLong(ItemStackData.getTag(stack).getLong("props"));
                golem.setProperties(props);
            }

            if (ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("xp")) {
                golem.setRankXp(ItemStackData.getTag(stack).getInt("xp"));
            }

            golem.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(spawnPos),
                    MobSpawnType.SPAWN_EGG, null, null);

            int homeRange = golem.getProperties().hasTrait(EnumGolemTrait.SCOUT) ? 48 : 32;
            golem.restrictTo(spawnPos, homeRange);

            if (serverLevel.addFreshEntity(golem)) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                return InteractionResult.CONSUME;
            }
        }

        return InteractionResult.FAIL;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        if (ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("props")) {
            IGolemProperties props = GolemProperties.fromLong(ItemStackData.getTag(stack).getLong("props"));

            if (props.hasTrait(EnumGolemTrait.SMART)) {
                int rank = props.getRank();
                if (rank >= 10) {
                    tooltip.add(Component.translatable("golem.rank")
                            .append(" " + rank)
                            .withStyle(ChatFormatting.GOLD));
                } else {
                    int xp = ItemStackData.getTag(stack).contains("xp") ? ItemStackData.getTag(stack).getInt("xp") : 0;
                    int xpNeeded = (rank + 1) * (rank + 1) * EntityThaumcraftGolem.XP_MULTIPLIER;
                    tooltip.add(Component.translatable("golem.rank")
                            .append(" " + rank + " ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(Component.literal("(" + xp + "/" + xpNeeded + ")")
                                    .withStyle(ChatFormatting.DARK_GREEN)));
                }
            }

            tooltip.add(props.getMaterial().getLocalizedName().copy()
                    .withStyle(ChatFormatting.GREEN));

            for (EnumGolemTrait trait : props.getTraits()) {
                tooltip.add(Component.literal("-").append(trait.getLocalizedName())
                        .withStyle(ChatFormatting.BLUE));
            }
        }

        super.appendHoverText(stack, level, tooltip, flag);
    }

    public static ItemStack createGolemStack(Item item, IGolemProperties props, int xp) {
        ItemStack stack = new ItemStack(item);
        ItemStackData.getOrCreateTag(stack).putLong("props", props.toLong());
        if (xp > 0) {
            ItemStackData.getTag(stack).putInt("xp", xp);
        }
        return stack;
    }

    public static ItemStack createDefaultStack(Item item) {
        return createGolemStack(item, new GolemProperties(), 0);
    }
}
