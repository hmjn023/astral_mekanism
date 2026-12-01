package astral_mekanism.item.cell.pigment;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.StorageCell;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalBuilder;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class InfinityPigmentCellInventory implements StorageCell {

    private static final long AVAILABLE_AMOUNT = 1L << 42;
    private static final ResourceLocation PIGMENT_ICON = ChemicalBuilder.pigment().getTexture();

    @Override
    public Component getDescription() {
        return Component.literal("Infinity Pigment!!");
    }

    @Override
    public double getIdleDrain() {
        return 0.01d;
    }

    @Override
    public CellState getStatus() {
        return CellState.FULL;
    }

    @Override
    public void persist() {
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        MekanismAPI.CHEMICAL_REGISTRY.forEach(chemical -> {
            if (isPigment(chemical)) {
                out.add(MekanismKey.of(new ChemicalStack(chemical, 1)), AVAILABLE_AMOUNT);
            }
        });
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount > 0 && what instanceof MekanismKey key && isPigment(key.getStack().getChemical())) {
            return amount;
        }
        return 0;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount > 0 && what instanceof MekanismKey key && isPigment(key.getStack().getChemical())) {
            return amount;
        }
        return 0;
    }

    private static boolean isPigment(Chemical chemical) {
        return !chemical.isEmptyType() && PIGMENT_ICON.equals(chemical.getIcon());
    }
}
