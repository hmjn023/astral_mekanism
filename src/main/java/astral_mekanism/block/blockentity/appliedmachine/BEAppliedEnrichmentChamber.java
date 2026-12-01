package astral_mekanism.block.blockentity.appliedmachine;

import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedItemStackToItemStackMachine;
import net.minecraft.core.Holder;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.MekanismRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.crafting.SingleRecipeInput;

public class BEAppliedEnrichmentChamber extends BEAppliedItemStackToItemStackMachine {

    public BEAppliedEnrichmentChamber(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, forgeEnergy(MathUtils.multiplyClamped(MekanismConfig.usage.enrichmentChamber.get(), 200)));
    }

    @Override
    protected IMekanismRecipeTypeProvider<SingleRecipeInput, ItemStackToItemStackRecipe, ?> getRecipeType() {
        return MekanismRecipeType.ENRICHING;
    }

}
