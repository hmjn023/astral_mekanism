package astral_mekanism.recipes.cachedRecipe;

import java.util.function.BooleanSupplier;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ItemStackChemicalToItemStackRecipe;
import mekanism.api.recipes.cache.TwoInputCachedRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.world.item.ItemStack;

public class FormulizedItemGasToItemCachedRecipe
        extends TwoInputCachedRecipe<ItemStack, ChemicalStack, ItemStack, ItemStackChemicalToItemStackRecipe> {

    public FormulizedItemGasToItemCachedRecipe(ItemStackChemicalToItemStackRecipe recipe,
            BooleanSupplier recheckAllErrors, IInputHandler<ItemStack> inputHandler,
            IInputHandler<ChemicalStack> secondaryInputHandler, IOutputHandler<ItemStack> outputHandler, int multiply) {
        super(recipe, recheckAllErrors, inputHandler, secondaryInputHandler, outputHandler, recipe::getItemInput,
                () -> IngredientCreatorAccess.chemicalStack().from(recipe.getChemicalInput().ingredient(),
                        Math.multiplyExact(recipe.getChemicalInput().amount(), multiply)),
                recipe::getOutput, ItemStack::isEmpty, ChemicalStack::isEmpty, ItemStack::isEmpty);
    }

}
