package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import astral_mekanism.AMEConstants;
import astral_mekanism.AstralMekanism;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.EnergySlotInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.component.config.slot.HeatSlotInfo;
import mekanism.common.tile.component.config.slot.ISlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(AMEConstants.MODID)
public final class AllMachineSideConfigurationGameTests {
    private static final int ROW_SIZE = 4;
    private static final int MACHINES_PER_TEST = ROW_SIZE * ROW_SIZE;

    @GameTestGenerator
    public static Collection<TestFunction> everyMachineExposesConfiguredPorts() {
        var machines = List.copyOf(AMEMachines.MACHINES.getAllMachines());
        var tests = new ArrayList<TestFunction>();
        for (int start = 0; start < machines.size(); start += MACHINES_PER_TEST) {
            int group = start / MACHINES_PER_TEST + 1;
            var batch = machines.subList(start, Math.min(start + MACHINES_PER_TEST, machines.size()));
            tests.add(new TestFunction("machine_io", "allmachinesideconfigurationgametests.ports_" + group,
                    AMEConstants.MODID + ":empty", 40, 0L, true, test -> verifyMachines(test, batch, Integer.toString(group))));
        }
        return tests;
    }

    public static void verifyMachines(GameTestHelper test, List<MachineRegistryObject<?, ?, ?, ?>> machines, String group) {
        int configurable = 0;
        int routedPorts = 0;
        for (int index = 0; index < machines.size(); index++) {
            var machine = machines.get(index);
            var pos = new BlockPos(1 + 2 * (index % ROW_SIZE), 2, 1 + 2 * (index / ROW_SIZE));
            var rotation = Rotation.values()[index % Rotation.values().length];
            test.setBlock(pos, machine.getBlock().defaultBlockState().rotate(rotation));
            TileEntityMekanism tile = test.getBlockEntity(pos);
            test.assertTrue(tile != null, "No block entity for " + machine.getId());
            if (tile instanceof ISideConfiguration configurableTile && configurableTile.getConfig() != null) {
                configurable++;
                routedPorts += verifyModes(test, machine.getId(), tile, configurableTile);
            }
        }
        AstralMekanism.LOGGER.info("Machine I/O group {} verified {} port settings across {} configurable machines ({} registered)",
                group, routedPorts, configurable, machines.size());
        test.succeed();
    }

    private static int verifyModes(GameTestHelper test, ResourceLocation id, TileEntityMekanism tile,
            ISideConfiguration configurable) {
        int verified = 0;
        var component = configurable.getConfig();
        for (var transmission : component.getTransmissions()) {
            var config = component.getConfig(transmission);
            for (RelativeSide side : RelativeSide.values()) {
                var direction = side.getDirection(tile.getDirection());
                var original = config.getDataType(side);
                var label = id + " " + transmission + " " + side + " (" + direction + ")";
                assertPort(test, tile, direction, transmission, config.getSlotInfo(side), label + " default");
                verified++;
                if (!config.isSideEnabled(side)) {
                    continue;
                }
                for (var dataType : config.getSupportedDataTypes()) {
                    if (config.setDataType(dataType, side)) {
                        component.sideChanged(transmission, side);
                        assertPort(test, tile, direction, transmission, config.getSlotInfo(dataType), label + " " + dataType);
                        verified++;
                    }
                }
                if (config.setDataType(original, side)) {
                    component.sideChanged(transmission, side);
                }
            }
        }
        return verified;
    }

    private static void assertPort(GameTestHelper test, TileEntityMekanism tile, Direction direction,
            TransmissionType transmission, ISlotInfo info, String label) {
        var level = test.getLevel();
        var pos = tile.getBlockPos();
        boolean enabled = info != null && info.isEnabled();
        switch (transmission) {
            case ITEM -> {
                var slots = enabled && info instanceof InventorySlotInfo item ? item.getSlots() : List.of();
                test.assertValueEqual(tile.getInventorySlots(direction), slots, label + " item slot mapping");
                var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, direction);
                test.assertValueEqual(handler == null ? 0 : handler.getSlots(), slots.size(), label + " item capability");
            }
            case FLUID -> {
                var tanks = enabled && info instanceof FluidSlotInfo fluid ? fluid.getTanks() : List.of();
                test.assertValueEqual(tile.getFluidTanks(direction), tanks, label + " fluid tank mapping");
                var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, direction);
                test.assertValueEqual(handler == null ? 0 : handler.getTanks(), tanks.size(), label + " fluid capability");
            }
            case CHEMICAL -> {
                var tanks = enabled && info instanceof ChemicalSlotInfo chemical ? chemical.getTanks() : List.of();
                test.assertValueEqual(tile.getChemicalTanks(direction), tanks, label + " chemical tank mapping");
                var handler = level.getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(), pos, direction);
                test.assertValueEqual(handler == null ? 0 : handler.getChemicalTanks(), tanks.size(), label + " chemical capability");
            }
            case ENERGY -> {
                var containers = enabled && info instanceof EnergySlotInfo energy ? energy.getContainers() : List.of();
                test.assertValueEqual(tile.getEnergyContainers(direction), containers, label + " energy container mapping");
                var handler = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, direction);
                test.assertValueEqual(handler != null, !containers.isEmpty(), label + " energy capability");
            }
            case HEAT -> {
                var capacitors = enabled && info instanceof HeatSlotInfo heat ? heat.getHeatCapacitors() : List.of();
                var handler = level.getCapability(mekanism.common.capabilities.Capabilities.HEAT, pos, direction);
                test.assertValueEqual(handler == null ? 0 : handler.getHeatCapacitorCount(), capacitors.size(),
                        label + " heat capability");
            }
            default -> {
            }
        }
    }
}
