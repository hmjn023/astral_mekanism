package astral_mekanism.recipes.lookup;

import java.util.Arrays;

import astral_mekanism.recipes.inputRecipeCache.AstralCraftingRecipeCache;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.common.recipe.lookup.IRecipeLookupHandler.IRecipeTypedLookupHandler;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public interface AstralCraftingRecipeLookUpHandler
        extends IRecipeTypedLookupHandler<AstralCraftingRecipe, AstralCraftingRecipeCache> {

    default boolean containsInputItem(ItemStack input, int index) {
        return this.getRecipeType().getInputCache().containsInputItem(this.getLevel(), input, index);
    }

    default boolean containsInputFluid(FluidStack input) {
        return this.getRecipeType().getInputCache().containsInputFluid(this.getLevel(), input);
    }

    default boolean containsInputGas(ChemicalStack input) {
        return this.getRecipeType().getInputCache().containsInputGas(this.getLevel(), input);
    }

    default boolean containsInputGas(Chemical input) {
        return this.getRecipeType().getInputCache().containsInputGas(this.getLevel(), input);
    }

    default boolean containsInputItemOther(ItemStack input, int index,
            ItemStack[] inputItems, FluidStack inputFluid, ChemicalStack inputGas) {
        return this.getRecipeType().getInputCache().containsInputItemOther(this.getLevel(), input, index,
                inputItems, inputFluid,
                inputGas);
    }

    default boolean containsInputFluidOther(FluidStack input,
            ItemStack[] inputItems, ChemicalStack inputGas) {
        return this.getRecipeType().getInputCache().containsInputFluidOther(this.getLevel(), input, inputItems,
                inputGas);
    }

    default boolean containsInputGasOther(ChemicalStack input,
            ItemStack[] inputItems, FluidStack inputFluid) {
        return this.getRecipeType().getInputCache().containsInputGasOther(this.getLevel(), input, inputItems,
                inputFluid);
    }

    default boolean containsInputGasOther(Chemical input,
            ItemStack[] inputItems, FluidStack inputFluid) {
        return this.getRecipeType().getInputCache().containsInputGasOther(this.getLevel(), input.getStack(1),
                inputItems, inputFluid);
    }

    default AstralCraftingRecipe findFirstRecipe(ItemStack[] inputItems, FluidStack inputFluid,
            ChemicalStack inputGas) {
        return this.getRecipeType().getInputCache().findFirstRecipe(getLevel(), inputItems, inputFluid,
                inputGas);
    }

    default AstralCraftingRecipe findFirstRecipe(IInputHandler<ItemStack>[] itemInputHandlers,
            IInputHandler<FluidStack> fluidInputHandler, IInputHandler<ChemicalStack> gasInputHandler) {
        return this.findFirstRecipe(Arrays.stream(itemInputHandlers).map(i -> i.getInput()).toArray(ItemStack[]::new),
                fluidInputHandler.getInput(), gasInputHandler.getInput());
    }

}
