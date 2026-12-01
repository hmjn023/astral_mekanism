package astral_mekanism.recipe.builder;

import astral_mekanism.recipes.irecipe.ReconstructionIRecipe;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.datagen.recipe.MekanismRecipeBuilder;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;

public class ReconstructionRecipeBuilder extends MekanismRecipeBuilder<ReconstructionRecipeBuilder> {

    private final ItemStackIngredient inputSolid;
    private final FluidStackIngredient inputFluid;
    private final ChemicalStackIngredient inputGas;
    private final int duration;
    private final ItemStack outputItem;
    private final ChemicalStack outputGas;
    private long energyRequired;
    private boolean itemNotConsumed;

    protected ReconstructionRecipeBuilder(ItemStackIngredient inputSolid, FluidStackIngredient inputFluid,
            ChemicalStackIngredient inputGas, int duration, ItemStack outputItem, ChemicalStack outputGas) {
        this.inputSolid = inputSolid;
        this.inputFluid = inputFluid;
        this.inputGas = inputGas;
        this.duration = duration;
        this.outputItem = outputItem;
        this.outputGas = outputGas;
    }

    public static ReconstructionRecipeBuilder reconstruction(ItemStackIngredient inputSolid,
            FluidStackIngredient inputFluid, ChemicalStackIngredient inputGas, int duration,
            ItemStack outputItem, ChemicalStack outputGas) {
        return new ReconstructionRecipeBuilder(inputSolid, inputFluid, inputGas, duration, outputItem, outputGas);
    }

    public ReconstructionRecipeBuilder energyRequired(long energyRequired) {
        this.energyRequired = energyRequired;
        return this;
    }

    public ReconstructionRecipeBuilder setItemNotConsumed(boolean value) {
        this.itemNotConsumed = value;
        return this;
    }

    @Override
    protected ReconstructionIRecipe asRecipe() {
        return new ReconstructionIRecipe(inputSolid, inputFluid, inputGas, energyRequired, duration,
                outputItem, outputGas, itemNotConsumed);
    }
}
