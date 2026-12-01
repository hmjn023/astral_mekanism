package astral_mekanism.recipes.recipe;

import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.vanilla_input.BiChemicalRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

public abstract class GasInfusionToFluidRecipe extends MekanismRecipe<BiChemicalRecipeInput>
        implements BiPredicate<ChemicalStack, ChemicalStack> {

    private final ChemicalStackIngredient inputGas;
    private final ChemicalStackIngredient inputInfusion;
    private final FluidStack output;

    protected GasInfusionToFluidRecipe(ChemicalStackIngredient inputGas,
            ChemicalStackIngredient inputInfusion, FluidStack output) {
        this.inputGas = inputGas;
        this.inputInfusion = inputInfusion;
        this.output = output;
    }

    public ChemicalStackIngredient getGasInput() {
        return inputGas;
    }

    public ChemicalStackIngredient getInfusionInput() {
        return inputInfusion;
    }

    public List<FluidStack> getOutputDefinition() {
        return Collections.singletonList(output);
    }

    @Override
    public boolean matches(BiChemicalRecipeInput input, Level level) {
        return test(input.left(), input.right());
    }

    @Override
    public boolean test(ChemicalStack t, ChemicalStack u) {
        return inputGas.test(t) && inputInfusion.test(u);
    }

    @Override
    public boolean isIncomplete() {
        return inputGas.hasNoMatchingInstances() || inputInfusion.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        inputGas.logMissingTags();
        inputInfusion.logMissingTags();
    }

    public FluidStack getOutput() {
        return output.copy();
    }

}
