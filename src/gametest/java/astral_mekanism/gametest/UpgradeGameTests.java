package astral_mekanism.gametest;

import java.util.List;

import astral_mekanism.block.blockentity.enchantedmachine.BEEnchantedPRC;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.Upgrade;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.energy.IEnergyContainer;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismItems;
import mekanism.common.resource.PrimaryResource;
import mekanism.common.resource.ResourceType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.machine.TileEntityAntiprotonicNucleosynthesizer;
import mekanism.common.tile.machine.TileEntityCrusher;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class UpgradeGameTests {

    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos CONTROL = new BlockPos(4, 1, 2);

    @GameTest(template = "empty", timeoutTicks = 260)
    public static void cobblestoneUpgradeSuppliesCrusherInput(GameTestHelper test) {
        test.setBlock(MACHINE, MekanismBlocks.CRUSHER.defaultState());
        TileEntityCrusher crusher = test.getBlockEntity(MACHINE);
        Upgrade upgrade = AMEUpgrade.COBBLESTONE_SUPPLY.getValue();
        test.assertFalse(hasStack(crusher, Items.COBBLESTONE), "Crusher already has cobblestone");
        queueUpgrade(test, crusher, upgrade, AMEItems.COBBLESTONE_SUPPLY_UPGRADE.asStack());

        test.succeedWhen(() -> {
            assertInstalled(test, crusher, upgrade);
            test.assertTrue(hasStack(crusher, Items.COBBLESTONE),
                    "Installed Cobblestone Supply has not supplied the unpowered Crusher");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void waterSupplyUpgradeFeedsElectrolysis(GameTestHelper test) {
        test.setBlock(MACHINE, MekanismBlocks.ELECTROLYTIC_SEPARATOR.defaultState());
        TileEntityElectrolyticSeparator separator = test.getBlockEntity(MACHINE);
        Upgrade upgrade = AMEUpgrade.WATER_SUPPLY.getValue();
        charge(separator.getEnergyContainer());
        test.startSequence().thenExecuteAfter(4, () -> {
            test.assertTrue(separator.fluidTank.isEmpty(), "Separator has water without the upgrade");
            test.assertTrue(separator.leftTank.isEmpty() && separator.rightTank.isEmpty(),
                    "Separator produced chemicals without a water source");
            queueUpgrade(test, separator, upgrade, AMEItems.WATER_SUPPLY_UPGRADE.asStack());
        }).thenWaitUntil(() -> {
            assertInstalled(test, separator, upgrade);
            test.assertTrue(separator.fluidTank.getFluid().is(Fluids.WATER), "Water Supply did not fill the tank");
            var left = separator.leftTank.getStack();
            var right = separator.rightTank.getStack();
            test.assertTrue(ChemicalStack.isSameChemical(left, MekanismChemicals.HYDROGEN.asStack(1)),
                    "Supplied water did not produce hydrogen");
            test.assertTrue(ChemicalStack.isSameChemical(right, MekanismChemicals.OXYGEN.asStack(1)),
                    "Supplied water did not produce oxygen");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 65)
    public static void airIntakeUpgradeFillsReactionChamber(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ENCHANTED_PRC.getBlock());
        BEEnchantedPRC chamber = test.getBlockEntity(MACHINE);
        Upgrade upgrade = AMEUpgrade.AIR_INTAKE.getValue();
        test.assertTrue(chamber.getInputGasTank().isEmpty(), "Reaction Chamber already has input chemical");
        queueUpgrade(test, chamber, upgrade, AMEItems.AIR_INTAKE_UPGRADE.asStack());

        test.succeedWhen(() -> {
            assertInstalled(test, chamber, upgrade);
            test.assertTrue(ChemicalStack.isSameChemical(chamber.getInputGasTank().getStack(), AMEGases.AIR.asStack(1)),
                    "Air Intake did not fill the chemical input tank");
            test.assertTrue(chamber.getOutputGasTank().isEmpty(), "Air Intake filled the output tank");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 65)
    public static void radioactiveSealingDisablesRadiationRelease(GameTestHelper test) {
        test.setBlock(MACHINE, MekanismBlocks.CHEMICAL_CRYSTALLIZER.defaultState());
        test.setBlock(CONTROL, MekanismBlocks.PAINTING_MACHINE.defaultState());
        List<TileEntityMekanism> machines = List.of(test.getBlockEntity(MACHINE), test.getBlockEntity(CONTROL));
        Upgrade upgrade = AMEUpgrade.RADIOACTIVE_SEALING.getValue();
        for (var machine : machines) {
            test.assertTrue(machine.shouldDumpRadiation(), "Machine already seals radiation without the upgrade");
            queueUpgrade(test, machine, upgrade, AMEItems.RADIOACTIVE_SEALING_UPGRADE.asStack());
        }

        test.succeedWhen(() -> {
            for (var machine : machines) {
                assertInstalled(test, machine, upgrade);
                test.assertFalse(machine.shouldDumpRadiation(), "Radioactive Sealing did not disable radiation release");
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 310)
    public static void speedAndEnergyUpgradesChangeCrusherOperation(GameTestHelper test) {
        test.setBlock(MACHINE, MekanismBlocks.CRUSHER.defaultState());
        test.setBlock(CONTROL, MekanismBlocks.CRUSHER.defaultState());
        TileEntityCrusher upgraded = test.getBlockEntity(MACHINE);
        TileEntityCrusher control = test.getBlockEntity(CONTROL);
        var energy = upgraded.getEnergyContainer();
        long baseCapacity = energy.getMaxEnergy();
        long baseEnergyPerTick = energy.getEnergyPerTick();
        queueUpgrade(test, upgraded, Upgrade.ENERGY, MekanismItems.ENERGY_UPGRADE.asStack());

        test.startSequence().thenWaitUntil(() -> assertInstalled(test, upgraded, Upgrade.ENERGY)).thenExecute(() -> {
            test.assertTrue(energy.getMaxEnergy() > baseCapacity, "Energy Upgrade did not increase energy capacity");
            test.assertTrue(energy.getEnergyPerTick() < baseEnergyPerTick, "Energy Upgrade did not lower energy per tick");
            queueUpgrade(test, upgraded, Upgrade.SPEED, MekanismItems.SPEED_UPGRADE.asStack());
        }).thenWaitUntil(() -> assertInstalled(test, upgraded, Upgrade.SPEED)).thenExecute(() -> {
            test.assertTrue(upgraded.getTicksRequired() < control.getTicksRequired(),
                    "Speed Upgrade did not reduce the Crusher's operation time");
            startCrushing(test, upgraded);
            startCrushing(test, control);
        }).thenWaitUntil(() -> {
            test.assertTrue(hasStack(upgraded, Items.GRAVEL), "Upgraded Crusher has not made gravel");
            test.assertFalse(hasStack(control, Items.GRAVEL),
                    "Unupgraded Crusher finished at least as fast as the upgraded machine");
        }).thenWaitUntil(() -> test.assertTrue(hasStack(control, Items.GRAVEL),
                "Unupgraded Crusher never finished the same recipe")).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void hyperSpeedUpgradeAcceleratesAntiprotonicRecipe(GameTestHelper test) {
        test.setBlock(MACHINE, MekanismBlocks.ANTIPROTONIC_NUCLEOSYNTHESIZER.defaultState());
        test.setBlock(CONTROL, MekanismBlocks.ANTIPROTONIC_NUCLEOSYNTHESIZER.defaultState());
        TileEntityAntiprotonicNucleosynthesizer upgraded = test.getBlockEntity(MACHINE);
        TileEntityAntiprotonicNucleosynthesizer control = test.getBlockEntity(CONTROL);
        Upgrade upgrade = AMEUpgrade.HYPER_SPEED.getValue();
        queueUpgrade(test, upgraded, upgrade, AMEItems.HYPER_SPEED_UPGRADE.asStack());

        test.startSequence().thenWaitUntil(() -> assertInstalled(test, upgraded, upgrade)).thenExecute(() -> {
            startNucleosynthesizing(test, upgraded);
            startNucleosynthesizing(test, control);
        }).thenWaitUntil(() -> {
            test.assertTrue(upgraded.getActive() && control.getActive(), "Both machines should be processing the recipe");
            test.assertTrue(upgraded.getTicksRequired() < control.getTicksRequired(),
                    "Hyper Speed did not reduce the machine's recipe time");
        }).thenWaitUntil(() -> {
            test.assertTrue(hasStack(upgraded, Items.IRON_INGOT), "Upgraded machine has not made an iron ingot");
            test.assertFalse(hasStack(control, Items.IRON_INGOT), "Unupgraded machine finished at least as fast");
        }).thenWaitUntil(() -> test.assertTrue(hasStack(control, Items.IRON_INGOT),
                "Unupgraded machine never finished the same recipe")).thenSucceed();
    }

    private static void queueUpgrade(GameTestHelper test, TileEntityMekanism machine, Upgrade upgrade, ItemStack stack) {
        var component = machine.getComponent();
        test.assertTrue(component.supports(upgrade), machine.getBlockState().getBlock() + " does not support " + upgrade);
        test.assertValueEqual(component.getUpgrades(upgrade), 0, "Upgrade count before inserting " + upgrade);
        var remainder = component.getUpgradeSlot().insertItem(stack, Action.EXECUTE, AutomationType.MANUAL);
        test.assertTrue(remainder.isEmpty(), "Upgrade slot rejected " + stack);
        test.assertValueEqual(component.getUpgrades(upgrade), 0, "Upgrade installed before the machine ticked");
    }

    private static void assertInstalled(GameTestHelper test, TileEntityMekanism machine, Upgrade upgrade) {
        var component = machine.getComponent();
        test.assertValueEqual(component.getUpgrades(upgrade), 1, "Installed " + upgrade + " count");
        test.assertTrue(component.getUpgradeSlot().isEmpty(), "Installed upgrade item was not consumed");
    }

    private static void startCrushing(GameTestHelper test, TileEntityCrusher crusher) {
        insertIngredient(test, crusher, Items.COBBLESTONE.getDefaultInstance());
        charge(crusher.getEnergyContainer());
    }

    private static void startNucleosynthesizing(GameTestHelper test, TileEntityAntiprotonicNucleosynthesizer machine) {
        test.assertTrue(machine.gasTank.insert(MekanismChemicals.ANTIMATTER.asStack(1), Action.EXECUTE,
                AutomationType.MANUAL).isEmpty(), "Machine rejected antimatter");
        var tin = MekanismItems.PROCESSED_RESOURCES.get(ResourceType.INGOT, PrimaryResource.TIN).asStack();
        insertIngredient(test, machine, tin);
        charge(machine.getEnergyContainer());
    }

    private static void insertIngredient(GameTestHelper test, TileEntityMekanism machine, ItemStack ingredient) {
        var input = machine.getInventorySlots(null).stream()
                .filter(slot -> slot.insertItem(ingredient, Action.SIMULATE, AutomationType.MANUAL).isEmpty())
                .findFirst().orElseThrow();
        test.assertTrue(input.insertItem(ingredient, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                "Machine rejected " + ingredient);
    }

    private static void charge(IEnergyContainer energy) {
        energy.insert(energy.getNeeded(), Action.EXECUTE, AutomationType.INTERNAL);
    }

    private static boolean hasStack(TileEntityMekanism machine, ItemLike expected) {
        return machine.getInventorySlots(null).stream().anyMatch(slot -> slot.getStack().is(expected.asItem()));
    }
}
