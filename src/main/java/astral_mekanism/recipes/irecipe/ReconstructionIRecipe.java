package astral_mekanism.recipes.irecipe;

import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import astral_mekanism.registries.AMERecipeSerializers;
import astral_mekanism.registries.AMERecipeTypes;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class ReconstructionIRecipe extends ReconstructionRecipe {

    public ReconstructionIRecipe(ItemStackIngredient inputSolid,
            FluidStackIngredient inputFluid, ChemicalStackIngredient inputGas, long energyRequired, int duration,
            ItemStack outputItem, ChemicalStack outputGas, boolean itemNotConsumed) {
        super(inputSolid, inputFluid, inputGas, energyRequired, duration, outputItem, outputGas, itemNotConsumed);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AMERecipeSerializers.RECONSTRUCTION.get();
    }

    @Override
    public RecipeType<?> getType() {
        return AMERecipeTypes.RECONSTRUCTION.get();
    }

}
