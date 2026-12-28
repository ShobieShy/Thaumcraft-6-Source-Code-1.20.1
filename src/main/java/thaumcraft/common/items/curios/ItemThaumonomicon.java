package thaumcraft.common.items.curios;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.common.items.ItemTC;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.utils.DistHelper;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Thaumonomicon - the player's guide to all things Thaumcraft.
 * Opens the research GUI when used.
 */
public class ItemThaumonomicon extends ItemTC {

    public ItemThaumonomicon() {
        super(new Properties()
                .stacksTo(1)
                .rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            completeKnownSiblings(player);
            IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
            if (knowledge != null) {
                knowledge.sync(serverPlayer);
            }
            return InteractionResultHolder.consume(stack);
        }

        if (level.isClientSide()) {
            DistHelper.runWhenClient(thaumcraft.client.ClientHooks::openThaumonomicon);
            return InteractionResultHolder.success(stack);
        }

        return InteractionResultHolder.consume(stack);
    }

    /**
     * Original Thaumonomicon behaviour: opening the book completes sibling
     * research for entries the player already knows.
     */
    private static void completeKnownSiblings(Player player) {
        IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (knowledge == null) {
            return;
        }
        for (ResearchCategory cat : ResearchCategories.researchCategories.values()) {
            for (ResearchEntry entry : cat.research.values()) {
                if (!knowledge.isResearchKnown(entry.getKey()) || entry.getSiblings() == null) {
                    continue;
                }
                for (String sibling : entry.getSiblings()) {
                    if (!knowledge.isResearchKnown(sibling)) {
                        ResearchManager.completeResearch(player, sibling);
                    }
                }
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thaumcraft.thaumonomicon.desc"));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.thaumcraft.thaumonomicon");
    }
}
