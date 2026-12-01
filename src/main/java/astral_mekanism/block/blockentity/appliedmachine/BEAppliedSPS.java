package astral_mekanism.block.blockentity.appliedmachine;

import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedGasToGasMachine;
import astral_mekanism.registries.AMERecipeTypes;
import net.minecraft.core.Holder;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.ChemicalToChemicalRecipe;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import mekanism.api.recipes.vanilla_input.SingleChemicalRecipeInput;

public class BEAppliedSPS extends BEAppliedGasToGasMachine {

    public BEAppliedSPS(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state,  forgeEnergy(MathUtils.multiplyClamped(MekanismConfig.general.spsEnergyPerInput.get(), 1000)));
    }

    @Override
    protected IMekanismRecipeTypeProvider<SingleChemicalRecipeInput, ChemicalToChemicalRecipe, ?> getRecipeType() {
        return AMERecipeTypes.SPS_RECIPE;
    }
    
}
