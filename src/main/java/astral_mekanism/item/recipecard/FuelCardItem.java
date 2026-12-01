package astral_mekanism.item.recipecard;

import java.util.Set;

import appeng.util.ConfigInventory;
import astral_mekanism.block.blockentity.generator.BEAppliedGasBurningGenerator;
import astral_mekanism.item.cell.AMECellConfig;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import me.ramidzkh.mekae2.ae2.MekanismKeyType;
import net.minecraft.world.item.ItemStack;

public class FuelCardItem extends AbstractCardItem {

    public FuelCardItem(Properties properties) {
        super(properties);
    }

    public ConfigInventory getConfigInventory(ItemStack stack) {
        return AMECellConfig.create(stack, 1, Set.of(MekanismKeyType.TYPE), (slot, key) ->
                key instanceof MekanismKey chemical && BEAppliedGasBurningGenerator.getForgeEnergyPerFuel(chemical.getStack()) > 0);
    }
}
