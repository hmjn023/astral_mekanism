package astral_mekanism.recipes.recipe;

import java.util.List;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.PressurizedReactionRecipe.PressurizedReactionRecipeOutput;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.vanilla_input.ReactionRecipeInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.TriPredicate;
import net.neoforged.neoforge.fluids.FluidStack;

public abstract class ReconstructionRecipe extends MekanismRecipe<ReactionRecipeInput>
        implements TriPredicate<ItemStack, FluidStack, ChemicalStack> {

    private final ItemStackIngredient inputSolid;
    private final FluidStackIngredient inputFluid;
    private final ChemicalStackIngredient inputGas;
    private final long energyRequired;
    private final int duration;
    private final ItemStack outputItem;
    private final ChemicalStack outputGas;
    private final boolean itemNotConsumed;

    protected ReconstructionRecipe(ItemStackIngredient inputSolid, FluidStackIngredient inputFluid,
            ChemicalStackIngredient inputGas, long energyRequired, int duration, ItemStack outputItem,
            ChemicalStack outputGas, boolean itemNotConsumed) {
        this.inputSolid = inputSolid;
        this.inputFluid = inputFluid;
        this.inputGas = inputGas;
        this.energyRequired = energyRequired;
        this.duration = duration;
        this.outputItem = outputItem.copy();
        this.outputGas = outputGas.copy();
        this.itemNotConsumed = itemNotConsumed;
    }

    @Override
    public boolean matches(ReactionRecipeInput input, Level level) {
        return test(input.item(), input.fluid(), input.chemical());
    }

    @Override
    public boolean test(ItemStack item, FluidStack fluid, ChemicalStack chemical) {
        return inputSolid.test(item) && inputFluid.test(fluid) && inputGas.test(chemical);
    }

    @Override
    public boolean isIncomplete() {
        return inputSolid.hasNoMatchingInstances() || inputFluid.hasNoMatchingInstances() || inputGas.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        inputSolid.logMissingTags();
        inputFluid.logMissingTags();
        inputGas.logMissingTags();
    }

    public ItemStackIngredient getInputSolid() {
        return inputSolid;
    }

    public FluidStackIngredient getInputFluid() {
        return inputFluid;
    }

    public ChemicalStackIngredient getInputGas() {
        return inputGas;
    }

    public long getEnergyRequired() {
        return energyRequired;
    }

    public int getDuration() {
        return duration;
    }

    public ItemStack getOutputItem() {
        return outputItem.copy();
    }

    public ChemicalStack getOutputGas() {
        return outputGas.copy();
    }

    public PressurizedReactionRecipeOutput getOutput(ItemStack item, FluidStack fluid, ChemicalStack chemical) {
        return new PressurizedReactionRecipeOutput(getOutputItem(), getOutputGas());
    }

    public List<PressurizedReactionRecipeOutput> getOutputDefinition() {
        return List.of(new PressurizedReactionRecipeOutput(outputItem, outputGas));
    }

    public boolean getItemNotConsumed() {
        return itemNotConsumed;
    }
}
