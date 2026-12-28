package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/**
 * Warded jar that stores essentia.
 * Connects to tubes from above and implements both container and transport APIs.
 */
public class TileJar extends TileThaumcraft implements IAspectSource, IEssentiaTransport {

    public static final int CAPACITY = 250;

    protected Aspect aspect = null;
    protected Aspect aspectFilter = null;
    protected int amount = 0;
    protected int facing = 2;
    protected boolean blocked = false;

    private int tickCount = 0;

    public TileJar(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public TileJar(BlockPos pos, BlockState state) {
        this(ModBlockEntities.JAR.get(), pos, state);
    }

    @Override
    protected void writeSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeSyncNBT(tag, registries);
        if (aspect != null) {
            tag.putString("Aspect", aspect.getTag());
        }
        if (aspectFilter != null) {
            tag.putString("AspectFilter", aspectFilter.getTag());
        }
        tag.putShort("Amount", (short) amount);
        tag.putByte("Facing", (byte) facing);
        tag.putBoolean("Blocked", blocked);
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.readSyncNBT(tag, registries);
        aspect = Aspect.getAspect(tag.getString("Aspect"));
        aspectFilter = Aspect.getAspect(tag.getString("AspectFilter"));
        amount = tag.getShort("Amount");
        facing = tag.getByte("Facing");
        blocked = tag.getBoolean("Blocked");
        if (amount <= 0) {
            amount = 0;
            if (aspectFilter == null) {
                aspect = null;
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileJar tile) {
        if (++tile.tickCount % 5 == 0 && tile.amount < CAPACITY) {
            tile.fillJar();
        }
    }

    /**
     * Pull one essentia from the connectable transport above this jar.
     */
    protected void fillJar() {
        if (level == null || level.isClientSide) {
            return;
        }

        BlockEntity te = ThaumcraftApiHelper.getConnectableTile(level, worldPosition, Direction.UP);
        if (!(te instanceof IEssentiaTransport transport)) {
            return;
        }
        if (!transport.canOutputTo(Direction.DOWN)) {
            return;
        }

        Aspect toGet = null;
        if (aspectFilter != null) {
            toGet = aspectFilter;
        } else if (aspect != null && amount > 0) {
            toGet = aspect;
        } else if (transport.getEssentiaAmount(Direction.DOWN) > 0
                && transport.getSuctionAmount(Direction.DOWN) < getSuctionAmount(Direction.UP)
                && getSuctionAmount(Direction.UP) >= transport.getMinimumSuction()) {
            toGet = transport.getEssentiaType(Direction.DOWN);
        }

        if (toGet == null || !doesContainerAccept(toGet)) {
            return;
        }
        if (amount > 0 && aspect != null && toGet != aspect) {
            return;
        }
        if (transport.getSuctionAmount(Direction.DOWN) < getSuctionAmount(Direction.UP)) {
            int taken = transport.takeEssentia(toGet, 1, Direction.DOWN);
            if (taken > 0) {
                addToContainer(toGet, taken);
            }
        }
    }

    @Override
    public AspectList getAspects() {
        AspectList list = new AspectList();
        if (aspect != null && amount > 0) {
            list.add(aspect, amount);
        }
        return list;
    }

    @Override
    public void setAspects(AspectList aspects) {
        if (aspects != null && aspects.size() > 0) {
            Aspect[] sorted = aspects.getAspectsSortedByAmount();
            if (sorted.length > 0) {
                aspect = sorted[0];
                amount = aspects.getAmount(sorted[0]);
            }
        }
    }

    @Override
    public int addToContainer(Aspect tag, int amt) {
        if (amt == 0) {
            return amt;
        }
        if ((amount < CAPACITY && tag == aspect) || amount == 0) {
            aspect = tag;
            int added = Math.min(amt, CAPACITY - amount);
            amount += added;
            amt -= added;
            markDirtyAndSync();
        }
        return amt;
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amt) {
        if (amount >= amt && tag == aspect) {
            amount -= amt;
            if (amount <= 0) {
                amount = 0;
                if (aspectFilter == null) {
                    aspect = null;
                }
            }
            markDirtyAndSync();
            return true;
        }
        return false;
    }

    @Override
    public boolean takeFromContainer(AspectList list) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amt) {
        return amount >= amt && tag == aspect;
    }

    @Override
    public boolean doesContainerContain(AspectList list) {
        for (Aspect a : list.getAspects()) {
            if (amount > 0 && a == aspect) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return (tag == aspect) ? amount : 0;
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return tag != null && (aspectFilter == null || tag.equals(aspectFilter));
    }

    @Override
    public boolean isConnectable(Direction face) {
        return face == Direction.UP;
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face == Direction.UP;
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return face == Direction.UP;
    }

    @Override
    public void setSuction(Aspect aspect, int amount) {
    }

    @Override
    public int getMinimumSuction() {
        return (aspectFilter != null) ? 64 : 32;
    }

    @Override
    public Aspect getSuctionType(Direction face) {
        return (aspectFilter != null) ? aspectFilter : aspect;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        if (amount >= CAPACITY) {
            return 0;
        }
        return (aspectFilter != null) ? 64 : 32;
    }

    @Override
    public Aspect getEssentiaType(Direction face) {
        return aspect;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return amount;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, Direction face) {
        return (canOutputTo(face) && takeFromContainer(aspect, amount)) ? amount : 0;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, Direction face) {
        return canInputFrom(face) ? (amount - addToContainer(aspect, amount)) : 0;
    }

    @Override
    public boolean isBlocked() {
        return blocked;
    }

    public Aspect getAspect() {
        return aspect;
    }

    public int getAmount() {
        return amount;
    }

    public Aspect getAspectFilter() {
        return aspectFilter;
    }

    public void setAspectFilter(Aspect filter) {
        this.aspectFilter = filter;
        if (filter != null && amount == 0) {
            this.aspect = filter;
        }
        markDirtyAndSync();
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
        markDirtyAndSync();
    }

    public int getFacing() {
        return facing;
    }

    public void setFacing(int facing) {
        this.facing = facing;
        markDirtyAndSync();
    }

    /**
     * Empty the jar. If it has no label, also clear the stored aspect type.
     */
    public void dumpEssentia() {
        if (aspectFilter == null) {
            aspect = null;
        }
        amount = 0;
        markDirtyAndSync();
    }
}
