package astral_mekanism.generalrecipe.lookup.cache.type;

import mekanism.api.recipes.ingredients.FluidStackIngredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidGeneralInputCache<RECIPE extends Recipe<?>> extends BaseGeneralInputCache<Fluid,FluidStack,FluidStackIngredient,RECIPE> {

    @Override
    public boolean mapInputs(RECIPE recipe, FluidStackIngredient inputIngredient) {
        if (!inputIngredient.ingredient().ingredient().isSimple()) {
            return true;
        }
        for (FluidStack stack : inputIngredient.getRepresentations()) {
            if (!stack.isEmpty()) {
                addInputCache(stack.getFluid(), recipe);
            }
        }
        return false;
    }

    @Override
    public boolean isEmpty(FluidStack input) {
        return input.isEmpty();
    }

    @Override
    protected Fluid createKey(FluidStack stack) {
        return stack.getFluid();
    }
    
}
