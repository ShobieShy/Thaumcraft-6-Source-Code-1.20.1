package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/**
 * Essentia centrifuge. Pulls a compound aspect from below, processes it, and
 * outputs one randomly chosen component upward.
 */
public class TileCentrifuge extends TileThaumcraft implements IAspectContainer, IEssentiaTransport {

    public Aspect aspectOut;
    public Aspect aspectIn;
    int count;
    int process;
    float rotationSpeed;
    public float rotation;

    // Renderer compatibility
    public float spin = 0;
    public float spinLast = 0;

    public TileCentrifuge(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public TileCentrifuge(BlockPos pos, BlockState state) {
        this(ModBlockEntities.CENTRIFUGE.get(), pos, state);
    }

    @Override
    protected void writeSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeSyncNBT(tag, registries);
        if (aspectIn != null) {
            tag.putString("aspectIn", aspectIn.getTag());
        }
        if (aspectOut != null) {
            tag.putString("aspectOut", aspectOut.getTag());
        }
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.readSyncNBT(tag, registries);
        aspectIn = Aspect.getAspect(tag.getString("aspectIn"));
        aspectOut = Aspect.getAspect(tag.getString("aspectOut"));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileCentrifuge tile) {
        if (!tile.gettingPower()) {
            if (tile.aspectOut == null && tile.aspectIn == null && ++tile.count % 5 == 0) {
                tile.drawEssentia();
            }
            if (tile.process > 0) {
                tile.process--;
            }
            if (tile.aspectOut == null && tile.aspectIn != null && tile.process == 0) {
                tile.processEssentia();
            }
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileCentrifuge tile) {
        tile.spinLast = tile.spin;
        if (tile.aspectIn != null && !tile.gettingPower() && tile.rotationSpeed < 20.0f) {
            tile.rotationSpeed += 2.0f;
        }
        if ((tile.aspectIn == null || tile.gettingPower()) && tile.rotationSpeed > 0.0f) {
            tile.rotationSpeed -= 0.5f;
        }
        int previous = (int) tile.rotation;
        tile.rotation += tile.rotationSpeed;
        tile.spin = tile.rotation;
        if (tile.rotation % 180.0f <= 20.0f && previous % 180 >= 160 && tile.rotationSpeed > 0.0f) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    ModSounds.PUMP.get(), SoundSource.BLOCKS, 1.0f, 1.0f, false);
        }
    }

    void processEssentia() {
        if (aspectIn == null || level == null) {
            return;
        }
        Aspect[] comps = aspectIn.getComponents();
        if (comps == null || comps.length < 2) {
            aspectIn = null;
            markDirtyAndSync();
            return;
        }
        aspectOut = comps[level.random.nextInt(2)];
        aspectIn = null;
        markDirtyAndSync();
    }

    void drawEssentia() {
        if (level == null) {
            return;
        }
        BlockEntity te = ThaumcraftApiHelper.getConnectableTile(level, worldPosition, Direction.DOWN);
        if (!(te instanceof IEssentiaTransport transport)) {
            return;
        }
        if (!transport.canOutputTo(Direction.UP)) {
            return;
        }
        Aspect ta = null;
        if (transport.getEssentiaAmount(Direction.UP) > 0
                && transport.getSuctionAmount(Direction.UP) < getSuctionAmount(Direction.DOWN)
                && getSuctionAmount(Direction.DOWN) >= transport.getMinimumSuction()) {
            ta = transport.getEssentiaType(Direction.UP);
        }
        if (ta != null && !ta.isPrimal()
                && transport.getSuctionAmount(Direction.UP) < getSuctionAmount(Direction.DOWN)
                && transport.takeEssentia(ta, 1, Direction.UP) == 1) {
            aspectIn = ta;
            process = 39;
            markDirtyAndSync();
        }
    }

    public boolean gettingPower() {
        return level != null && level.hasNeighborSignal(worldPosition);
    }

    @Override
    public AspectList getAspects() {
        AspectList list = new AspectList();
        if (aspectOut != null) {
            list.add(aspectOut, 1);
        }
        return list;
    }

    @Override
    public void setAspects(AspectList aspects) {
    }

    @Override
    public int addToContainer(Aspect tag, int amt) {
        if (amt > 0 && aspectOut == null) {
            aspectOut = tag;
            markDirtyAndSync();
            amt--;
        }
        return amt;
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amt) {
        if (aspectOut != null && tag == aspectOut) {
            aspectOut = null;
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
        return amt == 1 && tag == aspectOut;
    }

    @Override
    public boolean doesContainerContain(AspectList list) {
        for (Aspect tt : list.getAspects()) {
            if (tt == aspectOut) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return (tag == aspectOut) ? 1 : 0;
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    @Override
    public boolean isConnectable(Direction face) {
        return face == Direction.UP || face == Direction.DOWN;
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face == Direction.DOWN;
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
        return 0;
    }

    @Override
    public Aspect getSuctionType(Direction face) {
        return null;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return (face == Direction.DOWN) ? (gettingPower() ? 0 : ((aspectIn == null) ? 128 : 64)) : 0;
    }

    @Override
    public Aspect getEssentiaType(Direction face) {
        return aspectOut;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return (aspectOut != null) ? 1 : 0;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, Direction face) {
        return (canOutputTo(face) && takeFromContainer(aspect, amount)) ? amount : 0;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, Direction face) {
        if (canInputFrom(face) && aspectIn == null && aspect != null && !aspect.isPrimal()) {
            aspectIn = aspect;
            process = 39;
            markDirtyAndSync();
            return 1;
        }
        return 0;
    }

    public Aspect getAspect() {
        return aspectIn != null ? aspectIn : aspectOut;
    }

    public int getAmount() {
        return (aspectIn != null || aspectOut != null) ? 1 : 0;
    }

    public float getProgress() {
        return process > 0 ? 1.0f - (process / 39.0f) : 0.0f;
    }
}
