package astral_mekanism.block.blockentity.elements.slot;

import org.jetbrains.annotations.Nullable;

import mekanism.api.IContentsListener;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.functions.ConstantPredicates;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;

public class DrainInfusionSlot extends ChemicalInventorySlot {

    public DrainInfusionSlot(IChemicalTank chemicalTank, @Nullable IContentsListener listener, int x, int y) {
        super(chemicalTank, () -> null, ConstantPredicates.alwaysTrue(), ConstantPredicates.alwaysFalse(),
                getDrainInsertPredicate(chemicalTank), listener, x, y);
    }
}
