package ame_dynamics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.cyclops.cyclopscore.recipe.type.IInventoryFluid;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.core.recipe.type.RecipeMechanicalDryingBasin;
import org.jetbrains.annotations.Nullable;

import ame_dynamics.AMEDynamics.Tier;
import astral_mekanism.generalrecipe.GeneralRecipeType;
import astral_mekanism.generalrecipe.IUnifiedRecipeType;
import astral_mekanism.generalrecipe.cachedrecipe.GeneralCachedRecipe;
import astral_mekanism.generalrecipe.lookup.cache.recipe.GeneralInputRecipeCache;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.fluid.VariableCapacityFluidTank;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

public final class DryingBasin extends DynamicsMachine<RecipeMechanicalDryingBasin> {
    private static final GeneralRecipeType<IInventoryFluid, RecipeMechanicalDryingBasin, BasinCache> RECIPES =
            new GeneralRecipeType<>(RegistryEntries.RECIPETYPE_MECHANICAL_DRYING_BASIN.get(),
                    RegistryEntries.RECIPETYPE_MECHANICAL_DRYING_BASIN.getId(), BasinCache::new) {
                @Override
                protected boolean isNotRecipeIncomplete(RecipeMechanicalDryingBasin recipe) {
                    return recipe.getInputIngredient().isPresent() || recipe.getInputFluid().isPresent();
                }
            };

    private BasicFluidTank fluidInput;

    DryingBasin(Holder<Block> block, BlockPos pos, BlockState state, Tier tier) {
        super(block, pos, state, tier);
        AMESideConfig.setupIOConfig(configComponent, TransmissionType.FLUID, fluidInput, fluidOutput, RelativeSide.RIGHT);
    }

    @Override
    protected InputInventorySlot createInput(IContentsListener listener) {
        return InputInventorySlot.at(stack -> accepts(stack, fluidInput.getFluid()),
                stack -> accepts(stack, FluidStack.EMPTY), listener, 64, 17);
    }

    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener, IContentsListener recipeListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(fluidInput = VariableCapacityFluidTank.create(this::capacity,
                (stack, type) -> type == AutomationType.MANUAL,
                (stack, type) -> accepts(input.getStack(), stack),
                stack -> accepts(ItemStack.EMPTY, stack), recipeListener));
        builder.addTank(fluidOutput = BasicFluidTank.output(Integer.MAX_VALUE, listener));
        return builder.build();
    }

    private int capacity() {
        if (tier == Tier.ASTRAL) {
            return Integer.MAX_VALUE;
        }
        return tier == Tier.ENCHANTED ? MathUtils.clampToInt(5_000L * baselineMaxOperations) : 100_000;
    }

    public BasicFluidTank inputTank() {
        return fluidInput;
    }

    @Override
    public GeneralRecipeType<IInventoryFluid, RecipeMechanicalDryingBasin, BasinCache> getRecipeType() {
        return RECIPES;
    }

    private boolean accepts(ItemStack item, FluidStack fluid) {
        if (item.isEmpty() && fluid.isEmpty()) {
            return false;
        }
        return RECIPES.contains(level, recipe ->
                (item.isEmpty() || recipe.getInputIngredient().orElse(Ingredient.EMPTY).test(item))
                        && (fluid.isEmpty() || FluidStack.isSameFluidSameComponents(
                                recipe.getInputFluid().orElse(FluidStack.EMPTY), fluid)));
    }

    private static boolean matches(RecipeMechanicalDryingBasin recipe, ItemStack item, FluidStack fluid) {
        if (!recipe.getInputIngredient().orElse(Ingredient.EMPTY).test(item)) {
            return false;
        }
        FluidStack required = recipe.getInputFluid().orElse(FluidStack.EMPTY);
        return required.isEmpty() ? fluid.isEmpty()
                : fluid.getAmount() >= required.getAmount() && FluidStack.isSameFluidSameComponents(required, fluid);
    }

    @Override
    public @Nullable RecipeMechanicalDryingBasin getRecipe(int cacheIndex) {
        return findRecipe(level, input.getStack(), fluidInput.getFluid());
    }

    public static @Nullable RecipeMechanicalDryingBasin findRecipe(Level level, ItemStack stack, FluidStack fluid) {
        return RECIPES.getInputCache().find(level, stack, fluid);
    }

    @Override
    protected int duration(RecipeMechanicalDryingBasin recipe) {
        return recipe.getDuration();
    }

    @Override
    protected GeneralCachedRecipe<RecipeMechanicalDryingBasin> processing(RecipeMechanicalDryingBasin recipe) {
        return new Drying(recipe);
    }

    static final class BasinCache extends GeneralInputRecipeCache<RecipeMechanicalDryingBasin> {
        private final Map<Fluid, List<RecipeMechanicalDryingBasin>> byFluid = new HashMap<>();

        BasinCache(IUnifiedRecipeType<RecipeMechanicalDryingBasin, ?> type) {
            super(type);
        }

        @Override
        protected void initCache(List<RecipeMechanicalDryingBasin> recipes) {
            for (var recipe : recipes) {
                Fluid fluid = recipe.getInputFluid().orElse(FluidStack.EMPTY).getFluid();
                byFluid.computeIfAbsent(fluid, key -> new ArrayList<>()).add(recipe);
            }
        }

        @Override
        public void clear() {
            super.clear();
            byFluid.clear();
        }

        @Nullable
        RecipeMechanicalDryingBasin find(Level level, ItemStack item, FluidStack fluid) {
            initCacheIfNeeded(level);
            return findFirstRecipe(byFluid.get(fluid.getFluid()), recipe -> matches(recipe, item, fluid));
        }
    }

    private final class Drying extends GeneralCachedRecipe<RecipeMechanicalDryingBasin> {
        private final IOutputHandler<ItemStack> itemHandler =
                OutputHelper.getOutputHandler(outputs.getFirst(), RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
        private final IOutputHandler<FluidStack> fluidHandler =
                OutputHelper.getOutputHandler(fluidOutput, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
        private final int fluidCost;
        private final ItemStack item;
        private final FluidStack fluid;

        Drying(RecipeMechanicalDryingBasin recipe) {
            super(recipe, recheckAllRecipeErrors);
            fluidCost = recipe.getInputFluid().map(FluidStack::getAmount).orElse(0);
            item = recipe.getOutputItem().isPresent() ? recipe.getOutputItemFirst() : ItemStack.EMPTY;
            fluid = recipe.getOutputFluid().orElse(FluidStack.EMPTY);
        }

        @Override
        public boolean isInputValid() {
            return matches(recipe, input.getStack(), fluidInput.getFluid());
        }

        @Override
        protected void calculateOperationsThisTick(OperationTracker tracker) {
            super.calculateOperationsThisTick(tracker);
            if (!isInputValid()) {
                tracker.mismatchedRecipe();
                return;
            }
            if (item.isEmpty() && fluid.isEmpty()) {
                tracker.resetProgress(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
                return;
            }
            if (recipe.getInputIngredient().isPresent()) {
                tracker.updateOperations(input.getCount());
            }
            if (fluidCost > 0) {
                tracker.updateOperations(fluidInput.getFluidAmount() / fluidCost);
            }
            if (!item.isEmpty()) {
                itemHandler.calculateOperationsCanSupport(tracker, item);
            }
            if (!fluid.isEmpty()) {
                fluidHandler.calculateOperationsCanSupport(tracker, fluid);
            }
        }

        @Override
        protected void finishProcessing(int operations) {
            if (recipe.getInputIngredient().isPresent()) {
                input.shrinkStack(operations, Action.EXECUTE);
            }
            if (fluidCost > 0) {
                fluidInput.shrinkStack(fluidCost * operations, Action.EXECUTE);
            }
            if (!item.isEmpty()) {
                itemHandler.handleOutput(item, operations);
            }
            if (!fluid.isEmpty()) {
                fluidHandler.handleOutput(fluid, operations);
            }
        }
    }
}
