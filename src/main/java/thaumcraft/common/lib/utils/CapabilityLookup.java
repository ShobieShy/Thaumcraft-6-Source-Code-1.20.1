package thaumcraft.common.lib.utils;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import javax.annotation.Nullable;

public final class CapabilityLookup {
    private CapabilityLookup() {
    }

    @Nullable
    public static IItemHandler itemHandler(BlockEntity be, @Nullable Direction side) {
        if (be == null || be.getLevel() == null) {
            return null;
        }
        return be.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), be.getBlockState(), be, side);
    }

    @Nullable
    public static IFluidHandler fluidHandler(BlockEntity be, @Nullable Direction side) {
        if (be == null || be.getLevel() == null) {
            return null;
        }
        return be.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), be.getBlockState(), be, side);
    }

    @Nullable
    public static IEnergyStorage energyHandler(BlockEntity be, @Nullable Direction side) {
        if (be == null || be.getLevel() == null) {
            return null;
        }
        return be.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, be.getBlockPos(), be.getBlockState(), be, side);
    }
}
