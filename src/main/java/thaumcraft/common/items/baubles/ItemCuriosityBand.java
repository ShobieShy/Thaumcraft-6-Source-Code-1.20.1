package thaumcraft.common.items.baubles;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;

/**
 * Headband of Curiosity. Original 1.12 behavior converted XP orbs into a chance
 * at observation or theory knowledge. Scanning integration is owned elsewhere;
 * {@link #isWearingBand(Player)} is the shared query those systems should use.
 */
public class ItemCuriosityBand extends Item implements IBaubleItem {

    public ItemCuriosityBand() {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE));
    }

    @Override
    public String getBaubleSlot() {
        return "head";
    }

    /**
     * True if the player is wearing or carrying the band.
     * Checks Curios first, then inventory, offhand, and armor.
     */
    public static boolean isWearingBand(Player player) {
        return BaubleHelper.isEquippedOrCarried(player, ItemCuriosityBand.class);
    }

    /**
     * Research bonus multiplier associated with the band.
     * Scanning code should apply this when {@link #isWearingBand(Player)} is true.
     */
    public static float getResearchBonus() {
        return 1.25f;
    }

    /**
     * Original 1.12 XP-orb conversion. Call from the XP pickup event.
     * Half the orb value is converted; that amount drives a chance to grant
     * theory (5% per point) or observation (20% per point) knowledge.
     *
     * @return XP that the event hook should subtract from the orb, or 0 if unused
     */
    public static int handleXpPickup(Player player, ExperienceOrb orb) {
        if (player == null || orb == null || player.level().isClientSide()) {
            return 0;
        }
        return handleXpPickup(player, orb.getValue());
    }

    /**
     * Same conversion as {@link #handleXpPickup(Player, ExperienceOrb)} using a raw XP value.
     *
     * @return XP that should be removed from the orb
     */
    public static int handleXpPickup(Player player, int orbValue) {
        if (player == null || player.level().isClientSide()) {
            return 0;
        }
        if (!isWearingBand(player) || orbValue <= 1) {
            return 0;
        }

        int converted = orbValue / 2;
        float roll = player.getRandom().nextFloat();
        ResearchCategory category = randomCategory(player);
        if (category != null) {
            if (roll < 0.05f * converted) {
                ThaumcraftApi.internalMethods.addKnowledge(player, IPlayerKnowledge.EnumKnowledgeType.THEORY, category, 1);
            } else if (roll < 0.2f * converted) {
                ThaumcraftApi.internalMethods.addKnowledge(player, IPlayerKnowledge.EnumKnowledgeType.OBSERVATION, category, 1);
            }
        }
        return converted;
    }

    private static ResearchCategory randomCategory(Player player) {
        if (ResearchCategories.researchCategories.isEmpty()) {
            return null;
        }
        String[] keys = ResearchCategories.researchCategories.keySet().toArray(new String[0]);
        String key = keys[player.getRandom().nextInt(keys.length)];
        return ResearchCategories.getResearchCategory(key);
    }
}
