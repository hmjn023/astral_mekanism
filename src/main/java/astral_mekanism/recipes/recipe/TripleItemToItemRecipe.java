package astral_mekanism.recipes.recipe;

import java.util.Collections;
import java.util.List;

import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.TriPredicate;

public abstract class TripleItemToItemRecipe extends MekanismRecipe<RecipeInput>
        implements TriPredicate<ItemStack, ItemStack, ItemStack> {

    private final ItemStackIngredient inputItemA;
    private final ItemStackIngredient inputItemB;
    private final ItemStackIngredient inputItemC;
    private final ItemStack output;

    protected TripleItemToItemRecipe(
            ItemStackIngredient inputItemA,
            ItemStackIngredient inputItemB,
            ItemStackIngredient inputItemC,
            ItemStack output) {
        this.inputItemA = inputItemA;
        this.inputItemB = inputItemB;
        this.inputItemC = inputItemC;
        this.output = output;
    }

    public ItemStack getOutput(ItemStack a, ItemStack b, ItemStack c) {
        return output.copy();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return input.size() == 3 && test(input.getItem(0), input.getItem(1), input.getItem(2));
    }

    @Override
    public boolean test(ItemStack a, ItemStack b, ItemStack c) {
        return inputItemA.test(a) && inputItemB.test(b) && inputItemC.test(c);
    }

    @Override
    public boolean isIncomplete() {
        return inputItemA.hasNoMatchingInstances() || inputItemB.hasNoMatchingInstances()
                || inputItemC.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        inputItemA.logMissingTags();
        inputItemB.logMissingTags();
        inputItemC.logMissingTags();
    }

    public ItemStackIngredient getInputItemA() {
        return inputItemA;
    }

    public ItemStackIngredient getInputItemB() {
        return inputItemB;
    }

    public ItemStackIngredient getInputItemC() {
        return inputItemC;
    }

    public List<ItemStack> getOutputDefinition() {
        return Collections.singletonList(output);
    }

}
