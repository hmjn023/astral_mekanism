package astral_mekanism.recipes.output;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public record ItemFluidOutput(ItemStack item, FluidStack fluid) {

    public static final ItemFluidOutput EMPTY = new ItemFluidOutput(ItemStack.EMPTY, FluidStack.EMPTY);

    public ItemFluidOutput copy() {
        return new ItemFluidOutput(item.copy(), fluid.copy());
    }

    public boolean isEmpty() {
        return item.isEmpty() && fluid.isEmpty();
    }
}
