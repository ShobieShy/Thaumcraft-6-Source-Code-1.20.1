package thaumcraft.api.research;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/**
 * Scan matcher for a set of items and/or item tags. Replaces 1.12 ScanOreDictionary.
 */
public class ScanItems implements IScanThing {

    private final String research;
    private final List<ItemStack> stacks = new ArrayList<>();
    private final List<TagKey<Item>> tags = new ArrayList<>();

    public ScanItems(String research, ItemLike... items) {
        this.research = research;
        for (ItemLike item : items) {
            if (item != null) {
                this.stacks.add(new ItemStack(item));
            }
        }
    }

    @SafeVarargs
    public ScanItems(String research, TagKey<Item>... tags) {
        this.research = research;
        for (TagKey<Item> tag : tags) {
            if (tag != null) {
                this.tags.add(tag);
            }
        }
    }

    public ScanItems add(ItemLike item) {
        if (item != null) {
            stacks.add(new ItemStack(item));
        }
        return this;
    }

    public ScanItems add(TagKey<Item> tag) {
        if (tag != null) {
            tags.add(tag);
        }
        return this;
    }

    @Override
    public boolean checkThing(Player player, Object obj) {
        ItemStack target = ItemStack.EMPTY;
        if (obj instanceof ItemStack stack) {
            target = stack;
        } else if (obj instanceof ItemEntity itemEntity) {
            target = itemEntity.getItem();
        } else {
            target = ScanningManager.getItemFromParams(player, obj);
        }
        if (target.isEmpty()) {
            return false;
        }
        for (ItemStack stack : stacks) {
            if (ItemStack.isSameItem(target, stack)) {
                return true;
            }
        }
        for (TagKey<Item> tag : tags) {
            if (target.is(tag)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getResearchKey(Player player, Object object) {
        return research;
    }
}
