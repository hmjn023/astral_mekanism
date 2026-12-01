package astral_mekanism.recipes.irecipe;

import astral_mekanism.registries.AMERecipeSerializers;
import astral_mekanism.registries.AMERecipeTypes;
import mekanism.api.recipes.basic.BasicItemStackToItemStackRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class ItemCompressingIRecipe extends BasicItemStackToItemStackRecipe {

    public ItemCompressingIRecipe(ItemStackIngredient input, ItemStack output) {
        super(input, output, AMERecipeTypes.ITEM_COMPRESSING.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AMERecipeSerializers.ITEM_COMPRESSING.get();
    }

}
