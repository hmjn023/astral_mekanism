package astral_mekanism.block.blockentity.astralmachine;

import mekanism.api.IContentsListener;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.basemachine.BEAMEChemicalWasher;

public class BEAstralChemicalWasher extends BEAMEChemicalWasher {

    public BEAstralChemicalWasher(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    protected int getBaselineMaxOperations() {
        return 0x7fffffff;
    }

    @Override
    protected IChemicalTank createInputTank(Predicate<ChemicalStack> canInsert, Predicate<ChemicalStack> validator,
            @Nullable IContentsListener listener) {
        return BasicChemicalTank.inputModern(Long.MAX_VALUE, canInsert, validator, listener);
    }

    @Override
    protected BasicFluidTank createFluidTank(Predicate<FluidStack> canInsert, Predicate<FluidStack> validator,
            @Nullable IContentsListener listener) {
        return BasicFluidTank.input(0x7fffffff, canInsert, validator, listener);
    }
}