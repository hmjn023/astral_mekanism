package astral_mekanism.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedFissionReactor;
import astral_mekanism.block.blockentity.generator.BEAppliedGasBurningGenerator;
import astral_mekanism.registries.AMEMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class AppliedGeneratorGameTests {

    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fissionWaitsForWasteSpaceBeforeUsingFuel(GameTestHelper test) {
        BlockPos drivePosition = MACHINE.east();
        test.setBlock(MACHINE, AMEMachines.APPLIED_FISSION_REACTOR.getBlock());
        test.setBlock(drivePosition, AEBlocks.DRIVE.block());
        test.setBlock(drivePosition.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedFissionReactor reactor = test.getBlockEntity(MACHINE);
        DriveBlockEntity drive = test.getBlockEntity(drivePosition);
        var chemicalCell = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("appmek:chemical_storage_cell_1k"))
                .orElseThrow().getDefaultInstance();
        var source = IActionSource.empty();
        var fuel = reactor.getFuelkey();
        var waste = reactor.getWastekey();
        var wasteCell = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("megacells:radioactive_chemical_cell"))
                .orElseThrow().getDefaultInstance();
        ((ICellWorkbenchItem) wasteCell.getItem()).getConfigInventory(wasteCell).setStack(0, new GenericStack(waste, 1));
        drive.getInternalInventory().setItemDirect(0, chemicalCell);
        drive.getInternalInventory().setItemDirect(1, wasteCell);

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(reactor.getMainNode().isOnline(), "ME network is still booting"))
                .thenExecute(() -> {
                    var storage = reactor.getMeStorage();
                    test.assertValueEqual(storage.insert(fuel, 6L, Actionable.MODULATE, source), 6L, "Seed fuel");
                    long room = storage.insert(waste, Long.MAX_VALUE, Actionable.SIMULATE, source);
                    test.assertTrue(room > 4L, "Cell requires space for the test");
                    test.assertValueEqual(storage.insert(waste, room, Actionable.MODULATE, source), room,
                            "Fill the cell with waste");
                    reactor.receive(0, 4L);
                    reactor.receive(1, 7L);
                    reactor.receive(0, -1L);
                    test.assertValueEqual(reactor.getEfficiency(), 4L, "Invalid controls must leave the rate intact");
                })
                .thenExecuteAfter(5, () -> {
                    var storage = reactor.getMeStorage();
                    test.assertValueEqual(storage.extract(fuel, Long.MAX_VALUE, Actionable.SIMULATE, source), 6L,
                            "Full waste storage prevents fuel use");
                    test.assertValueEqual(storage.extract(waste, 4L, Actionable.MODULATE, source), 4L,
                            "Free room for one batch of waste");
                    test.assertValueEqual(storage.insert(waste, 4L, Actionable.SIMULATE, source), 4L,
                            "Waste output has room to accept the next batch");
                })
                .thenWaitUntil(() -> {
                    var storage = reactor.getMeStorage();
                    test.assertValueEqual(storage.extract(fuel, Long.MAX_VALUE, Actionable.SIMULATE, source), 2L,
                            "The reactor resumes fuel use when waste fits");
                    test.assertValueEqual(storage.insert(waste, 4L, Actionable.SIMULATE, source), 0L,
                            "The reactor produced exactly one batch of waste");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void gasBurnRateSurvivesSaveAndRejectsInvalidSettings(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.APPLIED_GAS_BURNING_GENERATOR.getBlock());
        BEAppliedGasBurningGenerator generator = test.getBlockEntity(MACHINE);
        generator.receive(0, 120L);
        generator.receive(1, 50L);
        generator.receive(0, -1L);
        test.assertValueEqual(generator.getEfficiency(), 120L, "Invalid settings leave the selected rate intact");

        var registries = test.getLevel().registryAccess();
        var saved = generator.saveWithoutMetadata(registries);
        generator.receive(0, 0L);
        generator.loadWithComponents(saved, registries);
        test.assertValueEqual(generator.getEfficiency(), 120L, "The selected burn rate survives reloading");
        saved.putLong("efficiency", -20L);
        generator.loadWithComponents(saved, registries);
        test.assertValueEqual(generator.getEfficiency(), 0L, "An invalid legacy rate loads as stopped");
        test.succeed();
    }
}
