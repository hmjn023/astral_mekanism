package astral_mekanism.recipes.irecipe;

import astral_mekanism.registries.AMERecipeSerializers;
import astral_mekanism.registries.AMERecipeTypes;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.basic.BasicChemicalToChemicalRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class AMEGasConversionIRecipe extends BasicChemicalToChemicalRecipe {

    public AMEGasConversionIRecipe(ChemicalStackIngredient input, ChemicalStack output) {
        super(input, output, AMERecipeTypes.GAS_CONVERSION.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AMERecipeSerializers.GAS_CONVERSION.get();
    }

}
