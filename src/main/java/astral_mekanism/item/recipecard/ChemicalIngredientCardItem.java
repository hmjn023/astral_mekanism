package astral_mekanism.item.recipecard;

import java.util.Set;

import astral_mekanism.item.cell.AMECellConfig;
import appeng.util.ConfigInventory;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import me.ramidzkh.mekae2.ae2.MekanismKeyType;
import net.minecraft.world.item.ItemStack;

public class ChemicalIngredientCardItem extends AbstractCardItem {

    public ChemicalIngredientCardItem(Properties properties) {
        super(properties);
    }

    public ConfigInventory getConfigInventory(ItemStack is) {
        return AMECellConfig.create(is, 1, Set.of(MekanismKeyType.TYPE));
    }

    public MekanismKey getKey(ItemStack is) {
        ConfigInventory inv = getConfigInventory(is);
        if (inv == null || inv.isEmpty()) {
            return null;
        }
        return inv.getKey(0) instanceof MekanismKey mekanismKey
                ? mekanismKey
                : null;
    }

}
