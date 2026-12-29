package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.List;
import java.util.Map;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import astral_mekanism.block.blockentity.basemachine.BEAMEMelter;
import fr.iglee42.evolvedmekanism.registries.EMRecipeType;
import mekanism.api.IContentsListener;
import mekanism.api.heat.HeatAPI;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class BEAppliedPatternThermalizer extends BEAppliedPatternThermalMachine {
    public BEAppliedPatternThermalizer(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, true);
    }

    @Override
    protected BasicHeatCapacitor createHeatCapacitor(IContentsListener listener, CachedAmbientTemperature ambientTemperature) {
        return BasicHeatCapacitor.create(10, 5, 100, ambientTemperature, listener);
    }

    @Override
    protected long processingOperationsPerTick() {
        return BEAMEMelter.meltingOperationsPerTick(getHeatCapacitor().getTemperature());
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        BEAMEMelter.transferHeatToEnvironment(getHeatCapacitor(), HeatAPI.getAmbientTemp(level, getBlockPos()));
        updateHeatCapacitors(null);
        return sendUpdate;
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        var input = inputs.entrySet().iterator().next();
        if (!(input.getKey() instanceof AEItemKey item)) {
            return null;
        }
        var sample = item.toStack((int) Math.min(input.getValue(), Integer.MAX_VALUE));
        for (var holder : level.getRecipeManager().getAllRecipesFor(EMRecipeType.MELTING.getRecipeType())) {
            var recipe = holder.value();
            var matching = recipe.getInput().getMatchingInstance(sample);
            if (matching.isEmpty()) {
                continue;
            }
            var output = recipe.getOutput(matching);
            if (output.isEmpty()) {
                continue;
            }
            var batch = matchBatch(inputs, Map.of(item, (long) matching.getCount()),
                    List.of(new GenericStack(AEFluidKey.of(output), output.getAmount())), declaredOutputs, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }
}
