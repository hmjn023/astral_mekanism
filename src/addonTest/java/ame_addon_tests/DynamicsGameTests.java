package ame_addon_tests;

import static ame_addon_tests.AddonGameTests.place;

import org.cyclops.integrateddynamics.RegistryEntries;

import ame_dynamics.AMEDynamics;
import ame_dynamics.AMEDynamics.Tier;
import ame_dynamics.DryingBasin;
import ame_dynamics.DynamicsMachine;
import ame_dynamics.Squeezer;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.registries.AMEItems;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.Upgrade;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class DynamicsGameTests {
    private static void insert(GameTestHelper test, DynamicsMachine<?> machine, ItemStack stack) {
        var input = machine.getInventorySlots(null).getFirst();
        test.assertTrue(input.insertItem(stack, Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(), "Rejected " + stack);
    }

    private static void fill(GameTestHelper test, DryingBasin machine, FluidStack stack) {
        test.assertTrue(machine.inputTank().insert(stack, Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(), "Rejected " + stack);
    }

    private static ItemStack stack(DynamicsMachine<?> machine, int slot) {
        return machine.getInventorySlots(null).get(slot).getStack();
    }

    private static void clearOutputs(DynamicsMachine<?> machine) {
        machine.outputTank().setEmpty();
        var slots = machine.getInventorySlots(null);
        slots.subList(1, slots.size() - 1).forEach(slot -> slot.setEmpty());
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void mechanicalSqueezerRecipes(GameTestHelper test) {
        var machine = place(test, AMEDynamics.SQUEEZERS.get(Tier.ASTRAL), 0);
        var recipes = test.getLevel().getRecipeManager().getAllRecipesFor(RegistryEntries.RECIPETYPE_MECHANICAL_SQUEEZER.get());
        test.assertTrue(recipes.size() >= 56, "Missing Integrated Dynamics squeezer recipes");
        var sequence = test.startSequence();
        for (var holder : recipes) {
            var recipe = holder.value();
            var candidates = recipe.getInputIngredient().getItems();
            test.assertTrue(candidates.length > 0, "Missing input for " + holder.id());
            ItemStack input = candidates[0].copyWithCount(1);
            if (input.is(RegistryEntries.ITEM_FACADE.get())) {
                input.set(RegistryEntries.DATACOMPONENT_FACADE_BLOCK.get(), Blocks.BRICKS.defaultBlockState());
            }
            var products = recipe.assemble(input);
            sequence.thenExecute(() -> {
                insert(test, machine, input);
                machine.energy().setEnergy(machine.energy().getEnergyPerTick());
            }).thenExecuteAfter(2, () -> {
                test.assertTrue(stack(machine, 0).isEmpty() && machine.energy().isEmpty(), "Did not process " + holder.id());
                for (int i = 0; i < products.size(); i++) {
                    var product = products.get(i);
                    var actual = stack(machine, i + 1);
                    test.assertTrue((product.getChance() < 1 && actual.isEmpty())
                            || ItemStack.matches(actual, product.getIngredientFirst()), "Wrong product " + i + " for " + holder.id());
                }
                test.assertTrue(FluidStack.matches(machine.outputTank().getFluid(), recipe.getOutputFluid().orElse(FluidStack.EMPTY)),
                        "Wrong fluid for " + holder.id());
                clearOutputs(machine);
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void mechanicalDryingBasinRecipes(GameTestHelper test) {
        var machine = place(test, AMEDynamics.BASINS.get(Tier.ASTRAL), 0);
        var recipes = test.getLevel().getRecipeManager().getAllRecipesFor(RegistryEntries.RECIPETYPE_MECHANICAL_DRYING_BASIN.get());
        test.assertTrue(recipes.size() >= 27, "Missing Integrated Dynamics drying basin recipes");
        var sequence = test.startSequence();
        for (var holder : recipes) {
            var recipe = holder.value();
            sequence.thenExecute(() -> {
                recipe.getInputFluid().ifPresent(fluid -> fill(test, machine, fluid.copy()));
                recipe.getInputIngredient().ifPresent(ingredient -> insert(test, machine, ingredient.getItems()[0].copyWithCount(1)));
                machine.energy().setEnergy(machine.energy().getEnergyPerTick());
            }).thenExecuteAfter(2, () -> {
                test.assertTrue(stack(machine, 0).isEmpty() && machine.inputTank().isEmpty() && machine.energy().isEmpty(),
                        "Did not process " + holder.id());
                test.assertTrue(ItemStack.matches(stack(machine, 1), recipe.getOutputItemFirst()), "Wrong product for " + holder.id());
                test.assertTrue(FluidStack.matches(machine.outputTank().getFluid(), recipe.getOutputFluid().orElse(FluidStack.EMPTY)),
                        "Wrong fluid for " + holder.id());
                clearOutputs(machine);
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "empty")
    public static void essentialMachinesUseRecipeDurationAndEnergy(GameTestHelper test) {
        Squeezer squeezer = place(test, AMEDynamics.SQUEEZERS.get(Tier.ESSENTIAL), 0);
        DryingBasin basin = place(test, AMEDynamics.BASINS.get(Tier.ESSENTIAL), 1);
        test.assertValueEqual(squeezer.energy().getMaxEnergy(), 250_000L, "Essential energy storage");
        test.assertValueEqual(basin.inputTank().getCapacity(), 100_000, "Essential fluid capacity");
        insert(test, squeezer, new ItemStack(Items.WET_SPONGE));
        insert(test, basin, new ItemStack(Items.KELP));
        test.startSequence().thenExecuteAfter(4, () -> {
            test.assertTrue(squeezer.getOperatingTicks() == 0 && basin.getOperatingTicks() == 0, "Ran without power");
            squeezer.energy().setEnergy(751);
            basin.energy().setEnergy(501);
        }).thenExecuteAfter(6, () -> {
            test.assertTrue(squeezer.getOperatingTicks() > 0 && basin.getOperatingTicks() > 0, "No progress after charging");
            test.assertValueEqual(squeezer.getTicksRequired(), 15, "Sponge duration");
            test.assertValueEqual(basin.getTicksRequired(), 10, "Kelp duration");
        }).thenWaitUntil(() -> {
            test.assertTrue(stack(squeezer, 1).is(Items.SPONGE) && stack(basin, 1).is(Items.DRIED_KELP), "Missing items");
            test.assertValueEqual(squeezer.outputTank().getFluidAmount(), 50, "Water from sponge");
            test.assertTrue(squeezer.outputTank().getFluid().is(Fluids.WATER), "Unexpected fluid");
            test.assertValueEqual(squeezer.energy().getEnergy(), 1L, "Squeezer energy");
            test.assertValueEqual(basin.energy().getEnergy(), 1L, "Basin energy");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void enchantedBasinAndSqueezerScaleWithSpeed(GameTestHelper test) {
        var squeezer = place(test, AMEDynamics.SQUEEZERS.get(Tier.ENCHANTED), 0);
        var basin = place(test, AMEDynamics.BASINS.get(Tier.ENCHANTED), 1);
        test.assertValueEqual(basin.inputTank().getCapacity(), 5_000, "Base Enchanted basin capacity");
        insert(test, squeezer, new ItemStack(Items.BRICKS, 12));
        insert(test, basin, new ItemStack(Items.RED_TERRACOTTA, 12));
        test.assertFalse(basin.inputTank().insert(new FluidStack(Fluids.LAVA, 1000), Action.SIMULATE,
                AutomationType.EXTERNAL).isEmpty(), "Accepted incompatible fluid");
        fill(test, basin, new FluidStack(Fluids.WATER, 3000));
        test.startSequence().thenExecuteAfter(3, () -> {
            squeezer.energy().setEnergy(2_000_000);
            basin.energy().setEnergy(2_000_000);
        }).thenExecuteAfter(1, () -> {
            test.assertValueEqual(stack(squeezer, 1).getCount(), 4, "Unupgraded Enchanted squeezer rate");
            test.assertValueEqual(stack(basin, 1).getCount(), 1, "Unupgraded Enchanted basin rate");
            squeezer.getComponent().addUpgrades(Upgrade.SPEED, 1);
            basin.getComponent().addUpgrades(Upgrade.SPEED, 1);
        }).thenExecuteAfter(1, () -> {
            test.assertValueEqual(stack(squeezer, 1).getCount(), 20, "Enchanted squeezer speed upgrade");
            test.assertValueEqual(stack(basin, 1).getCount(), 5, "Enchanted basin speed upgrade");
            test.assertValueEqual(basin.inputTank().getCapacity(), 20_000, "Upgraded Enchanted basin capacity");
            test.assertValueEqual(basin.inputTank().getFluidAmount(), 1_750, "Water consumption");
            squeezer.getComponent().removeUpgrade(Upgrade.SPEED, false);
            basin.getComponent().removeUpgrade(Upgrade.SPEED, false);
        }).thenExecuteAfter(1, () -> {
            test.assertValueEqual(stack(squeezer, 1).getCount(), 24, "Squeezer after removing speed");
            test.assertValueEqual(stack(basin, 1).getCount(), 6, "Basin after removing speed");
            test.assertValueEqual(basin.inputTank().getCapacity(), 5_000, "Restored basin capacity");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void upgradesInstallWhileRedstonePausesProcessing(GameTestHelper test) {
        var squeezer = place(test, AMEDynamics.SQUEEZERS.get(Tier.ENCHANTED), 0);
        var basin = place(test, AMEDynamics.BASINS.get(Tier.ENCHANTED), 1);
        insert(test, squeezer, new ItemStack(Items.BRICKS, 4));
        insert(test, basin, new ItemStack(Items.BLUE_TERRACOTTA));
        squeezer.setControlType(RedstoneControl.HIGH);
        basin.setControlType(RedstoneControl.HIGH);
        squeezer.energy().setEnergy(2_000_000);
        basin.energy().setEnergy(10_000);
        test.assertTrue(squeezer.getComponent().getUpgradeSlot().insertItem(MekanismItems.SPEED_UPGRADE.asStack(),
                Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Speed upgrade rejected");
        test.assertTrue(basin.getComponent().getUpgradeSlot().insertItem(AMEItems.WATER_SUPPLY_UPGRADE.asStack(),
                Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Water Supply upgrade rejected");
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(squeezer.getComponent().isUpgradeInstalled(Upgrade.SPEED), "Speed not installed");
            test.assertTrue(basin.getComponent().isUpgradeInstalled(AMEUpgrade.WATER_SUPPLY.getValue()),
                    "Water Supply not installed");
            test.assertValueEqual(basin.inputTank().getFluidAmount(), 5_000, "Water Supply input");
        }).thenExecute(() -> {
            test.assertTrue(basin.outputTank().isEmpty(), "Water Supply filled the output");
            test.assertValueEqual(squeezer.energy().getEnergy(), 2_000_000L, "Squeezer used energy while paused");
            test.assertValueEqual(basin.energy().getEnergy(), 10_000L, "Basin used energy while paused");
            test.assertTrue(stack(squeezer, 0).getCount() == 4 && stack(basin, 0).is(Items.BLUE_TERRACOTTA),
                    "Inputs consumed without redstone");
            test.getLevel().setBlockAndUpdate(squeezer.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            test.getLevel().setBlockAndUpdate(basin.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }).thenWaitUntil(() -> {
            test.assertTrue(test.getLevel().hasNeighborSignal(squeezer.getBlockPos()), "No redstone at squeezer");
            test.assertTrue(squeezer.canFunction(), "Squeezer still paused");
            test.assertTrue(basin.canFunction(), "Basin still paused");
            test.assertValueEqual(stack(squeezer, 1).getCount(), 16, "Upgraded squeezer output");
            test.assertTrue(stack(basin, 1).is(Items.TERRACOTTA), "Missing terracotta");
            test.assertValueEqual(basin.energy().getEnergy(), 0L, "Basin energy after one operation");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void astralOnlyConsumesWhatFits(GameTestHelper test) {
        var machine = place(test, AMEDynamics.SQUEEZERS.get(Tier.ASTRAL), 0);
        var fluid = machine.outputTank();
        var slot = machine.getInventorySlots(null).get(1);
        insert(test, machine, new ItemStack(Items.WET_SPONGE, 16));
        machine.energy().setEnergy(160_000);
        fluid.setStack(new FluidStack(Fluids.WATER, Integer.MAX_VALUE - 49));
        test.startSequence().thenExecuteAfter(3, () -> {
            test.assertValueEqual(stack(machine, 0).getCount(), 16, "Consumed input despite blocked fluid output");
            slot.setStack(new ItemStack(Items.SPONGE, 60));
            fluid.setEmpty();
        }).thenExecuteAfter(3, () -> {
            test.assertValueEqual(stack(machine, 0).getCount(), 12, "Incorrect item output limit");
            test.assertValueEqual(slot.getCount(), 64, "Output did not fill");
            test.assertValueEqual(fluid.getFluidAmount(), 200, "Fluid exceeded item batch");
            test.assertValueEqual(machine.energy().getEnergy(), 120_000L, "Excess energy consumed");
            slot.setEmpty();
        }).thenWaitUntil(() -> {
            test.assertTrue(stack(machine, 0).isEmpty(), "Squeezer did not resume");
            test.assertValueEqual(slot.getCount(), 12, "Final batch size");
            test.assertValueEqual(fluid.getFluidAmount(), 800, "Final fluid output");
            test.assertTrue(machine.energy().isEmpty(), "Unexpected remaining energy");
        }).thenSucceed();
    }
}
