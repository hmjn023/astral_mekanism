package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.HashMap;
import java.util.Map;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.CombinerRecipe;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.MekanismRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAppliedPatternCombiner extends BEAppliedPatternMachine {
    public BEAppliedPatternCombiner(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, MathUtils.multiplyClamped(MekanismConfig.usage.combiner.get(), 200));
    }

    @Override
    public int getInputSlotCount() {
        return 2;
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        var keys = inputs.keySet().iterator();
        var firstKey = keys.next();
        var secondKey = keys.hasNext() ? keys.next() : firstKey;
        if (!(firstKey instanceof AEItemKey first) || !(secondKey instanceof AEItemKey second)) {
            return null;
        }
        for (var recipeHolder : level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.COMBINING.getRecipeType())) {
            var recipe = recipeHolder.value();
            var batch = matchRecipe(recipe, first, second, inputs, declaredOutputs);
            if (batch == null && !first.equals(second)) {
                batch = matchRecipe(recipe, second, first, inputs, declaredOutputs);
            }
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    private static Batch matchRecipe(CombinerRecipe recipe, AEItemKey mainKey, AEItemKey extraKey,
            Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        var main = mainKey.toStack();
        var extra = extraKey.toStack();
        long mainAmount = recipe.getMainInput().getNeededAmount(main);
        long extraAmount = recipe.getExtraInput().getNeededAmount(extra);
        if (mainAmount <= 0 || mainAmount > Integer.MAX_VALUE || extraAmount <= 0 || extraAmount > Integer.MAX_VALUE) {
            return null;
        }
        main.setCount((int) mainAmount);
        extra.setCount((int) extraAmount);
        if (!recipe.test(main, extra)) {
            return null;
        }
        var required = new HashMap<AEKey, Long>();
        required.put(mainKey, mainAmount);
        required.merge(extraKey, extraAmount, Long::sum);
        return matchBatch(inputs, required, recipe.getOutput(main, extra), declaredOutputs);
    }
}
