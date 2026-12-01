package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.Comparator;

import com.mojang.logging.LogUtils;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.normalmachine.BEInterstellarAntineutronicMatterReconstructionApparatus;
import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import astral_mekanism.registries.AMEMachines;
import astral_mekanism.registries.AMERecipeTypes;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class ReconstructionRecipeMatrixGameTests {

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void shortReconstructionRecipesFirstHalf(GameTestHelper test) {
        checkRecipes(test, false, 0);
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void shortReconstructionRecipesSecondHalf(GameTestHelper test) {
        checkRecipes(test, false, 1);
    }

    @GameTest(template = "empty", timeoutTicks = 4_040)
    public static void longReconstructionRecipesCompleteWithoutSpeedUpgrades(GameTestHelper test) {
        checkRecipes(test, true, 0);
    }

    private static void checkRecipes(GameTestHelper test, boolean longRecipes, int batch) {
        var recipes = test.getLevel().getRecipeManager().getAllRecipesFor(AMERecipeTypes.RECONSTRUCTION.get())
                .stream().filter(holder -> AMEConstants.MODID.equals(holder.id().getNamespace()))
                .filter(holder -> (holder.value().getDuration() > 4) == longRecipes)
                .sorted(Comparator.comparing(RecipeHolder::id)).toList();
        int step = longRecipes ? 1 : 2;
        var cases = new ArrayList<ProcessingCase>();
        for (int index = batch; index < recipes.size(); index += step) {
            int position = cases.size();
            test.assertTrue(position < 50, "Too many reconstruction recipes for the test structure");
            // Leave air between machines so the automatic chemical output cannot feed another fixture.
            var pos = new BlockPos(1 + 2 * (position % 5), 1 + 2 * (position / 25), 1 + 2 * (position / 5 % 5));
            cases.add(startRecipe(test, pos, recipes.get(index)));
        }
        test.assertTrue(!cases.isEmpty(), "No reconstruction recipes selected for the test");
        test.startSequence().thenWaitUntil(() -> {
            for (var processing : cases) {
                processing.check(test);
            }
        }).thenExecute(() -> LogUtils.getLogger().info("Processed {} AME reconstruction recipes on real machines ({})",
                cases.size(), longRecipes ? "long" : "short batch " + (batch + 1))).thenSucceed();
    }

    private static ProcessingCase startRecipe(GameTestHelper test, BlockPos pos, RecipeHolder<ReconstructionRecipe> holder) {
        var recipe = holder.value();
        var id = holder.id();
        test.assertTrue(!recipe.isIncomplete(), id + " has an ingredient with no matching instances");
        var itemInput = recipe.getInputSolid().getRepresentations().getFirst().copy();
        var fluidInput = recipe.getInputFluid().getRepresentations().getFirst().copy();
        var chemicalInput = recipe.getInputGas().getRepresentations().getFirst().copy();

        test.setBlock(pos, AMEMachines.INTERSTELLAR_POSITRONIC_MATTER_RECONSTRUCTION_APPARATUS.getBlock());
        BEInterstellarAntineutronicMatterReconstructionApparatus machine = test.getBlockEntity(pos);
        test.assertTrue(machine.getInventorySlots(null).getFirst()
                .insertItem(itemInput, Action.EXECUTE, AutomationType.MANUAL).isEmpty(), id + " rejected " + itemInput);
        test.assertTrue(machine.getFluidTank().insert(fluidInput, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                id + " rejected " + fluidInput);
        test.assertTrue(machine.getInputGasTank().insert(chemicalInput, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                id + " rejected " + chemicalInput);
        test.assertTrue(machine.getRecipe(0) == recipe, id + " was not selected for its declared inputs");

        var energy = machine.getEnergyContainer();
        energy.insert(energy.getMaxEnergy(), Action.EXECUTE, AutomationType.INTERNAL);
        test.assertTrue(energy.getEnergy() > 0, id + " rejected power");
        return new ProcessingCase(id, machine, recipe, recipe.getItemNotConsumed() ? itemInput : ItemStack.EMPTY,
                energy.getEnergy());
    }

    private record ProcessingCase(ResourceLocation id, BEInterstellarAntineutronicMatterReconstructionApparatus machine,
            ReconstructionRecipe recipe, ItemStack remainingItem, long initialEnergy) {

        private void check(GameTestHelper test) {
            var slots = machine.getInventorySlots(null);
            var item = slots.get(1).getStack();
            var expectedItem = recipe.getOutputItem();
            test.assertTrue(ItemStack.matches(item, expectedItem), id + " produced " + item + ", expected " + expectedItem);
            var chemical = machine.getOutputGasTank().getStack();
            var expectedChemical = recipe.getOutputGas();
            test.assertTrue(ChemicalStack.isSameChemical(chemical, expectedChemical)
                    && chemical.getAmount() == expectedChemical.getAmount(),
                    id + " produced " + chemical + ", expected " + expectedChemical);
            test.assertTrue(ItemStack.matches(slots.getFirst().getStack(), remainingItem),
                    id + " did not consume or preserve its item input as specified");
            test.assertTrue(machine.getFluidTank().isEmpty() && machine.getInputGasTank().isEmpty(),
                    id + " did not consume both fluid and chemical inputs");
            test.assertTrue(machine.getEnergyContainer().getEnergy() < initialEnergy, id + " did not consume energy");
        }
    }
}
