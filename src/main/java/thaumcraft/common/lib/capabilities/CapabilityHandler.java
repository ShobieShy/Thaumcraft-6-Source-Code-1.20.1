package thaumcraft.common.lib.capabilities;

import net.minecraft.core.Direction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.crafting.TileCrucible;
import thaumcraft.common.tiles.crafting.TileThaumatorium;
import thaumcraft.common.tiles.devices.TileVisGenerator;
import thaumcraft.common.tiles.devices.TileWaterJug;
import thaumcraft.common.tiles.essentia.TileSmelter;
import thaumcraft.init.ModBlockEntities;

/**
 * Registers item, fluid, and energy capabilities for Thaumcraft machines.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.MOD)
public class CapabilityHandler {

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.CRUCIBLE.get(),
                (TileCrucible be, Direction side) -> be.getFluidHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.WATER_JUG.get(),
                (TileWaterJug be, Direction side) -> be.getFluidHandler(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.VIS_GENERATOR.get(),
                (TileVisGenerator be, Direction side) -> be.getEnergyHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.SMELTER.get(),
                (TileSmelter be, Direction side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.THAUMATORIUM.get(),
                (TileThaumatorium be, Direction side) -> be.getItemHandler(side));

        Thaumcraft.LOGGER.info("Thaumcraft capabilities registered");
    }
}
