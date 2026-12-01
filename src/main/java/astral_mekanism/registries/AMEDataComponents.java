package astral_mekanism.registries;

import astral_mekanism.AMEConstants;
import astral_mekanism.item.cell.bulkcell.AMEBulkCellInventory.Contents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AMEDataComponents {
    private AMEDataComponents() {
    }

    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AMEConstants.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Contents>> BULK_CELL_CONTENTS =
            COMPONENTS.registerComponentType("bulk_cell_contents",
                    builder -> builder.persistent(Contents.CODEC).networkSynchronized(Contents.STREAM_CODEC));
}
