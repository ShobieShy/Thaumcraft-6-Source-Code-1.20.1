package thaumcraft.common.golems.seals;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.ThaumcraftInvHelper;
import thaumcraft.common.lib.utils.InventoryUtils;

/**
 * Shared item-filter matching for seals.
 * Replaces 1.12 ore-dictionary comparisons with Forge item tags.
 */
public final class SealItemMatching {

    private SealItemMatching() {
    }

    public static ThaumcraftInvHelper.InvFilter invFilter(boolean matchMeta, boolean matchNbt, boolean matchTags, boolean matchMod) {
        return new ThaumcraftInvHelper.InvFilter(!matchMeta, !matchNbt, matchTags, matchMod);
    }

    public static boolean matches(ItemStack stack, ItemStack filter, ThaumcraftInvHelper.InvFilter invFilter) {
        return InventoryUtils.areItemStacksEqual(filter, stack, invFilter);
    }

    public static boolean matchesFilters(NonNullList<ItemStack> filter, boolean blacklist, ItemStack stack,
                                         ThaumcraftInvHelper.InvFilter invFilter) {
        return InventoryUtils.matchesFilters(filter, blacklist, stack, invFilter);
    }

    /**
     * Find the first carried/listed stack that satisfies the seal filter.
     * When whitelist matching succeeds, the matching filter slot size is returned as well.
     */
    public static Match findFirstMatch(NonNullList<ItemStack> filter, NonNullList<Integer> sizes, boolean blacklist,
                                       NonNullList<ItemStack> stacks, ThaumcraftInvHelper.InvFilter invFilter) {
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty() || stack.getCount() <= 0) {
                continue;
            }
            boolean allow = false;
            boolean allEmpty = true;
            boolean matchedBlacklist = false;
            for (int idx = 0; idx < filter.size(); idx++) {
                ItemStack filterStack = filter.get(idx);
                if (filterStack == null || filterStack.isEmpty()) {
                    continue;
                }
                allEmpty = false;
                boolean equal = InventoryUtils.areItemStacksEqual(filterStack.copy(), stack.copy(), invFilter);
                if (blacklist) {
                    if (equal) {
                        matchedBlacklist = true;
                        break;
                    }
                    allow = true;
                } else if (equal) {
                    int size = (sizes != null && idx < sizes.size()) ? sizes.get(idx) : 0;
                    return new Match(stack, size);
                }
            }
            if (matchedBlacklist) {
                continue;
            }
            if (blacklist && (allow || allEmpty)) {
                return new Match(stack, 0);
            }
        }
        return Match.EMPTY;
    }

    public record Match(ItemStack stack, int size) {
        public static final Match EMPTY = new Match(ItemStack.EMPTY, 0);

        public boolean isEmpty() {
            return stack == null || stack.isEmpty();
        }
    }
}
