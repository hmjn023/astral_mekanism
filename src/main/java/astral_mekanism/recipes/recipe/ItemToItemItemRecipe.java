package astral_mekanism.recipes.recipe;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.recipes.output.DoubleItemOutput;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public abstract class ItemToItemItemRecipe extends MekanismRecipe<SingleRecipeInput> implements Predicate<@NotNull ItemStack> {

    private final ItemStackIngredient inputItem;
    private final ItemStack outputItemA;
    private final ItemStack outputItemB;

    protected ItemToItemItemRecipe(ItemStackIngredient inputItem, ItemStack outputA,
            ItemStack outputB) {
        this.inputItem = inputItem;
        this.outputItemA = outputA.copy();
        this.outputItemB = outputB.copy();
    }

    public DoubleItemOutput getOutput(ItemStack input){
        return new DoubleItemOutput(outputItemA.copy(), outputItemB.copy());
    }

    public ItemStackIngredient getInput(){
        return inputItem;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return test(input.item());
    }

    @Override
    public boolean test(ItemStack input) {
        return inputItem.test(input);
    }

    @Override
    public boolean isIncomplete() {
        return inputItem.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        inputItem.logMissingTags();
    }

    public List<DoubleItemOutput> getOutputDefinition(){
        return Collections.singletonList(new DoubleItemOutput(outputItemA, outputItemB));
    }

}
