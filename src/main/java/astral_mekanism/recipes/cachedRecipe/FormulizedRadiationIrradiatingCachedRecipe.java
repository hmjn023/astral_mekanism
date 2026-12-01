package astral_mekanism.recipes.cachedRecipe;

import java.util.function.BooleanSupplier;
import fixdol.mekanismelements.api.recipes.RadiationIrradiatingRecipe;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.cache.TwoInputCachedRecipe;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import net.minecraft.world.item.ItemStack;

public class FormulizedRadiationIrradiatingCachedRecipe
        extends TwoInputCachedRecipe<ItemStack, ChemicalStack, ChemicalStack, RadiationIrradiatingRecipe> {

    public FormulizedRadiationIrradiatingCachedRecipe(RadiationIrradiatingRecipe recipe,
            BooleanSupplier recheckAllErrors, IInputHandler<ItemStack> inputHandler,
            IInputHandler<ChemicalStack> secondaryInputHandler,
            IOutputHandler<ChemicalStack> outputHandler) {
        super(recipe, recheckAllErrors, inputHandler, secondaryInputHandler, outputHandler,
                recipe::getItemInput,
                () -> IngredientCreatorAccess.chemicalStack().from(recipe.getGasInput().ingredient(),
                        Math.multiplyExact(recipe.getGasInput().amount(), 25)),
                recipe::getOutput,
                ItemStack::isEmpty,
                ChemicalStack::isEmpty,
                ChemicalStack::isEmpty);
    }
}
