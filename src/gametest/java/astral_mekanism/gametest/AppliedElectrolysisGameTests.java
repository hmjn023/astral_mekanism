package astral_mekanism.gametest;

import appeng.api.networking.GridHelper;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedElectrolyticSeparator;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyConversionHelper;
import mekanism.api.math.MathUtils;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.util.ChemicalUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class AppliedElectrolysisGameTests {

    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos DRIVE = MACHINE.east();

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void electrolysisKeepsBothOutputsWhenChemicalCellIsFull(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.APPLIED_ELECTROLYTIC_SEPARATOR.getBlock());
        test.setBlock(DRIVE, AEBlocks.DRIVE.block());
        test.setBlock(DRIVE.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedElectrolyticSeparator machine = test.getBlockEntity(MACHINE);
        DriveBlockEntity drive = test.getBlockEntity(DRIVE);
        test.assertTrue(GridHelper.getNodeHost(test.getLevel(), test.absolutePos(MACHINE)) == machine,
                "Applied machine exposes its AE2 network host capability");
        drive.getInternalInventory().setItemDirect(0, cell("appmek", "chemical_storage_cell_1k"));
        drive.getInternalInventory().setItemDirect(1, AEItems.FLUID_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(2, cell("appflux", "fe_1k_cell"));

        var hydrogen = MekanismKey.of(MekanismChemicals.HYDROGEN.asStack(1));
        var oxygen = MekanismKey.of(MekanismChemicals.OXYGEN.asStack(1));
        var water = AEFluidKey.of(Fluids.WATER);
        var source = IActionSource.empty();
        long energyPerOperation = Math.max(1, IEnergyConversionHelper.INSTANCE.feConversion()
                .convertTo(MathUtils.multiplyClamped(ChemicalUtil.hydrogenEnergyDensity(), 2)));

        var sequence = test.startSequence();
        sequence.thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isOnline(), "ME network is still booting"))
                .thenExecute(() -> {
                    MEStorage storage = machine.getMeStorage();
                    test.assertValueEqual(storage.insert(hydrogen, 1, Actionable.MODULATE, source), 1L,
                            "Seed hydrogen");
                    test.assertValueEqual(storage.insert(oxygen, 1, Actionable.MODULATE, source), 1L,
                            "Seed oxygen");
                    long room = storage.insert(hydrogen, Long.MAX_VALUE, Actionable.SIMULATE, source);
                    test.assertTrue(room > 2L, "Chemical cell must have room for fixture");
                    test.assertValueEqual(storage.insert(hydrogen, room - 2L, Actionable.MODULATE, source), room - 2L,
                            "Fill all but two chemical units");
                    test.assertValueEqual(storage.insert(oxygen, Long.MAX_VALUE, Actionable.SIMULATE, source), 2L,
                            "Both product types share the last two units");
                    test.assertValueEqual(storage.insert(water, 4L, Actionable.MODULATE, source), 4L,
                            "Provide enough water for two operations");
                    test.assertValueEqual(storage.insert(machine.feKey, energyPerOperation * 2L, Actionable.MODULATE,
                            source), energyPerOperation * 2L, "Charge both operations");
                    ItemStack card = AMEItems.FLUID_INFORMATION_CARD.get().getDefaultInstance();
                    AMEItems.FLUID_INFORMATION_CARD.get().getConfigInventory(card)
                            .setStack(0, new GenericStack(water, 1));
                    test.assertTrue(machine.getInventorySlots(null).getFirst()
                            .insertItem(card, Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Insert water card");
                })
                .thenWaitUntil(() -> {
                    MEStorage storage = machine.getMeStorage();
                    test.assertValueEqual(amount(storage, water, source), 2L, "First operation consumed its water");
                    test.assertValueEqual(amount(storage, machine.feKey, source), energyPerOperation,
                            "First operation consumed its FE");
                    test.assertValueEqual(storage.insert(hydrogen, 1L, Actionable.SIMULATE, source), 0L,
                            "Hydrogen filled the rest of the chemical cell");
                })
                .thenExecuteAfter(5, () -> {
                    MEStorage storage = machine.getMeStorage();
                    test.assertValueEqual(amount(storage, water, source), 2L,
                            "Full cell must not consume any more water");
                    test.assertValueEqual(amount(storage, machine.feKey, source), energyPerOperation,
                            "Full cell must not consume any more FE");

                    var registries = test.getLevel().registryAccess();
                    var saved = machine.saveWithoutMetadata(registries);
                    test.setBlock(MACHINE, Blocks.AIR);
                    test.setBlock(MACHINE, AMEMachines.APPLIED_ELECTROLYTIC_SEPARATOR.getBlock());
                    test.<BEAppliedElectrolyticSeparator>getBlockEntity(MACHINE).loadWithComponents(saved, registries);
                })
                .thenWaitUntil(() -> test.assertTrue(
                        test.<BEAppliedElectrolyticSeparator>getBlockEntity(MACHINE).getMainNode().isOnline(),
                        "Reloaded machine is still reconnecting"))
                .thenExecute(() -> {
                    BEAppliedElectrolyticSeparator restored = test.getBlockEntity(MACHINE);
                    MEStorage storage = restored.getMeStorage();
                    test.assertValueEqual(amount(storage, oxygen, source), 1L, "Only seed oxygen fits before draining");
                    test.assertValueEqual(storage.extract(hydrogen, 1L, Actionable.MODULATE, source), 1L,
                            "Free exactly one chemical unit");
                })
                .thenWaitUntil(() -> {
                    BEAppliedElectrolyticSeparator restored = test.getBlockEntity(MACHINE);
                    MEStorage storage = restored.getMeStorage();
                    test.assertValueEqual(amount(storage, oxygen, source), 2L,
                            "Pending oxygen reaches the ME cell after reload and backpressure clears");
                    test.assertValueEqual(amount(storage, water, source), 2L, "Flushing uses no further water");
                    test.assertValueEqual(amount(storage, restored.feKey, source), energyPerOperation,
                            "Flushing uses no further FE");
                })
                .thenSucceed();
    }

    private static ItemStack cell(String namespace, String path) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path))
                .orElseThrow().getDefaultInstance();
    }

    private static long amount(MEStorage storage, AEKey key, IActionSource source) {
        return storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
    }
}
