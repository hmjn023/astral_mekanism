package astral_mekanism.generalrecipe.lookup.cache.type;

import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

public class ItemGeneralInputCache<RECIPE extends Recipe<?>>
        extends BaseGeneralInputCache<Item, ItemStack, ItemStackIngredient, RECIPE> {

    @Override
    public boolean mapInputs(RECIPE recipe, ItemStackIngredient inputIngredient) {
        if (!inputIngredient.ingredient().ingredient().isSimple()) {
            return true;
        }
        for (ItemStack stack : inputIngredient.getRepresentations()) {
            if (!stack.isEmpty()) {
                addInputCache(stack.getItem(), recipe);
            }
        }
        return false;
    }

    @Override
    public boolean isEmpty(ItemStack input) {
        return input.isEmpty();
    }

    @Override
    protected Item createKey(ItemStack input) {
        return input.getItem();
    }

}
