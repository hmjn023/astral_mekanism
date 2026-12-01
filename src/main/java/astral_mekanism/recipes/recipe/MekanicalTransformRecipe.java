package astral_mekanism.recipes.recipe;

import java.util.Collections;
import java.util.List;

import astral_mekanism.recipes.output.ItemFluidOutput;
import astral_mekanism.util.AMEInterface.PentaPredicate;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

public abstract class MekanicalTransformRecipe extends MekanismRecipe<MekanicalTransformRecipe.Input>
        implements PentaPredicate<ItemStack, ItemStack, ItemStack, FluidStack, FluidStack> {

    private final ItemStackIngredient inputItemA;
    private final ItemStackIngredient inputItemB;
    private final ItemStackIngredient inputItemC;
    private final FluidStackIngredient inputFluidA;
    private final FluidStackIngredient inputFluidB;
    private final ItemFluidOutput output;

    private final boolean itemAIsCatalyst;
    private final boolean itemBIsCatalyst;
    private final boolean itemCIsCatalyst;
    private final boolean fluidAIsCatalyst;
    private final boolean fluidBIsCatalyst;

    protected MekanicalTransformRecipe(ItemStackIngredient inputItemA,
            ItemStackIngredient inputItemB,
            ItemStackIngredient inputItemC,
            FluidStackIngredient inputFluidA,
            FluidStackIngredient inputFluidB,
            ItemFluidOutput output,
            boolean itemAIsCatalyst,
            boolean itemBIsCatalyst,
            boolean itemCIsCatalyst,
            boolean fluidAIsCatalyst,
            boolean fluidBIsCatalyst) {
        this.inputItemA = inputItemA;
        this.inputItemB = inputItemB;
        this.inputItemC = inputItemC;
        this.inputFluidA = inputFluidA;
        this.inputFluidB = inputFluidB;
        this.output = output;
        this.itemAIsCatalyst = itemAIsCatalyst;
        this.itemBIsCatalyst = itemBIsCatalyst;
        this.itemCIsCatalyst = itemCIsCatalyst;
        this.fluidAIsCatalyst = fluidAIsCatalyst;
        this.fluidBIsCatalyst = fluidBIsCatalyst;
    }

    public ItemFluidOutput getOutput() {
        return output.copy();
    }

    @Override
    public boolean matches(Input input, Level level) {
        return test(input.itemA(), input.itemB(), input.itemC(), input.fluidA(), input.fluidB());
    }

    @Override
    public boolean test(ItemStack ia, ItemStack ib, ItemStack ic, FluidStack fa, FluidStack fb) {
        return inputItemA.test(ia) && inputItemB.test(ib) && inputItemC.test(ic)
                && inputFluidA.test(fa) && inputFluidB.test(fb);
    }

    public boolean anotherTest(ItemStack ia, ItemStack ib, ItemStack ic, FluidStack fa, FluidStack fb) {
        return (ia.isEmpty() || inputItemA.testType(ia))
                && (ib.isEmpty() || inputItemB.testType(ib))
                && (ic.isEmpty() || inputItemC.testType(ic))
                && (fa.isEmpty() || inputFluidA.testType(fa))
                && (fb.isEmpty() || inputFluidB.testType(fb));
    }

    @Override
    public boolean isIncomplete() {
        return inputItemA.hasNoMatchingInstances() ||
                inputItemB.hasNoMatchingInstances() ||
                inputItemC.hasNoMatchingInstances() ||
                inputFluidA.hasNoMatchingInstances() ||
                inputFluidB.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        inputItemA.logMissingTags();
        inputItemB.logMissingTags();
        inputItemC.logMissingTags();
        inputFluidA.logMissingTags();
        inputFluidB.logMissingTags();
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

    public FluidStackIngredient getInputFluidA() {
        return inputFluidA;
    }

    public FluidStackIngredient getInputFluidB() {
        return inputFluidB;
    }

    public boolean isItemACatalyst() {
        return itemAIsCatalyst;
    }

    public boolean isItemBCatalyst() {
        return itemBIsCatalyst;
    }

    public boolean isItemCCatalyst() {
        return itemCIsCatalyst;
    }

    public boolean isFluidACatalyst() {
        return fluidAIsCatalyst;
    }

    public boolean isFluidBCatalyst() {
        return fluidBIsCatalyst;
    }

    public List<ItemFluidOutput> getOutputDefinition() {
        return Collections.singletonList(output);
    }

    public record Input(ItemStack itemA, ItemStack itemB, ItemStack itemC, FluidStack fluidA,
            FluidStack fluidB) implements RecipeInput {

        @Override
        public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> itemA;
                case 1 -> itemB;
                case 2 -> itemC;
                default -> throw new IndexOutOfBoundsException(index);
            };
        }

        @Override
        public int size() {
            return 3;
        }
    }
}
