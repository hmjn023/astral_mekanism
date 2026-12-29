package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.ArrayList;
import java.util.Map;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.PressurizedReactionRecipe;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.MekanismRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAppliedPatternPRC extends BEAppliedPatternMachine {
    public BEAppliedPatternPRC(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, MekanismConfig.usage.pressurizedReactionBase.get());
    }

    @Override
    public int getInputSlotCount() {
        return 3;
    }

    @Override
    public int getOutputSlotCount() {
        return 2;
    }

    @Override
    public int getMachineInventoryOffset() {
        return 5;
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        if (inputs.size() != 3) {
            return null;
        }
        AEItemKey itemKey = null;
        AEFluidKey fluidKey = null;
        MekanismKey chemicalKey = null;
        for (var key : inputs.keySet()) {
            switch (key) {
                case AEItemKey item -> itemKey = item;
                case AEFluidKey fluid -> fluidKey = fluid;
                case MekanismKey chemical -> chemicalKey = chemical;
                default -> { return null; }
            }
        }
        if (itemKey == null || fluidKey == null || chemicalKey == null) {
            return null;
        }
        for (var holder : level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.REACTION.getRecipeType())) {
            var result = matchReaction(holder.value(), itemKey, fluidKey, chemicalKey, inputs, declaredOutputs);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    private static Batch matchReaction(PressurizedReactionRecipe recipe, AEItemKey itemKey, AEFluidKey fluidKey,
            MekanismKey chemicalKey, Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        var item = recipe.getInputSolid().getMatchingInstance(
                itemKey.toStack((int) Math.min(inputs.get(itemKey), Integer.MAX_VALUE)));
        var fluid = recipe.getInputFluid().getMatchingInstance(
                fluidKey.toStack((int) Math.min(inputs.get(fluidKey), Integer.MAX_VALUE)));
        var chemical = recipe.getInputChemical().getMatchingInstance(chemicalKey.withAmount(inputs.get(chemicalKey)));
        if (item.isEmpty() || fluid.isEmpty() || chemical.isEmpty() || !recipe.test(item, fluid, chemical)) {
            return null;
        }
        var required = Map.<AEKey, Long>of(itemKey, (long) item.getCount(), fluidKey, (long) fluid.getAmount(),
                chemicalKey, chemical.getAmount());
        var result = recipe.getOutput(item, fluid, chemical);
        var outputs = new ArrayList<GenericStack>(2);
        if (!result.item().isEmpty()) {
            outputs.add(GenericStack.fromItemStack(result.item()));
        }
        if (!result.chemical().isEmpty()) {
            outputs.add(new GenericStack(MekanismKey.of(result.chemical()), result.chemical().getAmount()));
        }
        long energyPerTick = MathUtils.addClamped(MekanismConfig.usage.pressurizedReactionBase.get(),
                recipe.getEnergyRequired());
        long fePerOperation = Math.max(1, forgeEnergy(MathUtils.multiplyClamped(energyPerTick, recipe.getDuration())));
        return matchBatch(inputs, required, outputs, declaredOutputs, fePerOperation);
    }
}
