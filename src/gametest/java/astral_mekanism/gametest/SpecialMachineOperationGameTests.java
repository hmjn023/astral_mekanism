package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.List;

import appeng.api.config.CondenserOutput;
import appeng.api.stacks.AEFluidKey;
import appeng.core.definitions.AEItems;
import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.astralmachine.BEAstralGNA;
import astral_mekanism.block.blockentity.basemachine.BEAbstractInfusingCondensentrator;
import astral_mekanism.block.blockentity.generator.BEHeatGenerator;
import astral_mekanism.block.blockentity.interf.IGreenHouse;
import astral_mekanism.block.blockentity.normalmachine.BEGasConverter;
import astral_mekanism.block.blockentity.normalmachine.BEGasSynthesizer;
import astral_mekanism.block.blockentity.normalmachine.BEGlowstoneNeutronActivator;
import astral_mekanism.block.blockentity.normalmachine.BEInfuseSynthesizer;
import astral_mekanism.block.blockentity.normalmachine.BEMekanicalMatterCondenser;
import astral_mekanism.block.blockentity.other.BEMekanicalMagmaBlock;
import astral_mekanism.registries.AMEFluids;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ChemicalToChemicalRecipe;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class SpecialMachineOperationGameTests {

    private static final BlockPos FIRST = new BlockPos(2, 1, 2);
    private static final BlockPos SECOND = new BlockPos(5, 1, 2);
    private static final BlockPos THIRD = new BlockPos(8, 1, 2);

    @GameTest(template = "empty", timeoutTicks = 850)
    public static void allGreenhouseTiersHarvestCactus(GameTestHelper test) {
        test.setBlock(FIRST, AMEMachines.GREEN_HOUSE.getBlock());
        test.setBlock(SECOND, AMEMachines.ENCHANTED_GREEN_HOUSE.getBlock());
        test.setBlock(THIRD, AMEMachines.ASTRAL_GREEN_HOUSE.getBlock());
        List<TileEntityMekanism> machines = List.of(test.getBlockEntity(FIRST), test.getBlockEntity(SECOND),
                test.getBlockEntity(THIRD));
        for (var machine : machines) {
            IGreenHouse greenhouse = (IGreenHouse) machine;
            insert(test, machine, 0, Items.CACTUS.getDefaultInstance());
            insert(test, machine, 1, Items.SAND.getDefaultInstance());
            test.assertTrue(greenhouse.getFluidTank().insert(new FluidStack(Fluids.WATER, 100),
                    Action.EXECUTE, AutomationType.MANUAL).isEmpty(), machine.getBlockState() + " rejected water");
        }
        test.onEachTick(() -> {
            for (var machine : machines) {
                var energy = ((IGreenHouse) machine).getEnergyContainer();
                energy.insert(energy.getNeeded(), Action.EXECUTE, AutomationType.INTERNAL);
            }
        });
        test.succeedWhen(() -> {
            for (var machine : machines) {
                var slots = machine.getInventorySlots(null);
                long cactus = slots.subList(2, 14).stream().map(slot -> slot.getStack())
                        .filter(stack -> stack.is(Items.CACTUS)).mapToLong(ItemStack::getCount).sum();
                test.assertValueEqual(cactus, 2L, machine.getBlockState() + " harvest");
                test.assertTrue(((IGreenHouse) machine).getFluidTank().isEmpty(), "Harvest did not consume water");
                test.assertTrue(slots.get(0).getStack().is(Items.CACTUS) && slots.get(1).getStack().is(Items.SAND),
                        "Harvest consumed the crop or soil");
            }
        });
    }

    @GameTest(template = "empty")
    public static void bothCompostersProduceBoneMeal(GameTestHelper test) {
        test.setBlock(FIRST, AMEMachines.MEKANICAL_COMPOSTER.getBlock());
        test.setBlock(SECOND, AMEMachines.ASTRAL_COMPOSTER.getBlock());
        List<TileEntityMekanism> machines = List.of(test.getBlockEntity(FIRST), test.getBlockEntity(SECOND));
        for (var machine : machines) {
            insert(test, machine, 0, new ItemStack(Items.WHEAT, 20));
        }
        test.succeedWhen(() -> {
            for (var machine : machines) {
                var slots = machine.getInventorySlots(null);
                test.assertTrue(ItemStack.matches(slots.get(1).getStack(), new ItemStack(Items.BONE_MEAL, 2)),
                        machine.getBlockState() + " did not produce two bone meal from 20 wheat");
                test.assertTrue(slots.get(0).isEmpty(), "Composter did not consume the wheat");
            }
        });
    }

    @GameTest(template = "empty")
    public static void synthesizersSelectDifferentConversionsForTheSameDust(GameTestHelper test) {
        test.setBlock(FIRST, AMEMachines.GAS_SYNTHESIZER.getBlock());
        test.setBlock(SECOND, AMEMachines.INFUSE_SYNTHESIZER.getBlock());
        BEGasSynthesizer gas = test.getBlockEntity(FIRST);
        BEInfuseSynthesizer infusion = test.getBlockEntity(SECOND);
        insert(test, gas, 0, AMEItems.UTILITY_DUST.asItem().getDefaultInstance());
        insert(test, infusion, 0, AMEItems.UTILITY_DUST.asItem().getDefaultInstance());
        test.succeedWhen(() -> {
            assertChemical(test, gas.getGasTank().getStack(), AMEGases.UTILITY_GAS.asStack(100), "Gas Synthesizer");
            assertChemical(test, infusion.getInfusionTank().getStack(), AMEInfuseTypes.UTILITY_INFUSE.asStack(10),
                    "Infuse Synthesizer");
            test.assertTrue(gas.getInventorySlots(null).getFirst().isEmpty()
                    && infusion.getInventorySlots(null).getFirst().isEmpty(), "Synthesizer retained its dust");
        });
    }

    @GameTest(template = "empty")
    public static void enhancedInfusingCondensersMakeAntimatterFertilizer(GameTestHelper test) {
        test.setBlock(FIRST, AMEMachines.ENCHANTED_INFUSING_CONDENSENTRATOR.getBlock());
        test.setBlock(SECOND, AMEMachines.ASTRAL_INFUSING_CONDENSENTRATOR.getBlock());
        List<BEAbstractInfusingCondensentrator> machines = List.of(test.getBlockEntity(FIRST), test.getBlockEntity(SECOND));
        for (var machine : machines) {
            test.assertTrue(machine.getGasTank().insert(MekanismChemicals.ANTIMATTER.asStack(1), Action.EXECUTE,
                    AutomationType.MANUAL).isEmpty(), "Condenser rejected antimatter");
            test.assertTrue(machine.getInfusionTank().insert(MekanismChemicals.BIO.asStack(5), Action.EXECUTE,
                    AutomationType.MANUAL).isEmpty(), "Condenser rejected bio");
            var energy = machine.getEnergyContainer();
            energy.insert(energy.getMaxEnergy(), Action.EXECUTE, AutomationType.INTERNAL);
        }
        test.succeedWhen(() -> {
            for (var machine : machines) {
                FluidStack output = machine.getOutputTank().getFluid();
                test.assertTrue(output.getAmount() == 1 && FluidStack.isSameFluidSameComponents(output,
                        AMEFluids.ANTIMATTER_FERTILIZER.asStack(1)), machine.getBlockState() + " produced " + output);
                test.assertTrue(machine.getGasTank().isEmpty() && machine.getInfusionTank().isEmpty(),
                        "Condenser did not consume both inputs");
            }
        });
    }

    @GameTest(template = "empty")
    public static void gasConverterAndNeutronActivatorProcessTheirInputs(GameTestHelper test) {
        test.setBlock(FIRST, AMEMachines.GAS_CONVERTER.getBlock());
        test.setBlock(SECOND, AMEMachines.GAS_CONVERTER.getBlock());
        test.setBlock(THIRD, AMEMachines.GLOWSTONE_NEUTRON_ACTIVATOR.getBlock());
        BlockPos astralPosition = THIRD.south(3);
        test.setBlock(astralPosition, AMEMachines.ASTRAL_GNA.getBlock());
        BEGasConverter forward = test.getBlockEntity(FIRST);
        BEGasConverter reverse = test.getBlockEntity(SECOND);
        BEGlowstoneNeutronActivator activator = test.getBlockEntity(THIRD);
        BEAstralGNA astral = test.getBlockEntity(astralPosition);
        var recipes = test.getLevel().getRecipeManager();
        var forwardRecipe = (ChemicalToChemicalRecipe) recipes.byKey(AMEConstants.rl("ame_gas_conversion/ame_aqua_regia"))
                .orElseThrow().value();
        var reverseRecipe = (ChemicalToChemicalRecipe) recipes.byKey(AMEConstants.rl("ame_gas_conversion/elements_aqua_regia"))
                .orElseThrow().value();
        var forwardInput = forwardRecipe.getInput().getRepresentations().getFirst();
        var reverseInput = reverseRecipe.getInput().getRepresentations().getFirst();
        test.assertTrue(forward.getInputTank().insert(forwardInput, Action.EXECUTE, AutomationType.MANUAL).isEmpty()
                && reverse.getInputTank().insert(reverseInput, Action.EXECUTE, AutomationType.MANUAL).isEmpty()
                && activator.getInputTank().insert(MekanismChemicals.NUCLEAR_WASTE.asStack(10),
                        Action.EXECUTE, AutomationType.MANUAL).isEmpty()
                && astral.getInputTank().insert(MekanismChemicals.NUCLEAR_WASTE.asStack(10),
                        Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Chemical input was rejected");
        test.succeedWhen(() -> {
            assertChemical(test, forward.getOutputTank().getStack(), reverseInput, "Gas Converter forward");
            assertChemical(test, reverse.getOutputTank().getStack(), forwardInput, "Gas Converter reverse");
            assertChemical(test, activator.getOutputTank().getStack(), MekanismChemicals.POLONIUM.asStack(1),
                    "Glowstone Neutron Activator");
            assertChemical(test, astral.getOutputTank().getStack(), MekanismChemicals.POLONIUM.asStack(1),
                    "Astral Glowstone Neutron Activator");
            test.assertTrue(forward.getInputTank().isEmpty() && reverse.getInputTank().isEmpty()
                    && activator.getInputTank().isEmpty() && astral.getInputTank().isEmpty(),
                    "Chemical processor retained its input");
        });
    }

    @GameTest(template = "empty")
    public static void allMagmaBlockTiersPowerAdjacentHeatGenerators(GameTestHelper test) {
        var magmaBlocks = AMEMachines.MEKANICAL_MAGMABLOCKS;
        var heatGenerators = List.copyOf(AMEMachines.HEAT_GENERATORS.values());
        List<BEMekanicalMagmaBlock> sources = new ArrayList<>();
        List<BEHeatGenerator> receivers = new ArrayList<>();
        for (int index = 0; index < magmaBlocks.length; index++) {
            BlockPos position = new BlockPos(index % 4 * 3, 2, index / 4 * 2 + 1);
            test.setBlock(position, magmaBlocks[index].getBlock());
            test.setBlock(position.east(), heatGenerators.get(index % heatGenerators.size()).getBlock());
            sources.add(test.getBlockEntity(position));
            receivers.add(test.getBlockEntity(position.east()));
        }
        test.succeedWhen(() -> {
            double previousTemperature = 0;
            for (int index = 0; index < magmaBlocks.length; index++) {
                double temperature = sources.get(index).heatCapacitor.getTemperature();
                test.assertTrue(Double.isFinite(temperature) && temperature > previousTemperature,
                        magmaBlocks[index].getId() + " did not have a temperature above the previous tier");
                test.assertTrue(receivers.get(index).getEnergyContainer().getEnergy() > 0,
                        magmaBlocks[index].getId() + " did not heat the adjacent generator");
                previousTemperature = temperature;
            }
        });
    }

    @GameTest(template = "empty")
    public static void matterCondenserWrapsModesAndProcessesFluid(GameTestHelper test) {
        test.setBlock(FIRST, AMEMachines.MEKANICAL_MATTER_CONDENSER.getBlock());
        var machine = test.<BEMekanicalMatterCondenser>getBlockEntity(FIRST);
        machine.previousMode();
        test.assertValueEqual(machine.getMode(), CondenserOutput.SINGULARITY, "Previous mode from Trash");
        machine.nextMode();
        test.assertValueEqual(machine.getMode(), CondenserOutput.TRASH, "Next mode from Singularity");
        machine.nextMode();
        test.assertValueEqual(machine.getMode(), CondenserOutput.MATTER_BALLS, "Next mode from Trash");

        int water = Math.multiplyExact(AEFluidKey.of(Fluids.WATER).getAmountPerOperation(),
                CondenserOutput.MATTER_BALLS.requiredPower);
        test.assertTrue(water > 0 && machine.getInputTank().insert(new FluidStack(Fluids.WATER, water), Action.EXECUTE,
                AutomationType.MANUAL).isEmpty(), "Matter Condenser rejected water");
        test.succeedWhen(() -> {
            test.assertTrue(ItemStack.matches(machine.getInventorySlots(null).get(1).getStack(), AEItems.MATTER_BALL.stack()),
                    "Matter Condenser did not produce one Matter Ball");
            test.assertTrue(machine.getInputTank().isEmpty(), "Matter Condenser retained the input water");
        });
    }

    private static void insert(GameTestHelper test, TileEntityMekanism machine, int slot, ItemStack stack) {
        test.assertTrue(machine.getInventorySlots(null).get(slot).insertItem(stack, Action.EXECUTE,
                AutomationType.MANUAL).isEmpty(), machine.getBlockState() + " rejected " + stack);
    }

    private static void assertChemical(GameTestHelper test, ChemicalStack actual, ChemicalStack expected, String machine) {
        test.assertTrue(ChemicalStack.isSameChemical(actual, expected) && actual.getAmount() == expected.getAmount(),
                machine + " produced " + actual + ", expected " + expected);
    }
}
