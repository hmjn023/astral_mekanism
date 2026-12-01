package astral_mekanism.recipes.recipe;

import java.util.Collections;
import java.util.List;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.TriPredicate;
import net.neoforged.neoforge.fluids.FluidStack;

public abstract class AstralCraftingRecipe extends MekanismRecipe<AstralCraftingRecipe.Input>
        implements TriPredicate<ItemStack[], FluidStack, ChemicalStack> {

    public static final int SLOT_COUNT = 25;

    private final ItemStackIngredient[] inputItems;
    private final FluidStackIngredient inputFluid;
    private final ChemicalStackIngredient inputGas;
    private final ItemStack output;

    protected AstralCraftingRecipe(
            ItemStackIngredient[] inputItems,
            FluidStackIngredient inputFluid,
            ChemicalStackIngredient inputGas,
            ItemStack output) {
        this.inputItems = new ItemStackIngredient[SLOT_COUNT];
        for (int i = 0; i < SLOT_COUNT; i++) {
            this.inputItems[i] = inputItems[i % inputItems.length];
        }

        this.inputFluid = inputFluid;
        this.inputGas = inputGas;
        this.output = output;
    }

    public ItemStack getOutput(ItemStack[] t, FluidStack f, ChemicalStack g) {
        return getOutput();
    }

    public ItemStack getOutput() {
        return output.copy();
    }

    @Override
    public boolean matches(Input input, Level level) {
        return test(input.items(), input.fluid(), input.chemical());
    }

    @Override
    public boolean test(ItemStack[] t, FluidStack f, ChemicalStack g) {
        if (t == null || t.length == 0 || f == null || g == null) {
            return false;
        }

        if (!inputFluid.test(f) || !inputGas.test(g)) {
            return false;
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!inputItems[i].test(t[i % t.length])) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isIncomplete() {
        if (inputFluid.hasNoMatchingInstances() || inputGas.hasNoMatchingInstances()) {
            return true;
        }

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (inputItems[i].hasNoMatchingInstances()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void logMissingTags() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            inputItems[i].logMissingTags();
        }
        inputFluid.logMissingTags();
        inputGas.logMissingTags();
    }

    public ItemStackIngredient[] getInputItems() {
        return inputItems;
    }

    public ItemStackIngredient getInputItem(int index) {
        return inputItems[index % SLOT_COUNT];
    }

    public FluidStackIngredient getInputFluid() {
        return inputFluid;
    }

    public ChemicalStackIngredient getInputGas() {
        return inputGas;
    }

    public List<ItemStack> getOutputDefinition() {
        return Collections.singletonList(output.copy());
    }

    public record Input(ItemStack[] items, FluidStack fluid, ChemicalStack chemical) implements RecipeInput {

        @Override
        public ItemStack getItem(int index) {
            return items[index];
        }

        @Override
        public int size() {
            return items.length;
        }
    }
}
