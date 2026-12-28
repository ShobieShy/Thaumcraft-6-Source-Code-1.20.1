package thaumcraft.common.items.consumables;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.blocks.ILabelable;

/**
 * Label - Can be applied to essentia containers to filter them.
 * Labels can be blank or filled with an aspect.
 */
public class ItemLabel extends Item implements IEssentiaContainerItem {

    private final boolean isFilled;

    public ItemLabel(boolean filled) {
        super(new Item.Properties());
        this.isFilled = filled;
    }

    public static ItemLabel createBlank() {
        return new ItemLabel(false);
    }

    public static ItemLabel createFilled() {
        return new ItemLabel(true);
    }

    /**
     * Gets the aspect stored on this label, if any.
     */
    public Aspect getAspect(ItemStack stack) {
        if (isFilled && ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("aspect")) {
            return Aspect.getAspect(ItemStackData.getTag(stack).getString("aspect"));
        }
        return null;
    }

    /**
     * Sets the aspect on this label.
     */
    public void setAspect(ItemStack stack, Aspect aspect) {
        if (aspect != null) {
            ItemStackData.getOrCreateTag(stack).putString("aspect", aspect.getTag());
        }
    }

    @Override
    public AspectList getAspects(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        return aspect == null ? null : new AspectList().add(aspect, 1);
    }

    @Override
    public void setAspects(ItemStack stack, AspectList aspects) {
        if (aspects != null && aspects.size() > 0) {
            setAspect(stack, aspects.getAspects()[0]);
        }
    }

    @Override
    public boolean ignoreContainedAspects() {
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (level.isClientSide() || player == null) {
            return InteractionResult.PASS;
        }

        BlockState state = level.getBlockState(pos);

        // Check if the block implements ILabelable
        if (state.getBlock() instanceof ILabelable labelable) {
            if (labelable.applyLabel(player, pos, side, stack)) {
                stack.shrink(1);
                player.inventoryMenu.broadcastChanges();
                return InteractionResult.SUCCESS;
            }
        }

        // Check if the tile entity implements ILabelable
        BlockEntity te = level.getBlockEntity(pos);
        if (te instanceof ILabelable labelable) {
            if (labelable.applyLabel(player, pos, side, stack)) {
                stack.shrink(1);
                player.inventoryMenu.broadcastChanges();
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }
}
