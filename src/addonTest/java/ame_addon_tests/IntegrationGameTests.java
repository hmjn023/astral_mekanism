package ame_addon_tests;

import static ame_addon_tests.AddonGameTests.place;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import com.cyanogen.cognition.registries.RegisterFluids;

import ame_cognition.AMECognition;
import ame_dynamics.AMEDynamics;
import ame_the_valine.AMETheValine;
import astral_mekanism.block.blockentity.normalmachine.BEAstralCrafter;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import astral_mekanism.registries.AMERecipeTypes;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.Upgrade;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class IntegrationGameTests {
    private static final Set<String> ADDONS = Set.of(AMEDynamics.MOD_ID, AMECognition.MOD_ID, AMETheValine.MOD_ID);

    @GameTest(template = "empty")
    public static void craftingTablesAndData(GameTestHelper test) {
        var level = test.getLevel();
        var manager = level.getRecipeManager();
        var loaded = manager.getRecipes().stream().filter(recipe -> ADDONS.contains(recipe.id().getNamespace())).toList();
        test.assertValueEqual(loaded.size(), 30, "Add-on recipe count");
        var outputs = new HashSet<Item>();
        for (var holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (ADDONS.contains(holder.id().getNamespace())) {
                var recipe = holder.value();
                test.assertFalse(recipe.isIncomplete(), "Missing crafting ingredient for " + holder.id());
                var items = recipe.getIngredients().stream().map(ingredient -> ingredient.getItems()[0].copy()).toList();
                var input = CraftingInput.of(3, 3, items);
                var selected = manager.getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
                test.assertValueEqual(selected.id(), holder.id(), "Recipe conflict");
                ItemStack result = recipe.assemble(input, level.registryAccess());
                test.assertTrue(result.getCount() == 1 && outputs.add(result.getItem()), "Incorrect product for " + holder.id());
            }
        }
        test.assertValueEqual(outputs.size(), 7, "Machine crafting recipes");
        test.assertTrue(outputs.contains(AMETheValine.REACTOR.asItem()), "Missing Valine reactor recipe");
        for (var holder : manager.getAllRecipesFor(AMERecipeTypes.ASTRAL_CRAFTING.get())) {
            if (ADDONS.contains(holder.id().getNamespace())) {
                outputs.add(holder.value().getOutput().getItem());
            }
        }
        for (var machine : AMEDynamics.MACHINES.getAllMachines()) {
            test.assertTrue(outputs.contains(machine.asItem()), "No crafting path for " + machine.getId());
        }
        for (var machine : AMECognition.MACHINES.getAllMachines()) {
            test.assertTrue(outputs.contains(machine.asItem()), "No crafting path for " + machine.getId());
        }
        test.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void astralCrafterBuildsAllThreeMachines(GameTestHelper test) {
        var recipes = test.getLevel().getRecipeManager().getAllRecipesFor(AMERecipeTypes.ASTRAL_CRAFTING.get()).stream()
                .filter(holder -> ADDONS.contains(holder.id().getNamespace())).toList();
        test.assertValueEqual(recipes.size(), 3, "Astral machine recipes");
        var crafters = new ArrayList<BEAstralCrafter>();
        for (int index = 0; index < recipes.size(); index++) {
            var holder = recipes.get(index);
            var recipe = holder.value();
            var crafter = place(test, AMEMachines.ASTRAL_CRAFTER, index);
            crafters.add(crafter);
            var slots = crafter.getInventorySlots(null);
            for (int i = 0; i < AstralCraftingRecipe.SLOT_COUNT; i++) {
                var stack = recipe.getInputItem(i).getRepresentations().getFirst().copy();
                test.assertTrue(slots.get(i + 3).insertItem(stack, Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(),
                        "Rejected " + stack + " at slot " + i + " for " + holder.id());
            }
            test.assertTrue(crafter.getFluidTank().insert(recipe.getInputFluid().getRepresentations().getFirst(),
                    Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(), "Rejected fluid for " + holder.id());
            test.assertTrue(crafter.getGasTank().insert(recipe.getInputGas().getRepresentations().getFirst(),
                    Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(), "Rejected chemical for " + holder.id());
            test.onEachTick(() -> crafter.getEnergyContainer().setEnergy(crafter.getEnergyContainer().getMaxEnergy()));
        }
        test.succeedWhen(() -> {
            for (int i = 0; i < recipes.size(); i++) {
                var holder = recipes.get(i);
                var machine = crafters.get(i);
                var slots = machine.getInventorySlots(null);
                test.assertTrue(ItemStack.matches(slots.getLast().getStack(), holder.value().getOutput()),
                        "Missing 5×5 product for " + holder.id());
                test.assertTrue(slots.subList(3, 28).stream().allMatch(slot -> slot.isEmpty())
                        && machine.getFluidTanks(null).getFirst().isEmpty() && machine.getChemicalTanks(null).getFirst().isEmpty(),
                        "Incorrect consumption for " + holder.id());
            }
        });
    }

    @GameTest(template = "empty")
    public static void cognitiumAndXpCrystalRecipes(GameTestHelper test) {
        var condenser = place(test, AMEMachines.ASTRAL_INFUSING_CONDENSENTRATOR, 0);
        condenser.getGasTank().setStack(AMEGases.AIR.asStack(16));
        condenser.getInfusionTank().setStack(AMEInfuseTypes.XP.asStack(128_000));
        condenser.getEnergyContainer().setEnergy(condenser.getEnergyContainer().getMaxEnergy());
        var chamber = place(test, AMEMachines.ASTRAL_PRC, 1);
        var slots = chamber.getInventorySlots(null);
        test.startSequence().thenWaitUntil(() -> {
            var fluid = condenser.getOutputTank().getFluid();
            test.assertTrue(fluid.is(RegisterFluids.COGNITIUM_SOURCE.get()) && fluid.getAmount() == 16_000,
                    "Expected 16 buckets of Cognitium, got " + fluid);
            test.assertTrue(condenser.getGasTank().isEmpty() && condenser.getInfusionTank().isEmpty(), "Incorrect XP cost");
        }).thenExecute(() -> {
            slots.getFirst().setStack(new ItemStack(Items.COBBLESTONE));
            chamber.getInputGasTank().setStack(AMEGases.UTILITY_GAS.asStack(100));
            chamber.getFluidTank().setStack(condenser.getOutputTank().extract(16_000, Action.EXECUTE, AutomationType.EXTERNAL));
            chamber.getEnergyContainer().setEnergy(chamber.getEnergyContainer().getMaxEnergy());
        }).thenWaitUntil(() -> {
            test.assertTrue(ItemStack.matches(slots.get(1).getStack(), AMEItems.XP_CRYSTAL.asStack()), "Missing XP crystal");
            test.assertTrue(slots.getFirst().isEmpty() && chamber.getFluidTank().isEmpty() && chamber.getInputGasTank().isEmpty(),
                    "Incorrect reaction inputs");
            test.assertValueEqual(chamber.getOutputGasTank().getStack(), AMEGases.UTILITY_GAS.asStack(100), "Returned utility gas");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void machineDropsPreserveContents(GameTestHelper test) {
        var basinType = AMEDynamics.BASINS.get(AMEDynamics.Tier.ESSENTIAL);
        var basin = place(test, basinType, 0);
        basin.getComponent().addUpgrades(Upgrade.SPEED, 2);
        basin.energy().setEnergy(11);
        basin.inputTank().setStack(new FluidStack(Fluids.WATER, 255));
        basin.getInventorySlots(null).getFirst().setStack(new ItemStack(Items.BLUE_TERRACOTTA, 2));
        var restored = place(test, basinType, 1, drop(test, basin));
        test.assertValueEqual(restored.energy().getEnergy(), 11L, "Stored energy");
        test.assertValueEqual(restored.inputTank().getFluidAmount(), 255, "Stored water");
        test.assertValueEqual(restored.getComponent().getUpgrades(Upgrade.SPEED), 2, "Stored speed upgrades");
        test.assertTrue(ItemStack.matches(restored.getInventorySlots(null).getFirst().getStack(),
                new ItemStack(Items.BLUE_TERRACOTTA, 2)), "Stored input");

        var morphType = AMECognition.METAMORPHERS.get(AMECognition.Tier.ENCHANTED);
        var morph = place(test, morphType, 2);
        morph.tank().setStack(new FluidStack(RegisterFluids.COGNITIUM_SOURCE.get(), 1234));
        var restoredMorph = place(test, morphType, 3, drop(test, morph));
        test.assertValueEqual(restoredMorph.tank().getFluidAmount(), 1234, "Stored Cognitium");

        var reactor = place(test, AMETheValine.REACTOR, 4);
        reactor.energy().setEnergy(10_000_000_000L);
        var recipe = test.getLevel().getRecipeManager().getAllRecipesFor(AMETheValine.RECIPES.get()).getFirst().value();
        var fuel = recipe.leftInput().getRepresentations().getFirst();
        reactor.getChemicalTanks(null).getFirst().setStack(fuel.copy());
        var restoredReactor = place(test, AMETheValine.REACTOR, 5, drop(test, reactor));
        test.assertValueEqual(restoredReactor.energy().getEnergy(), 10_000_000_000L, "Stored reactor energy");
        test.assertValueEqual(restoredReactor.getChemicalTanks(null).getFirst().getStack(), fuel, "Stored reactor fuel");
        test.succeed();
    }

    private static ItemStack drop(GameTestHelper test, TileEntityMekanism machine) {
        return Block.getDrops(machine.getBlockState(), test.getLevel(), machine.getBlockPos(), machine).getFirst();
    }
}
