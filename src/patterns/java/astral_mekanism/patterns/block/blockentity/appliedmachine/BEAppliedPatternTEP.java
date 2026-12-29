package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.List;
import java.util.Map;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedTEP;
import mekanism.api.IContentsListener;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.MekanismRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class BEAppliedPatternTEP extends BEAppliedPatternThermalMachine {
    public BEAppliedPatternTEP(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, false);
    }

    @Override
    protected long processingOperationsPerTick() {
        return BEAppliedTEP.evaporationOperationsPerTick(getHeatCapacitor().getTemperature());
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        var input = inputs.entrySet().iterator().next();
        if (!(input.getKey() instanceof AEFluidKey fluid)) {
            return null;
        }
        var sample = fluid.toStack((int) Math.min(input.getValue(), Integer.MAX_VALUE));
        for (var holder : level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.EVAPORATING.getRecipeType())) {
            var recipe = holder.value();
            var matching = recipe.getInput().getMatchingInstance(sample);
            if (matching.isEmpty()) {
                continue;
            }
            var output = recipe.getOutput(matching);
            if (output.isEmpty()) {
                continue;
            }
            var batch = matchBatch(inputs, Map.of(fluid, (long) matching.getAmount()),
                    List.of(new GenericStack(AEFluidKey.of(output), output.getAmount())), declaredOutputs, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    @Override
    protected BasicHeatCapacitor createHeatCapacitor(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature) {
        return BasicHeatCapacitor.create(MekanismConfig.general.evaporationHeatCapacity.get() * 18,
                ambientTemperature, listener);
    }
}
