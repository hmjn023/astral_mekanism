package astral_mekanism.block.blockentity.astralmachine;

import java.util.function.Predicate;

import astral_mekanism.block.blockentity.basemachine.BEAMEChemicalInfuser;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAstralChemicalInfuser extends BEAMEChemicalInfuser {

    public BEAstralChemicalInfuser(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    protected int getBaselineMaxOperations() {
        return 0x7fffffff;
    }

    @Override
    protected IChemicalTank createGasTank(Predicate<ChemicalStack> canInsert, Predicate<ChemicalStack> validator,
            IContentsListener recipeCacheListener) {
                return BasicChemicalTank.inputModern(Long.MAX_VALUE, validator, canInsert, recipeCacheListener);
    }
}