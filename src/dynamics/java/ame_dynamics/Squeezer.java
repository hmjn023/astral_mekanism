package ame_dynamics;

import java.util.List;

import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.core.recipe.type.RecipeMechanicalSqueezer;
import org.cyclops.integrateddynamics.core.recipe.type.RecipeSqueezer.IngredientChance;
import org.jetbrains.annotations.Nullable;

import ame_dynamics.AMEDynamics.Tier;
import astral_mekanism.generalrecipe.GeneralRecipeType;
import astral_mekanism.generalrecipe.cachedrecipe.GeneralCachedRecipe;
import astral_mekanism.generalrecipe.lookup.cache.recipe.SingleInputGeneralRecipeCache.GeneralSingleItem;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public final class Squeezer extends DynamicsMachine<RecipeMechanicalSqueezer> {
    private static final GeneralRecipeType<CraftingInput, RecipeMechanicalSqueezer, GeneralSingleItem<RecipeMechanicalSqueezer>>
            RECIPES = new GeneralRecipeType<>(RegistryEntries.RECIPETYPE_MECHANICAL_SQUEEZER.get(),
                    RegistryEntries.RECIPETYPE_MECHANICAL_SQUEEZER.getId(),
                    type -> new GeneralSingleItem<>(type,
                            recipe -> IngredientCreatorAccess.item().from(recipe.getInputIngredient()),
                            (stack, recipe) -> recipe.getInputIngredient().test(stack))) {
                @Override
                protected boolean isNotRecipeIncomplete(RecipeMechanicalSqueezer recipe) {
                    // Integrated Dynamics exposes the ingredient separately from vanilla getIngredients().
                    return !recipe.getInputIngredient().isEmpty();
                }
            };

    Squeezer(Holder<Block> block, BlockPos pos, BlockState state, Tier tier) {
        super(block, pos, state, tier);
        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.FLUID, fluidOutput, RelativeSide.values());
    }

    @Override
    protected InputInventorySlot createInput(IContentsListener listener) {
        return InputInventorySlot.at(stack -> findRecipe(level, stack) != null, listener, 64, 17);
    }

    @Override
    protected List<IInventorySlot> outputSlots(IContentsListener listener) {
        return List.of(OutputInventorySlot.at(listener, 116, 17), OutputInventorySlot.at(listener, 116, 35),
                OutputInventorySlot.at(listener, 116, 53));
    }

    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener, IContentsListener recipeListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(fluidOutput = BasicFluidTank.output(Integer.MAX_VALUE, listener));
        return builder.build();
    }

    @Override
    public GeneralRecipeType<CraftingInput, RecipeMechanicalSqueezer, GeneralSingleItem<RecipeMechanicalSqueezer>> getRecipeType() {
        return RECIPES;
    }

    public static @Nullable RecipeMechanicalSqueezer findRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CraftingInput input = CraftingInput.of(1, 1, List.of(stack));
        return RECIPES.getInputCache().findTypeBasedRecipe(level, stack, recipe -> recipe.matches(input, level));
    }

    @Override
    public @Nullable RecipeMechanicalSqueezer getRecipe(int cacheIndex) {
        return findRecipe(level, input.getStack());
    }

    @Override
    protected int duration(RecipeMechanicalSqueezer recipe) {
        return recipe.getDuration();
    }

    @Override
    protected GeneralCachedRecipe<RecipeMechanicalSqueezer> processing(RecipeMechanicalSqueezer recipe) {
        return new Squeezing(recipe);
    }

    private final class Squeezing extends GeneralCachedRecipe<RecipeMechanicalSqueezer> {
        private final ItemStack ingredient = input.getStack().copyWithCount(1);
        private final List<IngredientChance> products;
        private final FluidStack fluid;
        private final List<IOutputHandler<ItemStack>> itemHandlers = outputs.stream()
                .map(slot -> OutputHelper.getOutputHandler(slot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE)).toList();
        private final IOutputHandler<FluidStack> fluidHandler =
                OutputHelper.getOutputHandler(fluidOutput, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);

        Squeezing(RecipeMechanicalSqueezer recipe) {
            super(recipe, recheckAllRecipeErrors);
            // Facades and other component-dependent recipes calculate outputs from the actual input.
            products = recipe.assemble(ingredient);
            fluid = recipe.getOutputFluid().orElse(FluidStack.EMPTY);
        }

        @Override
        public boolean isInputValid() {
            return !input.isEmpty() && ItemStack.isSameItemSameComponents(ingredient, input.getStack());
        }

        @Override
        protected void calculateOperationsThisTick(OperationTracker tracker) {
            super.calculateOperationsThisTick(tracker);
            if (!isInputValid()) {
                tracker.mismatchedRecipe();
                return;
            }
            if (products.size() > outputs.size() || products.isEmpty() && fluid.isEmpty()) {
                tracker.resetProgress(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
                return;
            }
            tracker.updateOperations(input.getCount());
            for (int i = 0; i < products.size(); i++) {
                IngredientChance product = products.get(i);
                if (product.getChance() > 0) {
                    ItemStack stack = product.getIngredientFirst();
                    if (stack.isEmpty()) {
                        tracker.resetProgress(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
                        return;
                    }
                    // Reserve space for every successful roll before consuming any of the batch.
                    itemHandlers.get(i).calculateOperationsCanSupport(tracker, stack);
                }
            }
            if (!fluid.isEmpty()) {
                fluidHandler.calculateOperationsCanSupport(tracker, fluid);
            }
        }

        @Override
        protected void finishProcessing(int operations) {
            input.shrinkStack(operations, Action.EXECUTE);
            for (int i = 0; i < products.size(); i++) {
                IngredientChance product = products.get(i);
                int successes = operations;
                if (product.getChance() < 1) {
                    successes = 0;
                    for (int roll = 0; roll < operations; roll++) {
                        if (level.random.nextFloat() < product.getChance()) {
                            successes++;
                        }
                    }
                }
                if (successes > 0) {
                    itemHandlers.get(i).handleOutput(product.getIngredientFirst(), successes);
                }
            }
            if (!fluid.isEmpty()) {
                fluidHandler.handleOutput(fluid, operations);
            }
        }
    }
}
