package astral_mekanism.item.recipecard;

import java.util.Set;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKeyType;
import astral_mekanism.item.cell.AMECellConfig;
import appeng.util.ConfigInventory;
import net.minecraft.world.item.ItemStack;

public class FluidIngredientCardItem extends AbstractCardItem {

    public FluidIngredientCardItem(Properties properties) {
        super(properties);
    }

    public ConfigInventory getConfigInventory(ItemStack is) {
        return AMECellConfig.create(is, 1, Set.of(AEKeyType.fluids()));
    }

    public AEFluidKey getKey(ItemStack is) {
        ConfigInventory inv = getConfigInventory(is);
        if (inv == null || inv.isEmpty()) {
            return null;
        }
        return inv.getKey(0) instanceof AEFluidKey itemKey ? itemKey : null;
    }
    
}
