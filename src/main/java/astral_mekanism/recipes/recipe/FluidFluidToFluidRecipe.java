package astral_mekanism.recipes.recipe;

import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

import org.jetbrains.annotations.NotNull;

import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.vanilla_input.FluidRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

public abstract class FluidFluidToFluidRecipe extends MekanismRecipe<FluidRecipeInput>
        implements BiPredicate<@NotNull FluidStack, @NotNull FluidStack> {

    protected FluidFluidToFluidRecipe(FluidStackIngredient inputFluidA,
            FluidStackIngredient inputFluidB, FluidStack outputFluid) {
        this.inputFluidA = inputFluidA;
        this.inputFluidB = inputFluidB;
        this.outputFluid = outputFluid.copy();
    }

    private final FluidStackIngredient inputFluidA;
    private final FluidStackIngredient inputFluidB;
    private final FluidStack outputFluid;

    @Override
    public boolean matches(FluidRecipeInput input, Level level) {
        return input.size() == 2 && test(input.getFluid(0), input.getFluid(1));
    }

    @Override
    public boolean test(FluidStack input1, FluidStack input2) {
        return (inputFluidA.test(input1) && inputFluidB.test(input2))
                || (inputFluidA.test(input2) && inputFluidB.test(input1));
    }

    public FluidStack getOutput(FluidStack input1, FluidStack input2) {
        return getOutput();
    }

    public FluidStack getOutput() {
        return outputFluid.copy();
    }

    public FluidStackIngredient getInputA() {
        return inputFluidA;
    }

    public FluidStackIngredient getInputB() {
        return inputFluidB;
    }

    public List<FluidStack> getOutputDefinition() {
        return Collections.singletonList(outputFluid);
    }

    @Override
    public boolean isIncomplete() {
        return inputFluidA.hasNoMatchingInstances() || inputFluidB.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        inputFluidA.logMissingTags();
        inputFluidB.logMissingTags();
    }

}
