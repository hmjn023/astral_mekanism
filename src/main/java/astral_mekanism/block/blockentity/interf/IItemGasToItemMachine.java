package astral_mekanism.block.blockentity.interf;

import java.util.List;

import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.recipes.ItemStackChemicalToItemStackRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.lib.Color;
import mekanism.common.recipe.lookup.IDoubleRecipeLookupHandler.ItemChemicalRecipeLookupHandler;
import mekanism.common.tile.base.TileEntityMekanism;

public interface IItemGasToItemMachine<BE extends TileEntityMekanism & IItemGasToItemMachine<BE, RECIPE>, RECIPE extends ItemStackChemicalToItemStackRecipe>
        extends IEnergizedMachine, ItemChemicalRecipeLookupHandler<RECIPE> {

    public static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(RecipeError.NOT_ENOUGH_ENERGY,
            RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_SECONDARY_INPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    public IChemicalTank getInputTank();

    public default Color getColor() {
        return getInputTank().isEmpty() ? Color.WHITE : Color.rgb(getInputTank().getStack().getChemicalTint());
    }

    public long getEnergyUsage();
}
