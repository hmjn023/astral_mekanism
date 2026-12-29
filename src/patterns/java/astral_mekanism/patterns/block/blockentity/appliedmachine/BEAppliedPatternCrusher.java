package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.Map;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import mekanism.api.math.MathUtils;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.MekanismRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAppliedPatternCrusher extends BEAppliedPatternMachine {
    public BEAppliedPatternCrusher(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, MathUtils.multiplyClamped(MekanismConfig.usage.crusher.get(), 200));
    }

    @Override
    public int getInputSlotCount() {
        return 1;
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        var entry = inputs.entrySet().iterator().next();
        if (!(entry.getKey() instanceof AEItemKey key)) {
            return null;
        }
        var input = key.toStack((int) Math.min(entry.getValue(), Integer.MAX_VALUE));
        for (var recipeHolder : level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.CRUSHING.getRecipeType())) {
            var recipe = recipeHolder.value();
            if (recipe.test(input)) {
                var batch = matchBatch(inputs, Map.of(key, recipe.getInput().getNeededAmount(input)),
                        recipe.getOutput(input), declaredOutputs);
                if (batch != null) {
                    return batch;
                }
            }
        }
        return null;
    }
}
