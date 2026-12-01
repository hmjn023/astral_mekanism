package astral_mekanism.block.blockentity.astralmachine;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.block.blockentity.prefab.BEDoubleItemToItemRecipeMachine;
import mekanism.api.inventory.IInventorySlot;
import net.minecraft.core.Holder;
import mekanism.api.recipes.CombinerRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.DoubleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.crafting.RecipeInput;

public class BEAstralCombiner extends BEDoubleItemToItemRecipeMachine {

    public BEAstralCombiner(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    public @NotNull IMekanismRecipeTypeProvider<RecipeInput, CombinerRecipe, DoubleItem<CombinerRecipe>> getRecipeType() {
        return MekanismRecipeType.COMBINING;
    }

    @Override
    protected IInputHandler<ItemStack> createMainInputHandler(IInventorySlot slot, RecipeError notEnoughError) {
        return InputHelper.getInputHandler(slot, notEnoughError);
    }

    @Override
    protected IInputHandler<ItemStack> createExtraInputHandler(IInventorySlot slot, RecipeError notEnoughError) {
        return InputHelper.getInputHandler(slot, notEnoughError);
    }

    @Override
    protected int getBaselineMaxOperations() {
        return Integer.MAX_VALUE;
    }

    @Override
    public String getJEI() {
        return "mekanism:combiner";
    }

}
