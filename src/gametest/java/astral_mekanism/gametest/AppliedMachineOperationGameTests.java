package astral_mekanism.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedNaquadahReactor;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedTEP;
import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedEnergizedMachine;
import astral_mekanism.block.blockentity.base.BENetworkMekanismMachine;
import astral_mekanism.block.blockentity.generator.BEAppliedGasBurningGenerator;
import astral_mekanism.item.recipecard.AbstractCardItem;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyConversionHelper;
import mekanism.api.math.MathUtils;
import mekanism.common.config.MekanismConfig;
import mekanism.common.registries.MekanismChemicals;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class AppliedMachineOperationGameTests {

    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos DRIVE = MACHINE.east();
    private static final IActionSource SOURCE = IActionSource.empty();
    private static final long RECIPE_FE_RESERVE = 100_000;

    @GameTest(template = "empty")
    public static void appliedChargerChargesAntimatter(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_CHARGER.getBlock()), AMEItems.ITEM_INFORMATION_CARD.get(),
                AEItemKey.of(AMEItems.CRYSTAL_ANTIMATTER.asItem()), 1,
                AEItemKey.of(AMEItems.CRYSTAL_ANTIMATTER_CHARGED.asItem()), 1, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedCrusherCrushesSandstone(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_CRUSHER.getBlock()), AMEItems.ITEM_INFORMATION_CARD.get(),
                AEItemKey.of(Items.SANDSTONE), 1, AEItemKey.of(Items.SAND), 2, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedEnrichmentChamberEnrichesRawIron(GameTestHelper test) {
        var ironDust = AEItemKey.of(item("mekanism:dust_iron"));
        runRecipe(test, install(test, AMEMachines.APPLIED_ENRICHMENT_CHAMBER.getBlock()),
                AMEItems.ITEM_INFORMATION_CARD.get(), AEItemKey.of(Items.RAW_IRON), 3, ironDust, 4, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedChemicalOxidizerOxidizesCharcoal(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_CHEMICAL_OXIDIZER.getBlock()),
                AMEItems.ITEM_INFORMATION_CARD.get(), AEItemKey.of(Items.CHARCOAL), 1,
                MekanismKey.of(MekanismChemicals.CARBON.asStack(1)), 20, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedCrystallizerMakesXpCrystal(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_CHEMICAL_CRYSTALLIZER.getBlock()),
                AMEItems.GAS_INFORMATION_CARD.get(), MekanismKey.of(AMEInfuseTypes.XP.asStack(1)), 128_000,
                AEItemKey.of(AMEItems.XP_CRYSTAL.asItem()), 1, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedIsotopicCentrifugeMakesFissileFuel(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_ISOTPIC_CENTRIFUGE.getBlock()),
                AMEItems.GAS_INFORMATION_CARD.get(), MekanismKey.of(MekanismChemicals.URANIUM_HEXAFLUORIDE.asStack(1)), 1,
                MekanismKey.of(MekanismChemicals.FISSILE_FUEL.asStack(1)), 1, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedNeutronActivatorMakesTritium(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_NEUTRON_ACTIVATOR.getBlock()),
                AMEItems.GAS_INFORMATION_CARD.get(), MekanismKey.of(MekanismChemicals.LITHIUM.asStack(1)), 1,
                MekanismKey.of(GeneratorsChemicals.TRITIUM.asStack(1)), 1, 0);
    }

    @GameTest(template = "empty")
    public static void appliedRotaryCondensentratorCondensesBrine(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_ROTALY_CONDENSENTRATOR.getBlock()),
                AMEItems.GAS_INFORMATION_CARD.get(), MekanismKey.of(MekanismChemicals.BRINE.asStack(1)), 1,
                AEFluidKey.of(fluid("mekanism:brine")), 1, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedRotaryCondensentratorDecondensesBrine(GameTestHelper test) {
        runRecipe(test, install(test, AMEMachines.APPLIED_ROTALY_CONDENSENTRATOR.getBlock()),
                AMEItems.FLUID_INFORMATION_CARD.get(), AEFluidKey.of(fluid("mekanism:brine")), 1,
                MekanismKey.of(MekanismChemicals.BRINE.asStack(1)), 1, RECIPE_FE_RESERVE);
    }

    @GameTest(template = "empty")
    public static void appliedSpsMakesAntimatter(GameTestHelper test) {
        var polonium = MekanismKey.of(MekanismChemicals.POLONIUM.asStack(1));
        var machine = install(test, AMEMachines.APPLIED_SPS.getBlock());
        addRadioactiveCell(test, 4, polonium);
        drive(test).getInternalInventory().setItemDirect(3, item("appflux:fe_256m_cell"));
        long spsEnergy = Math.max(1, IEnergyConversionHelper.INSTANCE.feConversion()
                .convertTo(MathUtils.multiplyClamped(MekanismConfig.general.spsEnergyPerInput.get(), 1_000)));
        runRecipe(test, machine, AMEItems.GAS_INFORMATION_CARD.get(), polonium, 1_000,
                MekanismKey.of(MekanismChemicals.ANTIMATTER.asStack(1)), 1, spsEnergy);
    }

    @GameTest(template = "empty")
    public static void appliedThermalEvaporationPlantMakesBrine(GameTestHelper test) {
        BEAppliedTEP machine = install(test, AMEMachines.APPLIED_TEP.getBlock());
        var heat = machine.getHeatCapacitor();
        heat.setHeat(1_000 * heat.getHeatCapacity());
        runRecipe(test, machine, AMEItems.FLUID_INFORMATION_CARD.get(), AEFluidKey.of(Fluids.WATER), 10,
                AEFluidKey.of(fluid("mekanism:brine")), 1, 0);
    }

    @GameTest(template = "empty")
    public static void appliedGasBurningGeneratorTurnsEtheneIntoFe(GameTestHelper test) {
        BEAppliedGasBurningGenerator generator = install(test, AMEMachines.APPLIED_GAS_BURNING_GENERATOR.getBlock());
        var ethene = MekanismKey.of(MekanismChemicals.ETHENE.asStack(1));
        long fePerFuel = BEAppliedGasBurningGenerator.getForgeEnergyPerFuel(ethene.getStack());
        test.assertTrue(fePerFuel > 0, "Ethene has no fuel energy");
        test.startSequence()
                .thenWaitUntil(() -> assertOnline(test, generator))
                .thenExecute(() -> {
                    stock(test, generator, ethene, 2);
                    insertCard(test, generator, AMEItems.FUEL_INFORMATION_CARD.get(), ethene);
                    generator.receive(0, 2);
                })
                .thenWaitUntil(() -> {
                    assertStored(test, generator, ethene, 0);
                    assertStored(test, generator, generator.energyKey, 2 * fePerFuel);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void appliedNaquadahReactorMakesPoloniumSteam(GameTestHelper test) {
        BEAppliedNaquadahReactor reactor = install(test, AMEMachines.APPLIED_NAQUADAH_REACTOR.getBlock());
        addRadioactiveCell(test, 4, reactor.steamKey);
        addRadioactiveCell(test, 5, reactor.mixedFuelKey);
        test.startSequence()
                .thenWaitUntil(() -> assertOnline(test, reactor))
                .thenExecute(() -> {
                    stock(test, reactor, reactor.mixedFuelKey, 2);
                    stock(test, reactor, reactor.waterKey, 1);
                    reactor.getHeatCapacitor().setHeat(800_000_000);
                    reactor.receive(0, 2);
                })
                .thenWaitUntil(() -> {
                    assertStored(test, reactor, reactor.mixedFuelKey, 0);
                    assertStored(test, reactor, reactor.waterKey, 0);
                    assertStored(test, reactor, reactor.steamKey, 1);
                })
                .thenSucceed();
    }

    private static void runRecipe(GameTestHelper test, BENetworkMekanismMachine machine, AbstractCardItem card,
            AEKey input, long inputAmount, AEKey output, long outputAmount, long energy) {
        test.startSequence()
                .thenWaitUntil(() -> assertOnline(test, machine))
                .thenExecute(() -> {
                    stock(test, machine, input, inputAmount);
                    if (machine instanceof BEAppliedEnergizedMachine energized) {
                        stock(test, machine, energized.feKey, energy);
                    }
                    insertCard(test, machine, card, input);
                })
                .thenWaitUntil(() -> {
                    assertStored(test, machine, output, outputAmount);
                    assertStored(test, machine, input, 0);
                    if (machine instanceof BEAppliedEnergizedMachine energized) {
                        test.assertTrue(stored(machine, energized.feKey) < energy, "Recipe did not spend FE");
                    }
                })
                .thenSucceed();
    }

    private static <T extends BENetworkMekanismMachine> T install(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        test.setBlock(DRIVE, AEBlocks.DRIVE.block());
        test.setBlock(DRIVE.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var storage = drive(test).getInternalInventory();
        storage.setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        storage.setItemDirect(1, AEItems.FLUID_CELL_1K.stack());
        storage.setItemDirect(2, item("appmek:chemical_storage_cell_1k"));
        storage.setItemDirect(3, item("appflux:fe_1k_cell"));
        return test.getBlockEntity(MACHINE);
    }

    private static DriveBlockEntity drive(GameTestHelper test) {
        return test.getBlockEntity(DRIVE);
    }

    private static void addRadioactiveCell(GameTestHelper test, int slot, MekanismKey key) {
        ItemStack cell = item("megacells:radioactive_chemical_cell");
        ((ICellWorkbenchItem) cell.getItem()).getConfigInventory(cell).setStack(0, new GenericStack(key, 1));
        drive(test).getInternalInventory().setItemDirect(slot, cell);
    }

    private static void insertCard(GameTestHelper test, BENetworkMekanismMachine machine, AbstractCardItem card,
            AEKey key) {
        ItemStack stack = card.getDefaultInstance();
        card.getConfigInventory(stack).setStack(0, new GenericStack(key, 1));
        test.assertTrue(machine.getInventorySlots(null).getFirst()
                .insertItem(stack, Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Machine rejected its card");
    }

    private static void assertOnline(GameTestHelper test, BENetworkMekanismMachine machine) {
        test.assertTrue(machine.getMainNode().isOnline(), "ME grid is still booting");
    }

    private static void stock(GameTestHelper test, BENetworkMekanismMachine machine, AEKey key, long amount) {
        var storage = machine.getMeStorage();
        test.assertValueEqual(storage.insert(key, amount, Actionable.MODULATE, SOURCE), amount, "Stock " + key);
    }

    private static void assertStored(GameTestHelper test, BENetworkMekanismMachine machine, AEKey key, long amount) {
        test.assertValueEqual(stored(machine, key), amount, "Stored " + key);
    }

    private static long stored(BENetworkMekanismMachine machine, AEKey key) {
        return machine.getMeStorage().extract(key, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE);
    }

    private static ItemStack item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow().getDefaultInstance();
    }

    private static Fluid fluid(String id) {
        return BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(id)).orElseThrow();
    }
}
