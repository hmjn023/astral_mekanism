package astral_mekanism.item.cell.bulkcell;

import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import net.minecraft.world.item.ItemStack;

public class AMEBulkCellHandler<AEKEY extends AEKey> implements ICellHandler {

    private final Function<AEKey, AEKEY> caster;
    private final Class<AEKEY> clazz;

    public AMEBulkCellHandler(Function<AEKey, AEKEY> caster, Class<AEKEY> clazz) {
        this.caster = caster;
        this.clazz = clazz;
    }

    @Override
    public @Nullable AMEBulkCellInventory<AEKEY> getCellInventory(ItemStack stack, @Nullable ISaveProvider provider) {
        return isCell(stack) ? new AMEBulkCellInventory<>(stack, provider, caster) : null;
    }

    @Override
    public boolean isCell(ItemStack stack) {
        return stack != null ? stack.getItem() instanceof AMEBulkCellItem<?> cellItem && cellItem.classCheck(clazz) : false;
    }

    public static final AMEBulkCellHandler<AEFluidKey> FLUID_HANDLER = new AMEBulkCellHandler<>(
            key -> key instanceof AEFluidKey fluidKey ? fluidKey : null,
            AEFluidKey.class);

    public static final AMEBulkCellHandler<MekanismKey> CHEMICAL_HANDLER = new AMEBulkCellHandler<>(
            key -> key instanceof MekanismKey mekKey ? mekKey : null,
            MekanismKey.class);
}
