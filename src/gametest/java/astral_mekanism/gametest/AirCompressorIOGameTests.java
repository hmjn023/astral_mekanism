package astral_mekanism.gametest;

import astral_mekanism.block.blockentity.basemachine.BEAMEAirCompressor;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class AirCompressorIOGameTests {
    private static final BlockPos MACHINE = new BlockPos(4, 2, 4);

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void compressorOnlyEjectsAirThroughItsEnabledOutput(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ENCHANTED_AIR_COMPRESSOR.getBlock());
        BEAMEAirCompressor compressor = test.getBlockEntity(MACHINE);
        var component = compressor.getConfig();
        var config = component.getConfig(TransmissionType.CHEMICAL);
        var above = placeReceiver(test, Direction.UP);
        var beside = placeReceiver(test, RelativeSide.RIGHT.getDirection(compressor.getDirection()));
        config.setEjecting(false);
        var power = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, compressor.getBlockPos(), Direction.DOWN);
        test.assertTrue(power != null && power.receiveEnergy(Integer.MAX_VALUE, false) > 0,
                "The compressor rejected power");

        test.startSequence().thenWaitUntil(() -> test.assertFalse(compressor.gasTank.isEmpty(), "No compressed air produced"))
                .thenExecuteAfter(5, () -> {
                    test.assertTrue(above.getChemicalTank().isEmpty() && beside.getChemicalTank().isEmpty(),
                            "Compressed air was transferred with auto-ejection disabled");
                    config.setDataType(DataType.NONE, RelativeSide.TOP);
                    component.sideChanged(TransmissionType.CHEMICAL, RelativeSide.TOP);
                    config.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
                    component.sideChanged(TransmissionType.CHEMICAL, RelativeSide.RIGHT);
                    config.setEjecting(true);
                })
                .thenWaitUntil(() -> {
                    var output = beside.getChemicalTank().getStack();
                    test.assertTrue(output.is(compressor.COMPRESSED_AIR_STACK.getChemical()),
                            "The selected receiver did not get compressed air: " + output);
                    test.assertTrue(above.getChemicalTank().isEmpty(), "The disabled top face transferred air");
                }).thenSucceed();
    }

    private static TileEntityChemicalTank placeReceiver(GameTestHelper test, Direction side) {
        var pos = MACHINE.relative(side);
        test.setBlock(pos, MekanismBlocks.BASIC_CHEMICAL_TANK.get());
        TileEntityChemicalTank tank = test.getBlockEntity(pos);
        var face = RelativeSide.fromDirections(tank.getDirection(), side.getOpposite());
        var config = tank.getConfig().getConfig(TransmissionType.CHEMICAL);
        config.setDataType(DataType.INPUT, face);
        config.setEjecting(false);
        tank.getConfig().sideChanged(TransmissionType.CHEMICAL, face);
        return tank;
    }
}
