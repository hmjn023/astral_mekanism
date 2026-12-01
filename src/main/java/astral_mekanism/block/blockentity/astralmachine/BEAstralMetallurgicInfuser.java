package astral_mekanism.block.blockentity.astralmachine;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.basemachine.BEAMEMetallurgicInfuser;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAstralMetallurgicInfuser extends BEAMEMetallurgicInfuser {

    public BEAstralMetallurgicInfuser(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    protected int getBaselineMaxOperations() {
        return 0x7fffffff;
    }

    @Override
    protected IChemicalTank createInfusionTank(BiPredicate<ChemicalStack, AutomationType> canExtract,
            BiPredicate<ChemicalStack, AutomationType> canInsert, Predicate<ChemicalStack> validator,
            @Nullable IContentsListener listener) {
        return BasicChemicalTank.createModern(Long.MAX_VALUE, validator, validator, validator, listener);
    }
}