package thaumcraft.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerListener;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.entities.monster.EntityPech;
import thaumcraft.common.entities.monster.PechTrades;
import thaumcraft.common.menu.slot.OutputSlot;
import thaumcraft.init.ModMenuTypes;
import thaumcraft.init.ModSounds;

import java.util.ArrayList;
import java.util.List;

/**
 * PechMenu - Menu for trading with tamed Pechs.
 * 
 * Place an item in the input slot and click trade to receive items
 * based on the Pech's inventory and the value of the offered item.
 * 
 * Slot Layout:
 * - 0: Input slot (item to trade)
 * - 1-4: Output slots (traded items from Pech)
 * - 5-31: Player inventory
 * - 32-40: Player hotbar
 */
public class PechMenu extends AbstractContainerMenu implements ContainerListener {
    
    private final EntityPech pech;
    private final Player player;
    private final SimpleContainer tradeInventory;
    
    // Client constructor
    public PechMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, getEntity(playerInventory, extraData));
    }
    
    // Server constructor
    public PechMenu(int containerId, Inventory playerInventory, EntityPech pech) {
        super(ModMenuTypes.PECH_TRADING.get(), containerId);
        this.pech = pech;
        this.player = playerInventory.player;
        
        // Set pech as trading
        pech.trading = true;
        
        // Create trade inventory (1 input + 4 outputs)
        this.tradeInventory = new SimpleContainer(5);
        tradeInventory.addListener(this);
        
        // Slot 0: Input slot
        addSlot(new Slot(tradeInventory, 0, 36, 29));
        
        // Slots 1-4: Output slots (2x2 grid)
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                addSlot(new OutputSlot(tradeInventory, 1 + col + row * 2, 106 + col * 18, 20 + row * 18));
            }
        }
        
        // Player inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        
        // Player hotbar
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }
    
    private static EntityPech getEntity(Inventory playerInventory, FriendlyByteBuf extraData) {
        int entityId = extraData.readInt();
        Entity entity = playerInventory.player.level().getEntity(entityId);
        if (entity instanceof EntityPech pechEntity) {
            return pechEntity;
        }
        throw new IllegalStateException("Entity is not a Pech");
    }
    
    @Override
    public void containerChanged(Container container) {
        broadcastChanges();
    }
    
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button == 0) {
            // Trade button clicked
            generateTradeResults();
            return true;
        }
        return false;
    }
    
    private boolean hasStuffInPack() {
        for (ItemStack stack : pech.loot) {
            if (stack != null && !stack.isEmpty() && stack.getCount() > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Generate trade results based on the input item.
     * Mirrors 1.12 ContainerPech.generateContents.
     */
    private void generateTradeResults() {
        if (player.level().isClientSide) {
            return;
        }

        ItemStack input = tradeInventory.getItem(0);
        if (input.isEmpty()) {
            return;
        }
        if (!tradeInventory.getItem(1).isEmpty() || !tradeInventory.getItem(2).isEmpty()
                || !tradeInventory.getItem(3).isEmpty() || !tradeInventory.getItem(4).isEmpty()) {
            return;
        }
        if (!pech.isValued(input)) {
            return;
        }

        int value = pech.getValue(input);
        if (player.level().random.nextInt(100) <= value / 2) {
            pech.setTamed(false);
            pech.playSound(ModSounds.PECH_TRADE.get(), 0.4f, 1.0f);
        }
        if (player.level().random.nextInt(5) == 0) {
            value += player.level().random.nextInt(3);
        } else if (player.level().random.nextBoolean()) {
            value -= player.level().random.nextInt(3);
        }

        List<PechTrades.TradeOption> table = PechTrades.tableFor(pech.getPechType());
        while (value > 0) {
            int am = Math.min(5, Math.max((value + 1) / 2, player.level().random.nextInt(Math.max(1, value)) + 1));
            value -= am;
            if (am == 1 && player.level().random.nextBoolean() && hasStuffInPack()) {
                ArrayList<Integer> lootSlots = new ArrayList<>();
                for (int a = 0; a < pech.loot.size(); ++a) {
                    if (pech.loot.get(a) != null && !pech.loot.get(a).isEmpty() && pech.loot.get(a).getCount() > 0) {
                        lootSlots.add(a);
                    }
                }
                if (lootSlots.isEmpty()) {
                    continue;
                }
                int r = lootSlots.get(player.level().random.nextInt(lootSlots.size()));
                ItemStack taken = pech.loot.get(r).copy();
                taken.setCount(1);
                addStack(taken);
                pech.loot.get(r).shrink(1);
                if (pech.loot.get(r).getCount() <= 0) {
                    pech.loot.set(r, ItemStack.EMPTY);
                }
            } else {
                if (am >= 4 && player.level().random.nextBoolean()) {
                    continue;
                }
                PechTrades.TradeOption chosen = null;
                int guard = 0;
                do {
                    chosen = table.get(player.level().random.nextInt(table.size()));
                    guard++;
                } while (chosen.value() != am && guard < 64);
                if (chosen != null && chosen.value() == am) {
                    addStack(chosen.resolve(player.level().registryAccess()).copy());
                }
            }
        }
        tradeInventory.removeItem(0, 1);
        broadcastChanges();
    }

    private void addStack(ItemStack stack) {
        for (int a = 1; a < 5; ++a) {
            if (tradeInventory.getItem(a).isEmpty()) {
                tradeInventory.setItem(a, stack);
                break;
            }
            if (ItemStack.isSameItemSameComponents(tradeInventory.getItem(a), stack)
                    && tradeInventory.getItem(a).getCount() + stack.getCount() < tradeInventory.getItem(a).getMaxStackSize()) {
                tradeInventory.getItem(a).grow(stack.getCount());
                break;
            }
        }
    }
    
    @Override
    public boolean stillValid(Player player) {
        return pech.isAlive() && pech.isTamed() && pech.distanceTo(player) < 8.0f;
    }
    
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        
        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            result = stackInSlot.copy();
            
            if (index == 0) {
                // Move from input slot to player inventory
                if (!moveItemStackTo(stackInSlot, 5, 41, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= 1 && index < 5) {
                // Move from output slots to player inventory
                if (!moveItemStackTo(stackInSlot, 5, 41, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= 5 && index < 41) {
                // Move from player inventory to input slot
                if (!moveItemStackTo(stackInSlot, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            }
            
            if (stackInSlot.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            
            if (stackInSlot.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            
            slot.onTake(player, stackInSlot);
        }
        
        return result;
    }
    
    @Override
    public void removed(Player player) {
        super.removed(player);
        pech.trading = false;
        
        // Return items to player or drop them
        if (!player.level().isClientSide()) {
            for (int i = 0; i < 5; i++) {
                ItemStack stack = tradeInventory.removeItemNoUpdate(i);
                if (!stack.isEmpty()) {
                    ItemEntity dropped = player.drop(stack, false);
                    if (dropped != null) {
                        dropped.getPersistentData().putBoolean(EntityPech.PECH_DROP_TAG, true);
                    }
                }
            }
        }
    }
    
    public EntityPech getPech() {
        return pech;
    }
    
    public Container getTradeInventory() {
        return tradeInventory;
    }
}
