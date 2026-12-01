package astral_mekanism.gametest;

import astral_mekanism.block.blockentity.basemachine.BEAbstractFluidInfuser;
import astral_mekanism.block.blockentity.basemachine.BEAMEChemicalInfuser;
import astral_mekanism.block.blockentity.basemachine.BEAMEElectrolyticSeparator;
import astral_mekanism.enumexpansion.AMEDataType;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.TileEntityFluidTank;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.transmitter.TileEntityMechanicalPipe;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class FluidChemicalIOGameTests {
    private static final BlockPos MACHINE = new BlockPos(4, 1, 4);

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void fluidInfuserTransfersOnlyThroughConfiguredPipes(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ASTRAL_FLUID_INFUSER.getBlock());
        BEAbstractFluidInfuser machine = test.getBlockEntity(MACHINE);
        var config = machine.getConfig().getConfig(TransmissionType.FLUID);
        resetSides(config);
        config.setDataType(DataType.INPUT_1, RelativeSide.FRONT);
        config.setDataType(DataType.INPUT_2, RelativeSide.BACK);
        config.setDataType(DataType.OUTPUT, RelativeSide.TOP);
        config.setEjecting(false);

        Direction waterSide = machine.getDirection();
        Direction lavaSide = waterSide.getOpposite();
        var waterPort = fluids(test, machine, waterSide);
        var lavaPort = fluids(test, machine, lavaSide);
        var outputPort = fluids(test, machine, Direction.UP);
        test.assertTrue(waterPort != null && waterPort.getTanks() == 1
                && lavaPort != null && lavaPort.getTanks() == 1
                && outputPort != null && outputPort.getTanks() == 1, "Each configured face must expose one tank");
        test.assertTrue(fluids(test, machine, Direction.DOWN) == null, "Disabled fluid face exposed a capability");
        test.assertValueEqual(outputPort.fill(new FluidStack(Fluids.WATER, 10), FluidAction.SIMULATE), 0,
                "Output-only fluid face accepted input");

        var waterSource = connectFluidTank(test, waterSide, true);
        var lavaSource = connectFluidTank(test, lavaSide, true);
        var destination = connectFluidTank(test, Direction.UP, false);
        waterSource.fluidTank.setStack(new FluidStack(Fluids.WATER, 20));
        lavaSource.fluidTank.setStack(new FluidStack(Fluids.LAVA, 1_000));

        var moltenObsidian = BuiltInRegistries.FLUID
                .getOptional(ResourceLocation.parse("evolvedmekanism:molten_obsidian")).orElseThrow();
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(waterSource.fluidTank.isEmpty() && lavaSource.fluidTank.isEmpty(),
                    "Source tanks did not feed the input pipes");
            test.assertTrue(waterPort.getFluidInTank(0).is(Fluids.WATER)
                    && waterPort.getFluidInTank(0).getAmount() == 20, "Front pipe did not fill fluid input 1");
            test.assertTrue(lavaPort.getFluidInTank(0).is(Fluids.LAVA)
                    && lavaPort.getFluidInTank(0).getAmount() == 1_000, "Back pipe did not fill fluid input 2");
            test.assertTrue(waterPort.drain(1, FluidAction.SIMULATE).isEmpty(), "Input-only fluid face allowed draining");
        }).thenExecute(() -> charge(test, machine)).thenWaitUntil(() -> {
            var result = outputPort.drain(810, FluidAction.SIMULATE);
            test.assertTrue(result.is(moltenObsidian) && result.getAmount() == 810,
                    "Expected output to stay in its tank while automatic ejection is disabled, got " + result
                            + "; stored product: " + machine.getOutputTank().getFluid()
                            + "; destination: " + destination.fluidTank.getFluid()
                            + "; inputs: " + waterPort.getFluidInTank(0) + " and " + lavaPort.getFluidInTank(0)
                            + "; energy: " + machine.getEnergyContainer().getEnergy());
            test.assertTrue(destination.fluidTank.isEmpty(), "Disabled automatic ejection filled the destination");
        }).thenExecute(() -> {
            config.setDataType(AMEDataType.INPUT1_OUTPUT, RelativeSide.TOP);
            machine.getConfig().sideChanged(TransmissionType.FLUID, RelativeSide.TOP);
            var shared = fluids(test, machine, Direction.UP);
            test.assertTrue(shared != null && shared.getTanks() == 2,
                    "The combined input 1 / output face must expose exactly those two tanks");
            test.assertTrue(shared.drain(new FluidStack(Fluids.WATER, 1), FluidAction.SIMULATE).isEmpty(),
                    "The combined face allowed draining from fluid input 1");
            config.setEjecting(true);
        }).thenWaitUntil(() -> {
            var result = destination.fluidTank.getFluid();
            test.assertTrue(result.is(moltenObsidian) && result.getAmount() == 810,
                    "Configured output pipe did not receive the exact product");
            test.assertTrue(machine.getOutputTank().isEmpty(), "Fluid output tank did not eject");
            test.assertValueEqual(machine.getInputTankA().getFluidAmount(), 10,
                    "Automatic ejection must leave the remaining input in its tank");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void chemicalInfuserPullsInputsIntoTheirConfiguredTanks(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ENCHANTED_CHEMICAL_INFUSER.getBlock());
        BEAMEChemicalInfuser machine = test.getBlockEntity(MACHINE);
        var config = machine.getConfig().getConfig(TransmissionType.CHEMICAL);
        resetSides(config);
        config.setDataType(DataType.INPUT_1, RelativeSide.RIGHT);
        config.setDataType(DataType.INPUT_2, RelativeSide.LEFT);
        config.setDataType(DataType.OUTPUT, RelativeSide.BACK);
        config.setEjecting(true);

        Direction hydrogenSide = RelativeSide.RIGHT.getDirection(machine.getDirection());
        Direction chlorineSide = hydrogenSide.getOpposite();
        Direction outputSide = machine.getDirection().getOpposite();
        var hydrogenPort = chemicals(test, machine, hydrogenSide);
        var chlorinePort = chemicals(test, machine, chlorineSide);
        var outputPort = chemicals(test, machine, outputSide);
        test.assertTrue(hydrogenPort != null && hydrogenPort.getChemicalTanks() == 1
                && chlorinePort != null && chlorinePort.getChemicalTanks() == 1
                && outputPort != null && outputPort.getChemicalTanks() == 1,
                "Configured chemical faces must expose distinguishable, single tanks");
        test.assertTrue(chemicals(test, machine, Direction.UP) == null, "Disabled chemical face exposed a capability");
        assertChemical(test, outputPort.insertChemical(MekanismChemicals.HYDROGEN.asStack(3), Action.SIMULATE),
                MekanismChemicals.HYDROGEN.asStack(3), "Chemical output face must refuse insertion");

        var hydrogenSource = connectChemicalTank(test, hydrogenSide, true);
        var chlorineSource = connectChemicalTank(test, chlorineSide, true);
        var destination = connectChemicalTank(test, outputSide, false);
        hydrogenSource.getChemicalTank().setStack(MekanismChemicals.HYDROGEN.asStack(3));
        chlorineSource.getChemicalTank().setStack(MekanismChemicals.CHLORINE.asStack(3));

        test.startSequence().thenWaitUntil(() -> {
            assertChemical(test, hydrogenPort.getChemicalInTank(0), MekanismChemicals.HYDROGEN.asStack(3),
                    "Hydrogen input 1 through the moved side");
            assertChemical(test, chlorinePort.getChemicalInTank(0), MekanismChemicals.CHLORINE.asStack(3),
                    "Chlorine input 2 through the moved side");
            test.assertTrue(hydrogenPort.extractChemical(1, Action.SIMULATE).isEmpty(),
                    "Chemical input face allowed extraction");
        }).thenExecute(() -> charge(test, machine)).thenWaitUntil(() -> {
            assertChemical(test, destination.getChemicalTank().getStack(), MekanismChemicals.HYDROGEN_CHLORIDE.asStack(3),
                    "Chemical product delivered through a tube; stored product: " + outputPort.getChemicalInTank(0)
                            + "; inputs: " + hydrogenPort.getChemicalInTank(0) + " and " + chlorinePort.getChemicalInTank(0)
                            + "; energy: " + machine.getEnergyContainer().getEnergy());
            test.assertTrue(hydrogenSource.getChemicalTank().isEmpty() && chlorineSource.getChemicalTank().isEmpty(),
                    "Source tanks were not drained into the configured inputs");
            test.assertTrue(hydrogenPort.getChemicalInTank(0).isEmpty() && chlorinePort.getChemicalInTank(0).isEmpty(),
                    "The machine did not consume both chemical inputs");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void chemicalInfuserResumesAfterOutputEjects(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ENCHANTED_CHEMICAL_INFUSER.getBlock());
        BEAMEChemicalInfuser machine = test.getBlockEntity(MACHINE);
        var config = machine.getConfig().getConfig(TransmissionType.CHEMICAL);
        config.setEjecting(false);
        Direction facing = machine.getDirection();
        var first = chemicals(test, machine, RelativeSide.LEFT.getDirection(facing));
        var second = chemicals(test, machine, RelativeSide.RIGHT.getDirection(facing));
        var output = machine.getChemicalTanks(null).get(2);
        var destination = connectChemicalTank(test, facing, false).getChemicalTank();

        // A previous recipe left a different product occupying the only output tank.
        var previousOutput = MekanismChemicals.SULFURIC_ACID.asStack(5);
        output.setStack(previousOutput);
        test.assertTrue(first.insertChemical(MekanismChemicals.HYDROGEN.asStack(3), Action.EXECUTE).isEmpty(),
                "Hydrogen must fit in its input tank");
        test.assertTrue(second.insertChemical(MekanismChemicals.CHLORINE.asStack(3), Action.EXECUTE).isEmpty(),
                "Chlorine must fit in its input tank");
        charge(test, machine);
        long startingEnergy = machine.getEnergyContainer().getEnergy();

        test.startSequence().thenExecuteAfter(5, () -> {
            assertChemical(test, output.getStack(), previousOutput, "Previous product must block the new recipe");
            test.assertValueEqual(machine.getEnergyContainer().getEnergy(), startingEnergy,
                    "A blocked output must not consume energy");
            test.assertValueEqual(first.getChemicalInTank(0).getAmount(), 3L, "Blocked recipe must retain its input");
            config.setEjecting(true);
        }).thenWaitUntil(() -> assertChemical(test, destination.getStack(), previousOutput,
                "The output pipe must clear the old product")).thenExecute(destination::setEmpty)
                .thenWaitUntil(() -> {
                    assertChemical(test, destination.getStack(), MekanismChemicals.HYDROGEN_CHLORIDE.asStack(3),
                            "A blocked recipe must wake up and send its product when the output tank clears");
                    test.assertTrue(first.getChemicalInTank(0).isEmpty() && second.getChemicalInTank(0).isEmpty(),
                            "Both inputs must be consumed after resuming");
                }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void electrolyticSeparatorEjectsItsTwoProductsSeparately(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ASTRAL_ELECTROLYTIC_SEPARATOR.getBlock());
        BEAMEElectrolyticSeparator machine = test.getBlockEntity(MACHINE);
        var config = machine.getConfig().getConfig(TransmissionType.CHEMICAL);
        resetSides(config);
        config.setDataType(DataType.OUTPUT_1, RelativeSide.FRONT);
        config.setDataType(DataType.OUTPUT_2, RelativeSide.BACK);
        config.setEjecting(false);
        Direction firstSide = machine.getDirection();
        Direction secondSide = firstSide.getOpposite();
        var firstPort = chemicals(test, machine, firstSide);
        var secondPort = chemicals(test, machine, secondSide);
        test.assertTrue(firstPort != null && firstPort.getChemicalTanks() == 1
                && secondPort != null && secondPort.getChemicalTanks() == 1,
                "Electrolytic Separator must expose only one output tank per configured face");
        test.assertTrue(chemicals(test, machine, RelativeSide.LEFT.getDirection(firstSide)) == null
                && chemicals(test, machine, RelativeSide.RIGHT.getDirection(firstSide)) == null,
                "Moving the output assignments must disable the original faces");
        var firstDestination = connectChemicalTank(test, firstSide, false);
        var secondDestination = connectChemicalTank(test, secondSide, false);

        var water = fluids(test, machine, Direction.UP);
        test.assertTrue(water != null, "Separator has no accessible water input");
        test.assertValueEqual(water.fill(new FluidStack(Fluids.WATER, 2), FluidAction.EXECUTE), 2, "Water input");
        charge(test, machine);
        test.startSequence().thenWaitUntil(() -> {
            assertChemical(test, firstPort.extractChemical(2, Action.SIMULATE), MekanismChemicals.HYDROGEN.asStack(2),
                    "Hydrogen stays in output 1 with ejection disabled");
            assertChemical(test, secondPort.extractChemical(2, Action.SIMULATE), MekanismChemicals.OXYGEN.asStack(1),
                    "Oxygen stays in output 2 with ejection disabled");
            test.assertTrue(firstDestination.getChemicalTank().isEmpty() && secondDestination.getChemicalTank().isEmpty(),
                    "Disabled ejection transferred chemical to a destination");
        }).thenExecute(() -> config.setEjecting(true)).thenWaitUntil(() -> {
            assertChemical(test, firstDestination.getChemicalTank().getStack(), MekanismChemicals.HYDROGEN.asStack(2),
                    "First tube received only hydrogen");
            assertChemical(test, secondDestination.getChemicalTank().getStack(), MekanismChemicals.OXYGEN.asStack(1),
                    "Second tube received only oxygen");
            test.assertTrue(firstPort.getChemicalInTank(0).isEmpty() && secondPort.getChemicalInTank(0).isEmpty(),
                    "Separator did not eject both outputs");
        }).thenSucceed();
    }

    private static void resetSides(ConfigInfo config) {
        for (RelativeSide side : RelativeSide.values()) {
            config.setDataType(DataType.NONE, side);
        }
    }

    private static TileEntityFluidTank connectFluidTank(GameTestHelper test, Direction side, boolean source) {
        var pipePosition = MACHINE.relative(side);
        var tankPosition = pipePosition.relative(side);
        test.setBlock(tankPosition, MekanismBlocks.BASIC_FLUID_TANK.get());
        test.setBlock(pipePosition, MekanismBlocks.BASIC_MECHANICAL_PIPE.get());
        if (source) {
            test.<TileEntityMechanicalPipe>getBlockEntity(pipePosition).getTransmitter()
                    .setConnectionTypeRaw(side, ConnectionType.PULL);
        }
        return test.getBlockEntity(tankPosition);
    }

    private static TileEntityChemicalTank connectChemicalTank(GameTestHelper test, Direction side, boolean source) {
        var tubePosition = MACHINE.relative(side);
        var tankPosition = tubePosition.relative(side);
        test.setBlock(tankPosition, MekanismBlocks.BASIC_CHEMICAL_TANK.get());
        test.setBlock(tubePosition, MekanismBlocks.BASIC_PRESSURIZED_TUBE.get());
        TileEntityChemicalTank tank = test.getBlockEntity(tankPosition);
        var inputSide = RelativeSide.fromDirections(tank.getDirection(), side.getOpposite());
        var config = tank.getConfig().getConfig(TransmissionType.CHEMICAL);
        config.setEjecting(false);
        config.setDataType(source ? DataType.OUTPUT : DataType.INPUT, inputSide);
        if (source) {
            test.<TileEntityPressurizedTube>getBlockEntity(tubePosition).getTransmitter()
                    .setConnectionTypeRaw(side, ConnectionType.PULL);
        }
        return tank;
    }

    private static IFluidHandler fluids(GameTestHelper test, TileEntityMekanism machine, Direction side) {
        return test.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, machine.getBlockPos(), side);
    }

    private static IChemicalHandler chemicals(GameTestHelper test, TileEntityMekanism machine, Direction side) {
        return test.getLevel().getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(),
                machine.getBlockPos(), side);
    }

    private static void charge(GameTestHelper test, TileEntityMekanism machine) {
        var storage = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, machine.getBlockPos(), Direction.DOWN);
        test.assertTrue(storage != null && storage.receiveEnergy(Integer.MAX_VALUE, false) > 0,
                "Machine rejected its power supply");
    }

    private static void assertChemical(GameTestHelper test, ChemicalStack actual, ChemicalStack expected, String message) {
        test.assertTrue(ChemicalStack.isSameChemical(actual, expected) && actual.getAmount() == expected.getAmount(),
                message + " (expected " + expected + ", got " + actual + ")");
    }
}
