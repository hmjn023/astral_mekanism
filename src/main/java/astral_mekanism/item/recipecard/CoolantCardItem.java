package astral_mekanism.item.recipecard;

import java.util.Set;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKeyType;
import appeng.util.ConfigInventory;
import astral_mekanism.block.blockentity.compact.BECompactFissionReactor;
import astral_mekanism.item.cell.AMECellConfig;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import me.ramidzkh.mekae2.ae2.MekanismKeyType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;

public class CoolantCardItem extends AbstractCardItem {

    public CoolantCardItem(Properties properties) {
        super(properties);
    }

    public ConfigInventory getConfigInventory(ItemStack stack) {
        return AMECellConfig.create(stack, 1, Set.of(AEKeyType.fluids(), MekanismKeyType.TYPE), (slot, key) -> {
            if (key instanceof AEFluidKey fluidKey && fluidKey.getFluid().equals(Fluids.WATER)) {
                return true;
            }
            return key instanceof MekanismKey chemical && BECompactFissionReactor.getCooledCoolant(chemical.getStack()) != null;
        });
    }
}
