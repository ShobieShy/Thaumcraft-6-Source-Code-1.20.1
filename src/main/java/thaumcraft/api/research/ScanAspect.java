package thaumcraft.api.research;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.IPlayerKnowledge.EnumKnowledgeType;

/**
 * Grants {@code !<aspect_tag>} research flags when a scanned object contains that aspect.
 * Registered automatically for every aspect, matching original TC6.
 */
public class ScanAspect implements IScanThing {

    private final String research;
    private final Aspect aspect;

    public ScanAspect(String research, Aspect aspect) {
        this.research = research;
        this.aspect = aspect;
    }

    @Override
    public boolean checkThing(Player player, Object obj) {
        if (obj == null) {
            return false;
        }

        AspectList aspects = null;
        if (obj instanceof Entity entity && !(entity instanceof ItemEntity)) {
            aspects = AspectHelper.getEntityAspects(entity);
        } else {
            ItemStack stack = ScanningManager.getItemFromParams(player, obj);
            if (stack.isEmpty() && obj instanceof BlockPos pos) {
                stack = new ItemStack(player.level().getBlockState(pos).getBlock());
            }
            if (!stack.isEmpty()) {
                aspects = AspectHelper.getObjectAspects(stack);
            }
        }

        return aspects != null && aspects.getAmount(aspect) > 0;
    }

    @Override
    public void onSuccess(Player player, Object obj) {
        if (ThaumcraftApi.internalMethods != null) {
            ThaumcraftApi.internalMethods.addKnowledge(player, EnumKnowledgeType.OBSERVATION,
                    ResearchCategories.getResearchCategory("AUROMANCY"), 1);
            ThaumcraftApi.internalMethods.addKnowledge(player, EnumKnowledgeType.OBSERVATION,
                    ResearchCategories.getResearchCategory("BASICS"), 1);
            ThaumcraftApi.internalMethods.addKnowledge(player, EnumKnowledgeType.OBSERVATION,
                    ResearchCategories.getResearchCategory("ALCHEMY"), 1);
        }
    }

    @Override
    public String getResearchKey(Player player, Object object) {
        return research;
    }
}
