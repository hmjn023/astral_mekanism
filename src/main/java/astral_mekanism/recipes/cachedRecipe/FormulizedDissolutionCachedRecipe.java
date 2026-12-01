package astral_mekanism.recipes.cachedRecipe;

import java.util.function.BooleanSupplier;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ChemicalDissolutionRecipe;
import mekanism.api.recipes.cache.TwoInputCachedRecipe;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import net.minecraft.world.item.ItemStack;

public class FormulizedDissolutionCachedRecipe
        extends TwoInputCachedRecipe<ItemStack, ChemicalStack, ChemicalStack, ChemicalDissolutionRecipe> {

    public FormulizedDissolutionCachedRecipe(ChemicalDissolutionRecipe recipe, BooleanSupplier recheckAllErrors,
            IInputHandler<ItemStack> inputHandler, IInputHandler<ChemicalStack> secondaryInputHandler,
            IOutputHandler<ChemicalStack> outputHandler, int multiply) {
        super(recipe, recheckAllErrors, inputHandler, secondaryInputHandler, outputHandler, recipe::getItemInput,
                () -> IngredientCreatorAccess.chemicalStack().from(recipe.getChemicalInput().ingredient(),
                        Math.multiplyExact(recipe.getChemicalInput().amount(), multiply)),
                recipe::getOutput, ItemStack::isEmpty, ChemicalStack::isEmpty, ChemicalStack::isEmpty);
    }

}
