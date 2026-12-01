package astral_mekanism.longRecipe.handler;

import astral_mekanism.longRecipe.LongOperationTracker;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;

public interface IBoxedChemicalInputHandler {
    ChemicalStack getInput();

    ChemicalStack getRecipeInput(ChemicalStackIngredient recipeIngredient);

    void use(ChemicalStack recipeInput, long operations);

    void calculateOperationsCanSupport(LongOperationTracker tracker, ChemicalStack recipeInput, long usageMultiplier);
}
