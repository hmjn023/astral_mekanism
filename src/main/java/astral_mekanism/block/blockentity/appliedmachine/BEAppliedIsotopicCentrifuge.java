package astral_mekanism.block.blockentity.appliedmachine;

import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedGasToGasMachine;
import net.minecraft.core.Holder;
import mekanism.api.recipes.ChemicalToChemicalRecipe;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.MekanismRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import mekanism.api.recipes.vanilla_input.SingleChemicalRecipeInput;

public class BEAppliedIsotopicCentrifuge extends BEAppliedGasToGasMachine {

    public BEAppliedIsotopicCentrifuge(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, forgeEnergy(MekanismConfig.usage.isotopicCentrifuge.get()));
    }

    @Override
    protected IMekanismRecipeTypeProvider<SingleChemicalRecipeInput, ChemicalToChemicalRecipe, ?> getRecipeType() {
        return MekanismRecipeType.CENTRIFUGING;
    }
    
}
